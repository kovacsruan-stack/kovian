import sys
import unittest
from datetime import datetime, timedelta, timezone
from pathlib import Path

ROOT = Path(__file__).resolve().parents[1]
if str(ROOT) not in sys.path:
    sys.path.insert(0, str(ROOT))

from runtime.kovi_platform import CanonicalSubject, GovernedEvent, sign_subject, verify_subject


class KoviPlatformTests(unittest.TestCase):
    def test_subject_signature_is_tenant_bound(self):
        subject = CanonicalSubject("student-1", "tenant-1")
        secret = b"x" * 32
        signature = sign_subject(subject, secret)
        self.assertTrue(verify_subject(subject, signature, secret))
        self.assertFalse(verify_subject(CanonicalSubject("student-1", "tenant-2"), signature, secret))

    def test_governed_event_rejects_future_timestamp(self):
        event = GovernedEvent(
            "evt-1", "fitness.student.updated", "student-1", "tenant-1",
            "fitness", "kovian.event.v1",
            datetime.now(timezone.utc) + timedelta(minutes=1),
            "analytics", {}
        )
        with self.assertRaises(ValueError):
            event.validate()

    def test_governed_event_accepts_canonical_event(self):
        event = GovernedEvent(
            "evt-1", "fitness.student.updated", "student-1", "tenant-1",
            "fitness", "kovian.event.v1",
            datetime.now(timezone.utc), "analytics", {"version": 1}
        )
        self.assertIs(event.validate(), event)


if __name__ == "__main__":
    unittest.main()
