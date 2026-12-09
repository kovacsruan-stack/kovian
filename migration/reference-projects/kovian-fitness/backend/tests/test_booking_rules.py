from datetime import datetime, timezone
import pytest

from app.booking_rules import Booking, BookingState, can_enroll, overlaps, resource_conflict


def make(start, end, *, trainer="t1", room="r1", capacity=3, enrolled=0, state=BookingState.BOOKED):
    day = datetime(2026, 9, 27, tzinfo=timezone.utc)
    return Booking(day.replace(hour=start), day.replace(hour=end), trainer, room, capacity, enrolled, state)


def test_adjacent_sessions_are_allowed():
    assert not overlaps(make(9, 10), make(10, 11))


def test_overlapping_same_trainer_conflicts():
    assert resource_conflict(make(9, 10), make(9, 11, room="r2"))


def test_overlapping_same_room_conflicts():
    assert resource_conflict(make(9, 10), make(9, 11, trainer="t2"))


def test_cancelled_booking_does_not_conflict():
    assert not resource_conflict(make(9, 10), make(9, 11, state=BookingState.CANCELLED))


def test_capacity_is_enforced():
    assert can_enroll(make(9, 10, capacity=3, enrolled=2))
    assert not can_enroll(make(9, 10, capacity=3, enrolled=3))


def test_invalid_timezone_is_rejected():
    with pytest.raises(ValueError, match="timezone"):
        Booking(datetime(2026, 9, 27, 9), datetime(2026, 9, 27, 10), "t", "r", 1)


def test_end_must_follow_start():
    with pytest.raises(ValueError, match="after"):
        make(10, 9)
