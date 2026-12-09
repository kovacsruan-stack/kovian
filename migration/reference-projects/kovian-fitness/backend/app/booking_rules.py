"""Pure booking rules. Persistence and concurrency control belong in the repository layer."""
from dataclasses import dataclass
from datetime import datetime
from enum import StrEnum


class BookingState(StrEnum):
    BOOKED = "booked"
    CANCELLED = "cancelled"
    COMPLETED = "completed"
    NO_SHOW = "no_show"


@dataclass(frozen=True, slots=True)
class Booking:
    starts_at: datetime
    ends_at: datetime
    trainer_id: str
    room_id: str
    capacity: int
    enrolled: int = 0
    state: BookingState = BookingState.BOOKED

    def __post_init__(self) -> None:
        if self.starts_at.tzinfo is None or self.ends_at.tzinfo is None:
            raise ValueError("Datetimes must include a timezone")
        if self.ends_at <= self.starts_at:
            raise ValueError("End must be after start")
        if not self.trainer_id.strip() or not self.room_id.strip():
            raise ValueError("Trainer and room are required")
        if self.capacity < 1:
            raise ValueError("Capacity must be positive")
        if not 0 <= self.enrolled <= self.capacity:
            raise ValueError("Enrolled count must be within capacity")


def overlaps(a: Booking, b: Booking) -> bool:
    if a.state == BookingState.CANCELLED or b.state == BookingState.CANCELLED:
        return False
    return a.starts_at < b.ends_at and b.starts_at < a.ends_at


def resource_conflict(candidate: Booking, existing: Booking) -> bool:
    if not overlaps(candidate, existing):
        return False
    return candidate.trainer_id == existing.trainer_id or candidate.room_id == existing.room_id


def can_enroll(booking: Booking) -> bool:
    return booking.state == BookingState.BOOKED and booking.enrolled < booking.capacity


def assert_no_resource_conflicts(candidate: Booking, existing: list[Booking]) -> None:
    if any(resource_conflict(candidate, item) for item in existing):
        raise ValueError("Booking conflicts with an existing trainer or room reservation")
