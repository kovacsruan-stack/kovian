from app.models import Base, Appointment, Attendance, GroupSession, SessionEnrollment, Student, TrainingPlan, User


def test_model_metadata_registers_unique_tables():
    tables = Base.metadata.tables
    assert {
        "users", "students", "training_plans", "appointments", "attendance",
        "group_sessions", "session_enrollments",
    } <= set(tables)
    assert len(tables) == 7


def test_training_and_attendance_foreign_keys_are_registered():
    assert next(iter(TrainingPlan.__table__.c.student_id.foreign_keys)).target_fullname == "students.id"
    assert next(iter(Appointment.__table__.c.student_id.foreign_keys)).target_fullname == "students.id"
    assert next(iter(Attendance.__table__.c.appointment_id.foreign_keys)).target_fullname == "appointments.id"
    assert next(iter(SessionEnrollment.__table__.c.session_id.foreign_keys)).target_fullname == "group_sessions.id"
