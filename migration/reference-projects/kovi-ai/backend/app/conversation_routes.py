"""Authenticated, persistent conversation endpoints."""
from datetime import datetime, timezone
from uuid import uuid4

from fastapi import APIRouter, Depends, HTTPException
from fastapi.security import HTTPAuthorizationCredentials, HTTPBearer
from pydantic import BaseModel, ConfigDict, Field, field_validator
from sqlalchemy import select
from sqlalchemy.ext.asyncio import AsyncSession

from .database import get_session
from .models import User, Conversation, Message, ToolExecution
from .agent_policy import RiskLevel, ToolRequest, evaluate_tool_request
from .security import decode_access_token

router = APIRouter(prefix="/api/v1/conversations", tags=["conversations"])
bearer = HTTPBearer(auto_error=False)


async def current_user(
    credentials: HTTPAuthorizationCredentials | None = Depends(bearer),
    db: AsyncSession = Depends(get_session),
) -> str:
    if credentials is None:
        raise HTTPException(status_code=401, detail="Bearer token required")
    try:
        payload = decode_access_token(credentials.credentials)
    except Exception:
        raise HTTPException(status_code=401, detail="Invalid or expired access token")
    user = await db.scalar(select(User).where(User.id == str(payload["sub"])))
    if user is None or not user.is_active:
        raise HTTPException(status_code=401, detail="User is unavailable")
    return user.id


class ConversationCreate(BaseModel):
    model_config = ConfigDict(extra="forbid")
    title: str | None = Field(default=None, max_length=200)


class MessageCreate(BaseModel):
    model_config = ConfigDict(extra="forbid")
    message: str = Field(min_length=1, max_length=20_000)

    @field_validator("message")
    @classmethod
    def validate_message(cls, value: str) -> str:
        if not value.strip():
            raise ValueError("Message must not be blank")
        return value


def _conversation_dict(item: Conversation) -> dict:
    return {"id": item.id, "title": item.title, "created_at": item.created_at,
            "updated_at": item.updated_at}


@router.get("")
async def list_conversations(user_id: str = Depends(current_user),
                             db: AsyncSession = Depends(get_session)):
    result = await db.execute(
        select(Conversation).where(Conversation.user_id == user_id)
        .order_by(Conversation.updated_at.desc())
    )
    return [_conversation_dict(item) for item in result.scalars().all()]


@router.post("", status_code=201)
async def create_conversation(body: ConversationCreate,
                              user_id: str = Depends(current_user),
                              db: AsyncSession = Depends(get_session)):
    now = datetime.now(timezone.utc)
    item = Conversation(id=str(uuid4()), user_id=user_id, title=body.title,
                        created_at=now, updated_at=now)
    db.add(item)
    await db.commit()
    await db.refresh(item)
    return _conversation_dict(item)


@router.get("/{conversation_id}/messages")
async def list_messages(conversation_id: str, user_id: str = Depends(current_user),
                        db: AsyncSession = Depends(get_session)):
    conversation = await db.scalar(select(Conversation).where(
        Conversation.id == conversation_id, Conversation.user_id == user_id))
    if conversation is None:
        raise HTTPException(status_code=404, detail="Conversation not found")
    result = await db.execute(select(Message).where(
        Message.conversation_id == conversation_id).order_by(Message.created_at.asc()))
    return [{"id": m.id, "role": m.role, "content": m.content, "created_at": m.created_at}
            for m in result.scalars().all()]


@router.post("/{conversation_id}/messages", status_code=201)
async def add_message(conversation_id: str, body: MessageCreate,
                      user_id: str = Depends(current_user),
                      db: AsyncSession = Depends(get_session)):
    content = body.message.strip()
    if not content:
        raise HTTPException(status_code=422, detail="Message must not be blank")
    conversation = await db.scalar(select(Conversation).where(
        Conversation.id == conversation_id, Conversation.user_id == user_id))
    if conversation is None:
        raise HTTPException(status_code=404, detail="Conversation not found")
    now = datetime.now(timezone.utc)
    item = Message(id=str(uuid4()), conversation_id=conversation_id,
                   role="user", content=content, created_at=now)
    conversation.updated_at = now
    if not conversation.title:
        conversation.title = content[:80]
    db.add(item)
    await db.commit()
    await db.refresh(item)
    return {"id": item.id, "conversation_id": conversation_id, "role": item.role,
            "content": item.content, "created_at": item.created_at}


class ToolRequestBody(BaseModel):
    model_config = ConfigDict(extra="forbid")
    tool_name: str = Field(min_length=1, max_length=120)
    risk: RiskLevel
    input_payload: dict = Field(default_factory=dict)
    requires_approval: bool = False


class ToolApprovalBody(BaseModel):
    model_config = ConfigDict(extra="forbid")
    approved: bool
    reason: str | None = Field(default=None, max_length=1000)


@router.get("/tools")
async def list_tool_executions(user_id: str = Depends(current_user),
                               db: AsyncSession = Depends(get_session)):
    result = await db.execute(select(ToolExecution).where(
        ToolExecution.user_id == user_id).order_by(ToolExecution.created_at.desc()))
    return [{"id": t.id, "tool_name": t.tool_name, "status": t.status,
             "approval_status": t.approval_status, "input_payload": t.input_payload,
             "result_summary": t.result_summary, "created_at": t.created_at}
            for t in result.scalars().all()]


@router.post("/tools", status_code=201)
async def request_tool(body: ToolRequestBody,
                       user_id: str = Depends(current_user),
                       db: AsyncSession = Depends(get_session)):
    name = body.tool_name.strip()
    if not name:
        raise HTTPException(status_code=422, detail="Tool name must not be blank")
    decision = evaluate_tool_request(
        ToolRequest(name, body.risk, body.requires_approval),
        user_authorized=True,
        approval_granted=False,
    )
    now = datetime.now(timezone.utc)
    item = ToolExecution(
        id=str(uuid4()), user_id=user_id, tool_name=name,
        status="pending_approval" if decision.approval_required else "authorized",
        input_payload=body.input_payload,
        approval_status="pending" if decision.approval_required else "not_required",
        result_summary=decision.reason, created_at=now,
    )
    db.add(item)
    await db.commit()
    await db.refresh(item)
    return {"id": item.id, "tool_name": item.tool_name, "status": item.status,
            "approval_status": item.approval_status, "message": decision.reason}


@router.post("/tools/{execution_id}/approval")
async def approve_tool(execution_id: str, body: ToolApprovalBody,
                       user_id: str = Depends(current_user),
                       db: AsyncSession = Depends(get_session)):
    item = await db.scalar(select(ToolExecution).where(
        ToolExecution.id == execution_id, ToolExecution.user_id == user_id))
    if item is None:
        raise HTTPException(status_code=404, detail="Tool request not found")
    if item.approval_status != "pending":
        raise HTTPException(status_code=409, detail="This request is not awaiting approval")
    item.approval_status = "approved" if body.approved else "rejected"
    item.status = "authorized" if body.approved else "rejected"
    item.result_summary = (body.reason or ("Approved by user" if body.approved else "Rejected by user"))
    await db.commit()
    return {"id": item.id, "status": item.status,
            "approval_status": item.approval_status, "message": item.result_summary}
