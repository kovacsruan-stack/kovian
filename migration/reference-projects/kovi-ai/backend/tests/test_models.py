from app.models import Base, Conversation, Message, ToolExecution, User


def test_model_metadata_registers_unique_tables():
    tables = Base.metadata.tables
    assert {"users", "conversations", "messages", "tool_executions"} <= set(tables)
    assert len(tables) == 4


def test_conversation_messages_have_foreign_key_relationships():
    assert next(iter(Conversation.__table__.c.user_id.foreign_keys)).target_fullname == "users.id"
    assert next(iter(Message.__table__.c.conversation_id.foreign_keys)).target_fullname == "conversations.id"
    assert next(iter(ToolExecution.__table__.c.user_id.foreign_keys)).target_fullname == "users.id"
