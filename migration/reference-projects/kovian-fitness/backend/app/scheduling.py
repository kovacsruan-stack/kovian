from dataclasses import dataclass
from datetime import datetime
from enum import StrEnum


class BookingStatus(StrEnum):
    BOOKED = "booked"
    CANCELLED = "cancelled"


@dataclass(frozen=True, slots=True)
class Booking:
    starts_at: datetime
    ends_at: datetime
    trainer_id: str
    room_id: str
    status: BookingStatus = BookingStatus.BOOKED

    def __post_init__(self) -> None:
        if self.starts_at.tzinfo is None or self.ends_at.tzinfo is None:
            raise ValueError("Booking datetimes must be timezone-aware")
        if self.ends_at <= self.starts_at:
            raise ValueError("Booking end must be after its start")


def overlaps(first: Booking, second: Booking) -> bool:
    """Return whether two active bookings overlap in time."""
    if first.status is BookingStatus.CANCELLED or second.status is BookingStatus.CANCELLED:
        return False
    return first.starts_at < second.ends_at and second.starts_at < first.ends_at


def conflicts_with_resource(candidate: Booking, existing: Booking) -> bool:
    """Detect overlapping use of the same trainer or room."""
    if not overlaps(candidate, existing):
        return False
    return (
        candidate.trainer_id == existing.trainer_id
        or candidate.room_id == existing.room_id
    )
