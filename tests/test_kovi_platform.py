from datetime import datetime, timezone, timedelta
import unittest
from runtime.kovi_platform import CanonicalSubject, GovernedEvent, sign_subject, verify_subject

class KoviPlatformTests(unittest.TestCase):
    def test_subject_is_signed_and_verified(self):
        s=CanonicalSubject("user:1","tenant:1")
        sig=sign_subject(s,b"x"*32)
        self.assertTrue(verify_subject(s,sig,b"x"*32))
        self.assertFalse(verify_subject(CanonicalSubject("user:2","tenant:1"),sig,b"x"*32))

    def test_event_rejects_future_timestamps(self):
        e=GovernedEvent("evt:1","fitness.workout.completed","user:1","tenant:1","fitness","kovian.event.v1",datetime.now(timezone.utc)+timedelta(minutes=1),"analytics",{})
        with self.assertRaises(ValueError): e.validate()

    def test_identity_requires_safe_identifiers(self):
        with self.assertRaises(ValueError): CanonicalSubject("user/unsafe","tenant:1").validate()

if __name__=="__main__": unittest.main()
