"""Validated API contracts for the first Fitness scheduling workflows."""
from datetime import datetime
from pydantic import BaseModel, ConfigDict, Field, model_validator


class AppointmentCreate(BaseModel):
    model_config = ConfigDict(extra="forbid")

    student_id: str = Field(min_length=1, max_length=100)
    trainer_id: str = Field(min_length=1, max_length=100)
    room_id: str = Field(min_length=1, max_length=100)
    starts_at: datetime
    ends_at: datetime
    capacity: int = Field(default=1, ge=1, le=100)
    plan_id: str | None = Field(default=None, max_length=100)

    @model_validator(mode="after")
    def validate_interval(self):
        if self.starts_at.tzinfo is None or self.ends_at.tzinfo is None:
            raise ValueError("Appointment times must include a timezone")
        if self.ends_at <= self.starts_at:
            raise ValueError("Appointment end must be after start")
        return self


class AttendanceUpdate(BaseModel):
    model_config = ConfigDict(extra="forbid")

    status: str = Field(pattern="^(present|absent|cancelled|rescheduled)$")
    note: str | None = Field(default=None, max_length=1000)
