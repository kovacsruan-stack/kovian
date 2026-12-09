from datetime import datetime, timezone
import pytest
from pydantic import ValidationError

from app.schemas import AppointmentCreate


def payload(**overrides):
    data = {
        "student_id": "student-1",
        "trainer_id": "trainer-1",
        "room_id": "room-1",
        "starts_at": datetime(2026, 9, 28, 9, tzinfo=timezone.utc),
        "ends_at": datetime(2026, 9, 28, 10, tzinfo=timezone.utc),
        "capacity": 3,
    }
    data.update(overrides)
    return data


def test_appointment_accepts_valid_timezone_aware_interval():
    item = AppointmentCreate(**payload())
    assert item.capacity == 3


def test_appointment_rejects_naive_datetime():
    with pytest.raises(ValidationError):
        AppointmentCreate(**payload(starts_at=datetime(2026, 9, 28, 9)))


def test_appointment_rejects_end_before_start():
    with pytest.raises(ValidationError):
        AppointmentCreate(**payload(ends_at=datetime(2026, 9, 28, 8, tzinfo=timezone.utc)))


def test_appointment_rejects_unknown_fields():
    with pytest.raises(ValidationError):
        AppointmentCreate(**payload(unexpected="no"))
