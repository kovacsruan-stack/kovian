import pytest
from pydantic import ValidationError

from app.schemas import AppointmentCreate, AttendanceUpdate


def valid_appointment(**overrides):
    data = {
        "student_id": "student-1",
        "trainer_id": "trainer-1",
        "room_id": "room-1",
        "starts_at": "2026-10-01T10:00:00-03:00",
        "ends_at": "2026-10-01T11:00:00-03:00",
        "capacity": 1,
    }
    data.update(overrides)
    return data


def test_appointment_requires_timezone_aware_datetimes():
    with pytest.raises(ValidationError, match="timezone"):
        AppointmentCreate(**valid_appointment(starts_at="2026-10-01T10:00:00", ends_at="2026-10-01T11:00:00"))


def test_appointment_end_must_follow_start():
    with pytest.raises(ValidationError, match="after"):
        AppointmentCreate(**valid_appointment(ends_at="2026-10-01T09:00:00-03:00"))


def test_appointment_capacity_is_bounded():
    with pytest.raises(ValidationError):
        AppointmentCreate(**valid_appointment(capacity=0))


def test_appointment_rejects_unknown_fields():
    with pytest.raises(ValidationError):
        AppointmentCreate(**valid_appointment(is_admin=True))


def test_attendance_status_is_limited_to_supported_values():
    with pytest.raises(ValidationError):
        AttendanceUpdate(status="deleted")
