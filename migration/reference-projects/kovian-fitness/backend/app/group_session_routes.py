"""Group-session scheduling and enrollment with per-trainer ownership."""
from datetime import datetime, timezone
from uuid import uuid4

from fastapi import APIRouter, Depends, HTTPException
from fastapi.security import HTTPAuthorizationCredentials, HTTPBearer
from pydantic import BaseModel, ConfigDict, Field
from sqlalchemy import func, select
from sqlalchemy.ext.asyncio import AsyncSession

from .database import get_session
from .models import User, GroupSession, SessionEnrollment, Student
from .security import decode_access_token

router = APIRouter(prefix="/api/v1/group-sessions", tags=["group sessions"])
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


class GroupSessionCreate(BaseModel):
    model_config = ConfigDict(extra="forbid")
    title: str = Field(min_length=1, max_length=160)
    trainer_id: str = Field(min_length=1, max_length=36)
    room_id: str = Field(min_length=1, max_length=36)
    starts_at: datetime
    ends_at: datetime
    capacity: int = Field(ge=1, le=500)


class EnrollmentCreate(BaseModel):
    model_config = ConfigDict(extra="forbid")
    student_id: str = Field(min_length=1, max_length=36)


def session_json(item: GroupSession, enrolled: int = 0) -> dict:
    return {"id": item.id, "title": item.title, "trainer_id": item.trainer_id,
            "room_id": item.room_id, "starts_at": item.starts_at, "ends_at": item.ends_at,
            "capacity": item.capacity, "enrolled": enrolled, "available": item.capacity - enrolled,
            "status": item.status}


@router.get("")
async def list_sessions(user_id: str = Depends(current_user), db: AsyncSession = Depends(get_session)):
    result = await db.execute(select(GroupSession).where(
        GroupSession.user_id == user_id).order_by(GroupSession.starts_at.asc()))
    sessions = result.scalars().all()
    output = []
    for item in sessions:
        count = await db.scalar(select(func.count()).select_from(SessionEnrollment).where(
            SessionEnrollment.session_id == item.id, SessionEnrollment.status == "booked"))
        output.append(session_json(item, int(count or 0)))
    return output


@router.post("", status_code=201)
async def create_session(body: GroupSessionCreate, user_id: str = Depends(current_user),
                          db: AsyncSession = Depends(get_session)):
    if body.starts_at.tzinfo is None or body.ends_at.tzinfo is None:
        raise HTTPException(status_code=422, detail="Session datetimes must include a timezone")
    if body.ends_at <= body.starts_at:
        raise HTTPException(status_code=422, detail="End time must be after start time")
    trainer_id, room_id, title = body.trainer_id.strip(), body.room_id.strip(), body.title.strip()
    if not trainer_id or not room_id or not title:
        raise HTTPException(status_code=422, detail="Title, trainer, and room are required")
    conflict = await db.scalar(select(GroupSession.id).where(
        GroupSession.user_id == user_id, GroupSession.status == "scheduled",
        GroupSession.starts_at < body.ends_at, GroupSession.ends_at > body.starts_at,
        ((GroupSession.trainer_id == trainer_id) | (GroupSession.room_id == room_id))))
    if conflict:
        raise HTTPException(status_code=409, detail="Trainer or room has an overlapping session")
    item = GroupSession(id=str(uuid4()), user_id=user_id, trainer_id=trainer_id, room_id=room_id,
                        title=title, starts_at=body.starts_at, ends_at=body.ends_at,
                        capacity=body.capacity, status="scheduled",
                        created_at=datetime.now(timezone.utc))
    db.add(item)
    await db.commit()
    await db.refresh(item)
    return session_json(item)


@router.post("/{session_id}/enroll", status_code=201)
async def enroll_student(session_id: str, body: EnrollmentCreate,
                         user_id: str = Depends(current_user), db: AsyncSession = Depends(get_session)):
    item = await db.scalar(select(GroupSession).where(
        GroupSession.id == session_id, GroupSession.user_id == user_id,
        GroupSession.status == "scheduled"))
    if item is None:
        raise HTTPException(status_code=404, detail="Scheduled session not found")
    student = await db.scalar(select(Student).where(
        Student.id == body.student_id, Student.user_id == user_id, Student.status == "active"))
    if student is None:
        raise HTTPException(status_code=404, detail="Active student not found")
    existing = await db.scalar(select(SessionEnrollment).where(
        SessionEnrollment.session_id == session_id, SessionEnrollment.student_id == student.id,
        SessionEnrollment.status == "booked"))
    if existing:
        raise HTTPException(status_code=409, detail="Student is already enrolled")
    count = await db.scalar(select(func.count()).select_from(SessionEnrollment).where(
        SessionEnrollment.session_id == session_id, SessionEnrollment.status == "booked"))
    if int(count or 0) >= item.capacity:
        raise HTTPException(status_code=409, detail="Session is at capacity")
    enrollment = SessionEnrollment(id=str(uuid4()), session_id=item.id, student_id=student.id,
                                   status="booked", booked_at=datetime.now(timezone.utc))
    db.add(enrollment)
    await db.commit()
    await db.refresh(enrollment)
    return {"id": enrollment.id, "session_id": enrollment.session_id,
            "student_id": enrollment.student_id, "status": enrollment.status}


@router.delete("/{session_id}/enrollments/{student_id}", status_code=204)
async def cancel_enrollment(session_id: str, student_id: str,
                            user_id: str = Depends(current_user), db: AsyncSession = Depends(get_session)):
    session = await db.scalar(select(GroupSession).where(
        GroupSession.id == session_id, GroupSession.user_id == user_id))
    if session is None:
        raise HTTPException(status_code=404, detail="Session not found")
    enrollment = await db.scalar(select(SessionEnrollment).join(
        Student, SessionEnrollment.student_id == Student.id).where(
        SessionEnrollment.session_id == session_id, SessionEnrollment.student_id == student_id,
        Student.user_id == user_id, SessionEnrollment.status == "booked"))
    if enrollment is None:
        raise HTTPException(status_code=404, detail="Enrollment not found")
    enrollment.status = "cancelled"
    await db.commit()
