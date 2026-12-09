INSERT INTO professional_automation_rules
(id,name,description,trigger_event,action_type,active,cooldown_minutes,action_title,action_message,action_priority,action_due_minutes,assigned_to_mode,created_date,created_by,version)
VALUES
('11111111-1111-1111-1111-111111111111','Novo follow-up','Notifica o profissional responsável quando um novo follow-up é criado.','FOLLOW_UP_CREATED','CREATE_NOTIFICATION',TRUE,0,'Novo follow-up','Um novo acompanhamento foi criado para um aluno.','MEDIUM',NULL,'EVENT_ASSIGNEE',CURRENT_TIMESTAMP,'system',0),
('22222222-2222-2222-2222-222222222222','Follow-up concluído','Registra uma notificação operacional quando um follow-up é concluído.','FOLLOW_UP_COMPLETED','CREATE_NOTIFICATION',TRUE,0,'Follow-up concluído','Um acompanhamento profissional foi concluído.','LOW',NULL,'EVENT_ASSIGNEE',CURRENT_TIMESTAMP,'system',0)
ON CONFLICT (id) DO NOTHING;
