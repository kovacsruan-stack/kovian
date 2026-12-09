"""User-scoped student management endpoints."""
from datetime import datetime, timezone
from uuid import uuid4

from fastapi import APIRouter, Depends, HTTPException
from fastapi.security import HTTPAuthorizationCredentials, HTTPBearer
from pydantic import BaseModel, ConfigDict, Field
from sqlalchemy import select
from sqlalchemy.ext.asyncio import AsyncSession

from .database import get_session
from .models import User, Student
from .security import decode_access_token

router = APIRouter(prefix="/api/v1/students", tags=["students"])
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


class StudentCreate(BaseModel):
    model_config = ConfigDict(extra="forbid")
    full_name: str = Field(min_length=1, max_length=160)
    email: str | None = Field(default=None, max_length=254)
    phone: str | None = Field(default=None, max_length=40)


class StudentUpdate(BaseModel):
    model_config = ConfigDict(extra="forbid")
    full_name: str | None = Field(default=None, min_length=1, max_length=160)
    email: str | None = Field(default=None, max_length=254)
    phone: str | None = Field(default=None, max_length=40)
    status: str | None = Field(default=None, pattern="^(active|inactive|paused)$")


def serialize(student: Student) -> dict:
    return {"id": student.id, "full_name": student.full_name, "email": student.email,
            "phone": student.phone, "status": student.status, "created_at": student.created_at}


@router.get("")
async def list_students(q: str | None = None, status: str | None = None,
                        user_id: str = Depends(current_user), db: AsyncSession = Depends(get_session)):
    query = select(Student).where(Student.user_id == user_id)
    if q and q.strip():
        query = query.where(Student.full_name.ilike(f"%{q.strip()}%"))
    if status:
        query = query.where(Student.status == status)
    result = await db.execute(query.order_by(Student.full_name.asc()))
    return [serialize(s) for s in result.scalars().all()]


@router.post("", status_code=201)
async def create_student(body: StudentCreate, user_id: str = Depends(current_user),
                         db: AsyncSession = Depends(get_session)):
    full_name = body.full_name.strip()
    if not full_name:
        raise HTTPException(status_code=422, detail="Student name must not be blank")
    email = body.email.strip().lower() if body.email and body.email.strip() else None
    if email:
        existing = await db.scalar(select(Student).where(Student.email == email))
        if existing:
            raise HTTPException(status_code=409, detail="Email already registered")
    student = Student(id=str(uuid4()), user_id=user_id, full_name=full_name,
                      email=email, phone=body.phone, status="active",
                      created_at=datetime.now(timezone.utc))
    db.add(student)
    await db.commit()
    await db.refresh(student)
    return serialize(student)


@router.get("/{student_id}")
async def get_student(student_id: str, user_id: str = Depends(current_user),
                      db: AsyncSession = Depends(get_session)):
    student = await db.scalar(select(Student).where(
        Student.id == student_id, Student.user_id == user_id))
    if student is None:
        raise HTTPException(status_code=404, detail="Student not found")
    return serialize(student)


@router.patch("/{student_id}")
async def update_student(student_id: str, body: StudentUpdate,
                         user_id: str = Depends(current_user), db: AsyncSession = Depends(get_session)):
    student = await db.scalar(select(Student).where(
        Student.id == student_id, Student.user_id == user_id))
    if student is None:
        raise HTTPException(status_code=404, detail="Student not found")
    changes = body.model_dump(exclude_unset=True)
    if "full_name" in changes:
        changes["full_name"] = changes["full_name"].strip()
        if not changes["full_name"]:
            raise HTTPException(status_code=422, detail="Student name must not be blank")
    if "email" in changes:
        changes["email"] = changes["email"].strip().lower() if changes["email"] and changes["email"].strip() else None
        if changes["email"]:
            existing = await db.scalar(select(Student).where(
                Student.email == changes["email"], Student.id != student_id))
            if existing:
                raise HTTPException(status_code=409, detail="Email already registered")
    for key, value in changes.items():
        setattr(student, key, value)
    await db.commit()
    await db.refresh(student)
    return serialize(student)
