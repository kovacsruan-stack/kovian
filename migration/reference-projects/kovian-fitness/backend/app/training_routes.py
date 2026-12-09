"""Training-plan management scoped through student ownership."""
from datetime import datetime, timezone
from uuid import uuid4

from fastapi import APIRouter, Depends, HTTPException
from fastapi.security import HTTPAuthorizationCredentials, HTTPBearer
from pydantic import BaseModel, ConfigDict, Field
from sqlalchemy import select
from sqlalchemy.ext.asyncio import AsyncSession

from .database import get_session
from .models import User, Student, TrainingPlan
from .security import decode_access_token

router = APIRouter(prefix="/api/v1", tags=["training"])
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


class TrainingPlanCreate(BaseModel):
    model_config = ConfigDict(extra="forbid")
    student_id: str = Field(min_length=1, max_length=36)
    name: str = Field(min_length=1, max_length=160)
    goal: str | None = Field(default=None, max_length=500)


def serialize(plan: TrainingPlan) -> dict:
    return {"id": plan.id, "student_id": plan.student_id, "name": plan.name,
            "goal": plan.goal, "is_active": plan.is_active, "created_at": plan.created_at}


@router.get("/training-plans")
async def list_training_plans(student_id: str | None = None,
                              user_id: str = Depends(current_user),
                              db: AsyncSession = Depends(get_session)):
    query = select(TrainingPlan).join(Student, TrainingPlan.student_id == Student.id).where(
        Student.user_id == user_id)
    if student_id:
        query = query.where(TrainingPlan.student_id == student_id)
    result = await db.execute(query.order_by(TrainingPlan.created_at.desc()))
    return [serialize(plan) for plan in result.scalars().all()]


@router.post("/training-plans", status_code=201)
async def create_training_plan(body: TrainingPlanCreate,
                               user_id: str = Depends(current_user),
                               db: AsyncSession = Depends(get_session)):
    student = await db.scalar(select(Student).where(
        Student.id == body.student_id, Student.user_id == user_id))
    if student is None:
        raise HTTPException(status_code=404, detail="Student not found")
    name = body.name.strip()
    if not name:
        raise HTTPException(status_code=422, detail="Plan name must not be blank")
    plan = TrainingPlan(id=str(uuid4()), student_id=student.id, name=name,
                        goal=body.goal.strip() if body.goal and body.goal.strip() else None,
                        is_active=True, created_at=datetime.now(timezone.utc))
    db.add(plan)
    await db.commit()
    await db.refresh(plan)
    return serialize(plan)


@router.patch("/training-plans/{plan_id}/deactivate")
async def deactivate_training_plan(plan_id: str, user_id: str = Depends(current_user),
                                   db: AsyncSession = Depends(get_session)):
    plan = await db.scalar(select(TrainingPlan).join(
        Student, TrainingPlan.student_id == Student.id).where(
            TrainingPlan.id == plan_id, Student.user_id == user_id))
    if plan is None:
        raise HTTPException(status_code=404, detail="Training plan not found")
    plan.is_active = False
    await db.commit()
    await db.refresh(plan)
    return serialize(plan)
