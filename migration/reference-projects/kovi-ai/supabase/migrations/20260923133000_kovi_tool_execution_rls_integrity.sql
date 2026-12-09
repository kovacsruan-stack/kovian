-- KOVI AI RLS integrity hardening for tool execution records.
-- A caller may only create a tool execution for a conversation it owns.
-- This prevents attaching caller-controlled execution records to another user's conversation.

drop policy if exists kovi_tool_executions_insert on kovi.tool_executions;
create policy kovi_tool_executions_insert
on kovi.tool_executions
for insert
to authenticated
with check (
  user_id = (select auth.uid())
  and (
    conversation_id is null
    or exists (
      select 1
      from kovi.conversations c
      where c.id = tool_executions.conversation_id
        and c.user_id = (select auth.uid())
        and kovi.is_member(c.workspace_id)
    )
  )
);

-- Keep reads scoped to the authenticated owner.
drop policy if exists kovi_tool_executions_select on kovi.tool_executions;
create policy kovi_tool_executions_select
on kovi.tool_executions
for select
to authenticated
using (user_id = (select auth.uid()));
