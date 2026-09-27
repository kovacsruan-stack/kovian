import {
  router,
  json,
  error,
  db,
  requireAuth,
  requireAdminEmailAllowlist,
  withScopes,
} from '@appdeploy/sdk';

const ADMIN_EMAILS = ['ruannpersonal@gmail.com'];
const TABLES: Record<string, string> = {
  students: 'students',
  modalities: 'modalities',
  lessons: 'lessons',
  classes: 'classes',
  enrollments: 'enrollments',
  attendance: 'attendance',
  payments: 'payments',
};
const protectedRoute = [
  requireAuth(),
  withScopes('email'),
  requireAdminEmailAllowlist(ADMIN_EMAILS),
];

 
function normalized(value: unknown): string {
  return String(value ?? '').normalize('NFD').replace(/[\\u0300-\\u036f]/g, '').trim().toLocaleLowerCase('pt-BR');
}
function isActive(value: unknown): boolean {
  return !/^(inativo|inactive|false|0|cancelada|cancelado)$/i.test(String(value ?? 'Ativo').trim());
}
function dateKey(date: Date): string {
  return [date.getFullYear(), String(date.getMonth() + 1).padStart(2, '0'), String(date.getDate()).padStart(2, '0')].join('-');
}
function classRunsOn(days: unknown, date: Date): boolean {
  const tokens = normalized(days).split(/[,;/|]+/).map(value => value.trim()).filter(Boolean);
  const names = ['domingo', 'segunda', 'terca', 'quarta', 'quinta', 'sexta', 'sabado'];
  const full = names[date.getDay()];
  const short = full.slice(0, 3);
  const mondayIndex = (date.getDay() + 6) % 7 + 1;
  return tokens.some(token => token === full || token === short || token === String(mondayIndex) || token === String(date.getDay()));
}

function cleanRecord(value: unknown): Record<string, unknown> | null {
  if (!value || typeof value !== 'object' || Array.isArray(value)) return null;
  const record = value as Record<string, unknown>;
  const clean: Record<string, unknown> = {};
  for (const [key, val] of Object.entries(record)) {
    if (!/^[a-zA-Z][a-zA-Z0-9_]{0,39}$/.test(key)) return null;
    if (
      typeof val !== 'string' &&
      typeof val !== 'number' &&
      typeof val !== 'boolean' &&
      val !== null
    )
      return null;
    if (typeof val === 'string' && val.length > 500) return null;
    clean[key] = val;
  }
  return Object.keys(clean).length ? clean : null;
}

export const handler = router({
  'GET /api/me': [
    ...protectedRoute,
    async ctx =>
      json({ user: { email: ctx.user!.email, name: ctx.user!.name } }),
  ],
  'GET /api/reports': [
    ...protectedRoute,
    async () => {
      const counts: Record<string, number> = {};
      for (const [key, table] of Object.entries(TABLES)) {
        const result = await db.list(table, { limit: 100 });
        counts[key] = result.items.length;
      }
      return json({ counts, items: [] });
    },
  ],
  'GET /api/students': [
    ...protectedRoute,
    async () => {
      const result = await db.list('students', { limit: 100 });
      return json({ items: result.items });
    },
  ],
  'GET /api/:resource': [
    ...protectedRoute,
    async ctx => {
      const table = TABLES[ctx.params.resource];
      if (!table) return error('Recurso não encontrado', 404);
      const result = await db.list(table, { limit: 100 });
      return json({ items: result.items });
    },
  ],
  'POST /api/students/import': [
    ...protectedRoute,
    async ctx => {
      const body = ctx.body as { records?: unknown };
      if (!Array.isArray(body?.records) || body.records.length === 0 || body.records.length > 100) {
        return error('Envie de 1 a 100 alunos por importação.', 400);
      }
      const records = body.records.map(cleanRecord);
      if (records.some(record => !record || typeof record.name !== 'string' || !record.name.trim())) {
        return error('Cada aluno precisa ter um nome válido.', 400);
      }
      const { items: existing } = await db.list<Record<string, unknown>>('students', { limit: 100 });
      const key = (record: Record<string, unknown>) => {
        const phone = String(record.phone ?? '').replace(/\D/g, '');
        return phone ? 'phone:' + phone : 'name:' + String(record.name ?? '').trim().toLocaleLowerCase('pt-BR');
      };
      const known = new Set(existing.map(key));
      const fresh = records.filter((record): record is Record<string, unknown> => {
        if (!record) return false;
        const recordKey = key(record);
        if (known.has(recordKey)) return false;
        known.add(recordKey);
        return true;
      });
      if (!fresh.length) return json({ imported: 0, skipped: records.length });
      const ids = await db.add('students', fresh);
      const imported = ids.filter((id): id is string => Boolean(id)).length;
      return json({ imported, skipped: records.length - imported });
    },
  ],
  'POST /api/lessons/generate-recurring': [
    ...protectedRoute,
    async ctx => {
      const body = ctx.body as { startDate?: unknown; endDate?: unknown };
      const startDate = typeof body?.startDate === 'string' ? body.startDate : '';
      const endDate = typeof body?.endDate === 'string' ? body.endDate : '';
      if (!/^\\d{4}-\\d{2}-\\d{2}$/.test(startDate) || !/^\\d{4}-\\d{2}-\\d{2}$/.test(endDate)) {
        return error('Informe as datas no formato AAAA-MM-DD.', 400);
      }
      const start = new Date(startDate + 'T12:00:00');
      const end = new Date(endDate + 'T12:00:00');
      if (Number.isNaN(start.getTime()) || Number.isNaN(end.getTime()) || dateKey(start) !== startDate || dateKey(end) !== endDate || end < start) {
        return error('O período informado é inválido.', 400);
      }
      const days = Math.floor((Date.UTC(end.getFullYear(), end.getMonth(), end.getDate()) - Date.UTC(start.getFullYear(), start.getMonth(), start.getDate())) / 86400000) + 1;
      if (days > 31) return error('Gere no máximo 31 dias por vez.', 400);
      const [classesResult, lessonsResult, enrollmentsResult, attendanceResult] = await Promise.all([
        db.list<Record<string, unknown>>('classes', { limit: 100 }),
        db.list<Record<string, unknown>>('lessons', { limit: 100 }),
        db.list<Record<string, unknown>>('enrollments', { limit: 100 }),
        db.list<Record<string, unknown>>('attendance', { limit: 100 }),
      ]);
      if ([classesResult, lessonsResult, enrollmentsResult, attendanceResult].some(result => result.items.length >= 100)) {
        return error('Uma lista atingiu o limite de 100 registros. A geração foi bloqueada para evitar duplicidades; implemente paginação antes de continuar.', 409);
      }
      const classes = classesResult.items.filter(item => isActive(item.status));
      const lessons = [...lessonsResult.items];
      const enrollments = enrollmentsResult.items.filter(item => isActive(item.status) && item.studentId && item.classId);
      const attendance = [...attendanceResult.items];
      const generated: Record<string, unknown>[] = [];
      const rangeDates: Date[] = [];
      for (let cursor = new Date(start); cursor <= end; cursor.setDate(cursor.getDate() + 1)) rangeDates.push(new Date(cursor));
      for (const date of rangeDates) {
        const dateValue = dateKey(date);
        for (const klass of classes) {
          if (!classRunsOn(klass.days, date)) continue;
          const classId = String(klass.id ?? '');
          const time = String(klass.time ?? '').slice(0, 5);
          const exists = lessons.some(lesson => String(lesson.classId ?? '') === classId && String(lesson.date ?? '').slice(0, 10) === dateValue && String(lesson.time ?? '').slice(0, 5) === time);
          if (exists) continue;
          generated.push({
            classId,
            className: String(klass.name ?? ''),
            modality: String(klass.modality ?? ''),
            date: dateValue,
            time,
            duration: String(klass.duration ?? ''),
            status: 'Agendada',
            attendance: 'Pendente',
            generatedFromClass: true,
          });
        }
      }
      if (generated.length > 250) return error('O período produziria mais de 250 aulas. Reduza o intervalo.', 400);
      if (generated.length * enrollments.length > 500) return error('A geração pode produzir mais de 500 registros de chamada. Reduza o período ou a quantidade de matrículas.', 400);
      let createdLessons = 0;
      if (generated.length) {
        const ids = await db.add('lessons', generated);
        createdLessons = ids.filter((id): id is string => Boolean(id)).length;
        generated.forEach((record, index) => {
          const id = ids[index];
          if (id) lessons.push({ ...record, id });
        });
      }
      const lessonById = new Map(lessons.filter(lesson => lesson.id).map(lesson => [String(lesson.id), lesson]));
      const attendanceToCreate: Record<string, unknown>[] = [];
      for (const lesson of lessonById.values()) {
        const dateValue = String(lesson.date ?? '').slice(0, 10);
        if (dateValue < startDate || dateValue > endDate || !lesson.classId) continue;
        for (const enrollment of enrollments) {
          if (String(enrollment.classId) !== String(lesson.classId)) continue;
          const enrollmentStart = String(enrollment.startDate ?? '');
          const enrollmentEnd = String(enrollment.endDate ?? '');
          if (enrollmentStart && dateValue < enrollmentStart) continue;
          if (enrollmentEnd && dateValue > enrollmentEnd) continue;
          const studentId = String(enrollment.studentId);
          const alreadyExists = attendance.some(item => String(item.lessonId ?? '') === String(lesson.id) && String(item.studentId ?? '') === studentId);
          if (alreadyExists) continue;
          attendanceToCreate.push({
            lessonId: String(lesson.id),
            studentId,
            student: String(enrollment.student ?? ''),
            classId: String(lesson.classId),
            className: String(lesson.className ?? ''),
            date: dateValue,
            status: 'Pendente',
          });
        }
      }
      if (attendanceToCreate.length > 500) return error('A chamada geraria mais de 500 registros. Reduza o período.', 400);
      let createdAttendance = 0;
      if (attendanceToCreate.length) {
        const ids = await db.add('attendance', attendanceToCreate);
        createdAttendance = ids.filter((id): id is string => Boolean(id)).length;
      }
      return json({ createdLessons, createdAttendance, skipped: generated.length - createdLessons, startDate, endDate });
    },
  ],
  'POST /api/payments/generate-monthly': [
    ...protectedRoute,
    async ctx => {
      const body = ctx.body as { month?: unknown };
      const month = typeof body?.month === 'string' ? body.month : '';
      if (!/^\d{4}-(0[1-9]|1[0-2])$/.test(month)) {
        return error('Informe o mês no formato AAAA-MM.', 400);
      }
      const [yearText, monthText] = month.split('-');
      const year = Number(yearText);
      const monthNumber = Number(monthText);
      const lastDay = new Date(year, monthNumber, 0).getDate();
      const [{ items: students }, { items: payments }] = await Promise.all([
        db.list<Record<string, unknown>>('students', { limit: 100 }),
        db.list<Record<string, unknown>>('payments', { limit: 100 }),
      ]);
      const normalize = (value: unknown) => String(value ?? '').normalize('NFD').replace(/[\u0300-\u036f]/g, '').trim().toLocaleLowerCase('pt-BR');
      const monthPayments = payments.filter(payment => String(payment.dueDate ?? '').slice(0, 7) === month);
      const alreadyBilledIds = new Set(monthPayments.filter(payment => payment.studentId != null && String(payment.studentId) !== '').map(payment => String(payment.studentId)));
      const legacyBilledNames = new Set(monthPayments.filter(payment => payment.studentId == null || String(payment.studentId) === '').map(payment => normalize(payment.student)));
      const eligible = students.filter(student => !/^(inativo|inactive|false|0)$/i.test(String(student.status ?? 'Ativo').trim()));
      const records: Record<string, unknown>[] = [];
      let skipped = 0;
      for (const student of eligible) {
        const name = String(student.name ?? '').trim();
        const studentId = String(student.id ?? '');
        const amount = Number(String(student.monthlyFee ?? '0').replace(',', '.'));
        if (!name || !studentId || !Number.isFinite(amount) || amount <= 0 || alreadyBilledIds.has(studentId) || legacyBilledNames.has(normalize(name))) {
          skipped++;
          continue;
        }
        const day = Math.min(lastDay, Math.max(1, Math.floor(Number(student.dueDay) || 10)));
        records.push({
          student: name,
          studentId,
          amount: String(amount),
          dueDate: month + '-' + String(day).padStart(2, '0'),
          paidDate: '',
          status: 'Pendente',
          generatedMonth: month,
        });
        alreadyBilledIds.add(studentId);
      }
      if (!records.length) return json({ created: 0, skipped, month, message: 'Nenhuma mensalidade nova para gerar.' });
      const ids = await db.add('payments', records);
      const created = ids.filter((id): id is string => Boolean(id)).length;
      return json({ created, skipped: skipped + records.length - created, month, message: 'Geração concluída.' });
    },
  ],
  'POST /api/:resource': [
    ...protectedRoute,
    async ctx => {
      const table = TABLES[ctx.params.resource];
      if (!table) return error('Recurso não encontrado', 404);
      const record = cleanRecord(ctx.body);
      if (!record) return error('Dados inválidos', 400);
      const [id] = await db.add(table, [record]);
      if (!id) return error('Não foi possível salvar o registro', 500);
      return json({ id, ...record }, 201);
    },
  ],
  'PUT /api/:resource/:id': [
    ...protectedRoute,
    async ctx => {
      const table = TABLES[ctx.params.resource];
      if (!table) return error('Recurso não encontrado', 404);
      const incoming = cleanRecord(ctx.body);
      if (!incoming) return error('Dados inválidos', 400);
      const [existing] = await db.get<Record<string, unknown>>(table, [ctx.params.id]);
      if (!existing) return error('Registro não encontrado', 404);
      const [updated] = await db.update(table, [{ id: ctx.params.id, record: { ...existing, ...incoming } }]);
      if (!updated) return error('Não foi possível atualizar o registro', 500);
      return json({ id: ctx.params.id, ...existing, ...incoming });
    },
  ],
  'DELETE /api/:resource/:id': [
    ...protectedRoute,
    async ctx => {
      const table = TABLES[ctx.params.resource];
      if (!table) return error('Recurso não encontrado', 404);
      const [deleted] = await db.delete(table, [ctx.params.id]);
      if (!deleted) return error('Registro não encontrado', 404);
      return json({ deleted: true });
    },
  ],
  'GET /api/_healthcheck': [async () => json({ message: 'Success' })],
});
