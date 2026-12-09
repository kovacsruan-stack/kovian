from datetime import datetime, timezone

import pytest

from app.scheduling import Booking, BookingStatus, conflicts_with_resource, overlaps


def booking(start: int, end: int, *, trainer: str = "t1", room: str = "r1", status: BookingStatus = BookingStatus.BOOKED) -> Booking:
    return Booking(
        starts_at=datetime(2026, 9, 27, start, tzinfo=timezone.utc),
        ends_at=datetime(2026, 9, 27, end, tzinfo=timezone.utc),
        trainer_id=trainer,
        room_id=room,
        status=status,
    )


def test_adjacent_bookings_do_not_overlap() -> None:
    assert not overlaps(booking(9, 10), booking(10, 11))


def test_overlapping_bookings_conflict_for_same_trainer() -> None:
    assert conflicts_with_resource(booking(9, 10), booking(9, 11, room="r2"))


def test_overlapping_bookings_conflict_for_same_room() -> None:
    assert conflicts_with_resource(booking(9, 10), booking(9, 11, trainer="t2"))


def test_cancelled_booking_does_not_block_time() -> None:
    cancelled = booking(9, 10, status=BookingStatus.CANCELLED)
    assert not conflicts_with_resource(booking(9, 10), cancelled)


def test_naive_datetime_is_rejected() -> None:
    with pytest.raises(ValueError, match="timezone-aware"):
        Booking(datetime(2026, 9, 27, 9), datetime(2026, 9, 27, 10), "t1", "r1")


def test_invalid_duration_is_rejected() -> None:
    with pytest.raises(ValueError, match="after its start"):
        booking(10, 9)
