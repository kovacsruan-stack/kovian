import { useEffect, useMemo, useState } from 'react';
import { auth, api } from '@appdeploy/client';
import {
  Users,
  Layers,
  CalendarDays,
  CreditCard,
  BarChart3,
  LogOut,
  Plus,
  Search,
  RefreshCw,
  Upload,
  Download,
  Pencil,
  Check,
  UserCheck,
  UserPlus,
  Wallet,
  Clock3,
  AlertCircle,
  BrainCircuit,
  Dumbbell,
} from 'lucide-react';

type RecordItem = { id: string; [key: string]: unknown };

const asRecordItems = (value: unknown): RecordItem[] => Array.isArray(value)
  ? value.filter((item): item is RecordItem => Boolean(item && typeof item === 'object' && typeof (item as { id?: unknown }).id === 'string' && (item as { id: string }).id.trim()))
  : [];

const ecosystemUrl = (configured: string | undefined, port: number, path = '/') => {
  if (configured?.trim()) return configured.trim();
  if (typeof window === 'undefined') return '';
  const host = window.location.hostname;
  if (['localhost', '127.0.0.1'].includes(host) || host.startsWith('192.168.')) {
    return window.location.protocol + '//' + host + ':' + port + path;
  }
  return '';
};
const ecosystemApps = [
  { label: 'KOVI AI', icon: BrainCircuit, href: ecosystemUrl(import.meta.env.VITE_KOVI_AI_URL, 5176, '/app/') },
  { label: 'Fitness', icon: Dumbbell, href: ecosystemUrl(import.meta.env.VITE_KOVIAN_FITNESS_URL, 5175) },
  { label: 'Finance', icon: Wallet, href: ecosystemUrl(import.meta.env.VITE_KOVIAN_FINANCE_URL, 5174, '/app/') },
];
const sections = [
  {
    id: 'students',
    label: 'Alunos',
    icon: Users,
    fields: [
      ['name', 'Nome'],
      ['phone', 'Telefone'],
      ['modality', 'Modalidade'],
      ['frequency', 'Frequência semanal'],
      ['monthlyFee', 'Mensalidade (R$)'],
      ['dueDay', 'Dia de vencimento'],
      ['startDate', 'Data de início'],
      ['status', 'Status'],
      ['notes', 'Observações'],
    ],
  },
  {
    id: 'leads',
    label: 'CRM · Leads',
    icon: UserPlus,
    fields: [
      ['name', 'Nome'],
      ['phone', 'Telefone'],
      ['email', 'E-mail'],
      ['source', 'Origem'],
      ['interest', 'Interesse'],
      ['status', 'Etapa'],
      ['nextFollowUp', 'Próximo contato'],
      ['notes', 'Observações'],
    ],
  },
  {
    id: 'modalities',
    label: 'Modalidades',
    icon: Layers,
    fields: [
      ['name', 'Nome'],
      ['description', 'Descrição'],
      ['price', 'Mensalidade (R$)'],
      ['frequency', 'Frequência semanal'],
    ],
  },
  {
    id: 'classes',
    label: 'Turmas',
    icon: Users,
    fields: [
      ['name', 'Nome da turma'],
      ['modality', 'Modalidade'],
      ['days', 'Dias (ex.: Seg, Qua, Sex)'],
      ['time', 'Horário'],
      ['duration', 'Duração (min)'],
      ['capacity', 'Vagas totais'],
      ['trainer', 'Treinador'],
      ['status', 'Status'],
    ],
  },
  {
    id: 'enrollments',
    label: 'Matrículas',
    icon: UserCheck,
    fields: [
      ['student', 'Aluno'],
      ['classId', 'ID da turma'],
      ['className', 'Turma'],
      ['startDate', 'Início'],
      ['endDate', 'Fim'],
      ['frequency', 'Frequência semanal'],
      ['status', 'Status'],
    ],
  },
  {
    id: 'lessons',
    label: 'Aulas',
    icon: CalendarDays,
    fields: [
      ['student', 'Aluno'],
      ['classId', 'ID da turma'],
      ['className', 'Turma'],
      ['modality', 'Modalidade'],
      ['date', 'Data'],
      ['time', 'Horário'],
      ['duration', 'Duração (min)'],
      ['status', 'Situação da aula'],
    ],
  },
  {
    id: 'attendance',
    label: 'Chamada',
    icon: UserCheck,
    fields: [
      ['lessonId', 'Aula vinculada'],
      ['student', 'Aluno'],
      ['classId', 'ID da turma'],
      ['className', 'Turma'],
      ['date', 'Data'],
      ['status', 'Presença'],
    ],
  },
  {
    id: 'payments',
    label: 'Pagamentos',
    icon: CreditCard,
    fields: [
      ['student', 'Aluno'],
      ['amount', 'Valor da cobrança (R$)'],
      ['receivedAmount', 'Valor recebido (R$)'],
      ['dueDate', 'Vencimento'],
      ['paidDate', 'Data do pagamento'],
      ['status', 'Status'],
    ],
  },
  {
    id: 'reports',
    label: 'Relatórios',
    icon: BarChart3,
    fields: [] as readonly (readonly [string, string])[],
  },
] as const;

function App() {
  const [user, setUser] = useState<{ email?: string; name?: string } | null>(
    null
  );
  const [section, setSection] = useState('students');
  const [items, setItems] = useState<RecordItem[]>([]);
  const [referenceStudents, setReferenceStudents] = useState<RecordItem[]>([]);
  const [referenceModalities, setReferenceModalities] = useState<RecordItem[]>([]);
  const [referenceClasses, setReferenceClasses] = useState<RecordItem[]>([]);
  const [referenceLessons, setReferenceLessons] = useState<RecordItem[]>([]);
  const [referenceEnrollments, setReferenceEnrollments] = useState<RecordItem[]>([]);
  const [referencePayments, setReferencePayments] = useState<RecordItem[]>([]);
  const [counts, setCounts] = useState<Record<string, number>>({});
  const [loading, setLoading] = useState(false);
  const [saving, setSaving] = useState(false);
  const [error, setError] = useState('');
  const [search, setSearch] = useState('');
  const [form, setForm] = useState<Record<string, string>>({});
  const [adding, setAdding] = useState(false);
  const [editing, setEditing] = useState<RecordItem | null>(null);
  const [importing, setImporting] = useState(false);
  const [studentStatusFilter, setStudentStatusFilter] = useState('all');
  const [paymentStatusFilter, setPaymentStatusFilter] = useState('all');
  const [leadStatusFilter, setLeadStatusFilter] = useState('all');
  const [calendarOffset, setCalendarOffset] = useState(0);
  const [calendarView, setCalendarView] = useState<'week' | 'month'>('week');
  const [dashboard, setDashboard] = useState({ activeStudents: 0, inactiveStudents: 0, monthlyProjection: 0, overduePayments: 0, overdueAmount: 0, outstandingAmount: 0, paidAmountThisMonth: 0, paymentsThisMonth: 0 });

  const current = sections.find(s => s.id === section)!;
  const activeClasses = referenceClasses.filter(item => !/^(inativo|inactive|false|0)$/i.test(String(item.status ?? 'Ativo').trim()));
  const occupancyToday = [new Date().getFullYear(), String(new Date().getMonth() + 1).padStart(2, '0'), String(new Date().getDate()).padStart(2, '0')].join('-');
  const activeEnrollments = referenceEnrollments.filter(item =>
    !/^(inativo|inactive|false|0)$/i.test(String(item.status ?? 'Ativo').trim()) &&
    (!String(item.startDate || '') || String(item.startDate) <= occupancyToday) &&
    (!String(item.endDate || '') || String(item.endDate) >= occupancyToday)
  );
  const totalSeats = activeClasses.reduce((sum, item) => sum + Math.max(0, Number(item.capacity) || 0), 0);
  const occupiedSeats = activeEnrollments.filter(enrollment => activeClasses.some(klass => String(klass.id) === String(enrollment.classId))).length;
  const occupancyPercent = totalSeats ? Math.round((occupiedSeats / totalSeats) * 100) : 0;
  const dateKey = (date: Date) => [date.getFullYear(), String(date.getMonth() + 1).padStart(2, '0'), String(date.getDate()).padStart(2, '0')].join('-');
  const reminderToday = dateKey(new Date());
  const reminderHorizon = dateKey(new Date(new Date().getFullYear(), new Date().getMonth(), new Date().getDate() + 7));
  const paymentReminders = referencePayments.filter(payment => {
    const status = String(payment.status || '').normalize('NFD').replace(/[\u0300-\u036f]/g, '').toLowerCase();
    const due = String(payment.dueDate || '').slice(0, 10);
    return /pendente|parcial|atrasad|aberto|unpaid|pending/.test(status) && /^\d{4}-\d{2}-\d{2}$/.test(due) && due <= reminderHorizon;
  });
  const enrollmentReminders = activeEnrollments.filter(enrollment => {
    const endDate = String(enrollment.endDate || '').slice(0, 10);
    return /^\d{4}-\d{2}-\d{2}$/.test(endDate) && endDate >= reminderToday && endDate <= reminderHorizon;
  });

  const calendarDays = useMemo(() => {
    const today = new Date();
    const anchor = new Date(today.getFullYear(), today.getMonth(), 1);
    if (calendarView === 'month') {
      anchor.setMonth(anchor.getMonth() + calendarOffset);
      const firstWeekday = (anchor.getDay() + 6) % 7;
      const first = new Date(anchor);
      first.setDate(1 - firstWeekday);
      const daysInMonth = new Date(anchor.getFullYear(), anchor.getMonth() + 1, 0).getDate();
      const count = Math.ceil((firstWeekday + daysInMonth) / 7) * 7;
      return Array.from({ length: count }, (_, index) => {
        const date = new Date(first);
        date.setDate(first.getDate() + index);
        const key = [date.getFullYear(), String(date.getMonth() + 1).padStart(2, '0'), String(date.getDate()).padStart(2, '0')].join('-');
        return { date, key, label: date.toLocaleDateString('pt-BR', { weekday: 'short' }), shortDate: date.toLocaleDateString('pt-BR', { day: '2-digit', month: '2-digit' }), inMonth: date.getMonth() === anchor.getMonth() };
      });
    }
    const monday = new Date(today.getFullYear(), today.getMonth(), today.getDate());
    const weekday = (monday.getDay() + 6) % 7;
    monday.setDate(monday.getDate() - weekday + calendarOffset * 7);
    return Array.from({ length: 7 }, (_, index) => {
      const date = new Date(monday);
      date.setDate(monday.getDate() + index);
      const key = [date.getFullYear(), String(date.getMonth() + 1).padStart(2, '0'), String(date.getDate()).padStart(2, '0')].join('-');
      return { date, key, label: date.toLocaleDateString('pt-BR', { weekday: 'short' }), shortDate: date.toLocaleDateString('pt-BR', { day: '2-digit', month: '2-digit' }), inMonth: true };
    });
  }, [calendarOffset, calendarView]);
  const calendarMonthLabel = calendarDays.length
    ? calendarView === 'month'
      ? calendarDays.find(day => day.inMonth)?.date.toLocaleDateString('pt-BR', { month: 'long', year: 'numeric' }) || ''
      : calendarDays[0].date.toLocaleDateString('pt-BR', { month: 'long', year: 'numeric' })
    : '';
  const classOccursOn = (item: RecordItem, date: Date) => {
    const raw = String(item.days || '').normalize('NFD').replace(/[\u0300-\u036f]/g, '').toLowerCase().replace(/-feira/g, '').replace(/\./g, '');
    const names = ['domingo', 'segunda', 'terca', 'quarta', 'quinta', 'sexta', 'sabado'];
    const full = names[date.getDay()];
    const short = full.slice(0, 3);
    return raw.split(/[,;/|]+/).map(value => value.trim()).some(value => value === full || value === short || value === String(date.getDay()) || value === String((date.getDay() + 6) % 7 + 1));
  };
  const load = async (target = section) => {
    setLoading(true);
    setError('');
    try {
      const result = await api.get('/api/' + target);
      setItems(asRecordItems(result.data.items));
      if (target !== 'reports')
        setCounts(prev => ({
          ...prev,
          [target]: (result.data.items || []).length,
        }));
      if (target === 'reports') setCounts(result.data.counts || {});
    } catch (e) {
      setError(
        'Não foi possível carregar os dados. Confira seu acesso e tente novamente.'
      );
    } finally {
      setLoading(false);
    }
  };

  useEffect(() => {
    let active = true;
    auth
      .getUser()
      .then(async u => {
        if (!active) return;
        if (u) {
          try {
            const result = await api.get('/api/me');
            if (active) {
              setUser(result.data.user);
              await load('students');
            }
          } catch {
            if (active) {
              await auth.signOut();
              setUser(null);
              setError(
                'Esta conta não tem autorização para acessar o KOVIAN Gestão.'
              );
            }
          }
        }
      })
      .catch(() => {});
    return () => {
      active = false;
    };
  }, []);

  useEffect(() => {
    if (user) void load(section);
  }, [section, user]);

  const refreshReferenceData = async () => {
    const [studentsResult, modalitiesResult, classesResult, lessonsResult, enrollmentsResult, paymentsResult] = await Promise.all([
      api.get('/api/students'),
      api.get('/api/modalities'),
      api.get('/api/classes'),
      api.get('/api/lessons'),
      api.get('/api/enrollments'),
      api.get('/api/payments'),
    ]);
    setReferenceStudents(asRecordItems(studentsResult.data.items));
    setReferenceModalities(asRecordItems(modalitiesResult.data.items));
    setReferenceClasses(asRecordItems(classesResult.data.items));
    setReferenceLessons(asRecordItems(lessonsResult.data.items));
    setReferenceEnrollments(asRecordItems(enrollmentsResult.data.items));
    setReferencePayments(asRecordItems(paymentsResult.data.items));
  };

  useEffect(() => {
    if (!user) return;
    let active = true;
    Promise.all([api.get('/api/students'), api.get('/api/modalities'), api.get('/api/classes'), api.get('/api/lessons'), api.get('/api/enrollments'), api.get('/api/payments')])
      .then(([studentsResult, modalitiesResult, classesResult, lessonsResult, enrollmentsResult, paymentsResult]) => {
        if (!active) return;
        setReferenceStudents((studentsResult.data.items || []) as RecordItem[]);
        setReferenceModalities((modalitiesResult.data.items || []) as RecordItem[]);
        setReferenceClasses((classesResult.data.items || []) as RecordItem[]);
        setReferenceLessons((lessonsResult.data.items || []) as RecordItem[]);
        setReferenceEnrollments((enrollmentsResult.data.items || []) as RecordItem[]);
        setReferencePayments((paymentsResult.data.items || []) as RecordItem[]);
      })
      .catch(() => {
        if (active) setError('Não foi possível carregar a lista de alunos e modalidades. Atualize a tela e tente novamente.');
      });
    return () => { active = false; };
  }, [user]);

  useEffect(() => {
    if (!user || section !== 'reports') return;
    let active = true;
    Promise.all([api.get('/api/students'), api.get('/api/payments')])
      .then(([studentsResult, paymentsResult]) => {
        if (!active) return;
        const students = (studentsResult.data.items || []) as RecordItem[];
        const payments = (paymentsResult.data.items || []) as RecordItem[];
        const isActive = (student: RecordItem) => !/^(inativo|inactive|false|0)$/i.test(String(student.status ?? 'Ativo').trim());
        const activeStudents = students.filter(isActive);
        const today = new Date();
        const month = today.getMonth();
        const year = today.getFullYear();
        const paymentsThisMonth = payments.filter(payment => {
          const raw = String(payment.paidDate || '');
          const date = new Date(raw.length === 10 ? raw + 'T12:00:00' : raw);
          return Boolean(raw) && !Number.isNaN(date.getTime()) && date.getMonth() === month && date.getFullYear() === year;
        });
        const todayKey = [today.getFullYear(), String(today.getMonth() + 1).padStart(2, '0'), String(today.getDate()).padStart(2, '0')].join('-');
        const amountOf = (payment: RecordItem) => {
          const amount = Number(String(payment.amount ?? '0').replace(',', '.'));
          return Number.isFinite(amount) && amount > 0 ? amount : 0;
        };
        const isPaid = (payment: RecordItem) => /^(pago|paga|paid|quitado|recebido)$/i.test(String(payment.status || '').trim());
        const isPartial = (payment: RecordItem) => /parcial/i.test(String(payment.status || '').trim());
        const isUnpaid = (payment: RecordItem) => /pendente|atrasad|aberto|unpaid|pending|vencid|parcial/i.test(String(payment.status || '').trim());
        const receivedOf = (payment: RecordItem) => {
          const raw = payment.receivedAmount;
          if (raw != null && String(raw).trim() !== '') {
            const received = Number(String(raw).replace(',', '.'));
            return Number.isFinite(received) && received >= 0 ? Math.min(amountOf(payment), received) : 0;
          }
          return isPaid(payment) ? amountOf(payment) : 0;
        };
        const balanceOf = (payment: RecordItem) => {
          if (isPartial(payment) && (payment.receivedAmount == null || String(payment.receivedAmount).trim() === '')) return 0;
          return Math.max(0, amountOf(payment) - receivedOf(payment));
        };
        const overdueRecords = payments.filter(payment => {
          const due = String(payment.dueDate || '');
          return isUnpaid(payment) && /^\d{4}-\d{2}-\d{2}/.test(due) && due.slice(0, 10) < todayKey;
        });
        const outstandingRecords = payments.filter(payment => !isPaid(payment) && isUnpaid(payment));
        setDashboard({
          activeStudents: activeStudents.length,
          inactiveStudents: students.length - activeStudents.length,
          monthlyProjection: activeStudents.reduce((sum, student) => sum + (Number(String(student.monthlyFee ?? '0').replace(',', '.')) || 0), 0),
          overduePayments: overdueRecords.length,
          overdueAmount: overdueRecords.reduce((sum, payment) => sum + balanceOf(payment), 0),
          outstandingAmount: outstandingRecords.reduce((sum, payment) => sum + balanceOf(payment), 0),
          paidAmountThisMonth: paymentsThisMonth.reduce((sum, payment) => sum + receivedOf(payment), 0),
          paymentsThisMonth: paymentsThisMonth.length,
        });
      })
      .catch(() => {});
    return () => { active = false; };
  }, [section, user]);

  const filtered = useMemo(
    () => items.filter(item => {
      const matchesSearch = JSON.stringify(item).toLowerCase().includes(search.toLowerCase());
      const status = String(item.status ?? 'Ativo').toLowerCase();
      const isActive = !/^(inativo|inactive|false|0)$/.test(status);
      const matchesStudentStatus = section !== 'students' || studentStatusFilter === 'all' || (studentStatusFilter === 'active' ? isActive : !isActive);
      const dueDate = String(item.dueDate || '').slice(0, 10);
      const today = new Date();
      const todayKey = [today.getFullYear(), String(today.getMonth() + 1).padStart(2, '0'), String(today.getDate()).padStart(2, '0')].join('-');
      const paymentStatus = status.normalize('NFD').replace(/[\u0300-\u036f]/g, '');
      const overdue = /pendente|atrasad|aberto|unpaid|pending|parcial/.test(paymentStatus) && /^\d{4}-\d{2}-\d{2}$/.test(dueDate) && dueDate < todayKey;
      const matchesPaymentStatus = section !== 'payments' || paymentStatusFilter === 'all' || (paymentStatusFilter === 'overdue' ? overdue || /atrasad|vencid/.test(paymentStatus) : paymentStatus.includes(paymentStatusFilter));
      const matchesLeadStatus = section !== 'leads' || leadStatusFilter === 'all' || status === leadStatusFilter.toLowerCase();
      return matchesSearch && matchesStudentStatus && matchesPaymentStatus && matchesLeadStatus;
    }),
    [items, search, section, studentStatusFilter, paymentStatusFilter, leadStatusFilter]
  );

  const signIn = async () => {
    setError('');
    try {
      const result = await auth.signIn({
        scope: 'openid email profile offline_access',
      });
      const check = await api.get('/api/me');
      setUser(check.data.user || result.user);
      await load('students');
    } catch (e) {
      const code = (e as { code?: string })?.code;
      setError(
        code === 'popup_blocked'
          ? 'Permita a abertura de pop-ups para entrar com Google.'
          : 'Login cancelado ou não autorizado. Use a conta Google administradora.'
      );
    }
  };

  const save = async () => {
    const requiredKeys: Record<string, string[]> = {
      students: ['name', 'modality'],
      leads: ['name', 'status'],
      modalities: ['name'],
      classes: ['name', 'modality', 'days', 'time', 'capacity'],
      enrollments: ['student', 'studentId', 'classId', 'startDate'],
      lessons: ['date', 'classId'],
      attendance: ['lessonId', 'studentId', 'status'],
      payments: ['student', 'amount', 'dueDate', 'status'], 
    };
    if ((section === 'enrollments' || section === 'attendance') && !form.studentId) {
      setError('Selecione um aluno cadastrado para vincular pelo ID.');
      return;
    }
    const requiredFields = current.fields.filter(([key]) => (requiredKeys[section] || []).includes(key));
    const missing = requiredFields.find(([key]) => !form[key]?.trim());
    if (missing) {
      setError('Preencha o campo ' + missing[1] + '.');
      return;
    }
    const numericRules: Record<string, { min: number; max?: number; label: string }> = {
      frequency: { min: 1, max: 7, label: 'Frequência semanal' },
      dueDay: { min: 1, max: 28, label: 'Dia de vencimento' },
      duration: { min: 1, max: 600, label: 'Duração' },
      capacity: { min: 1, max: 500, label: 'Vagas totais' },
      monthlyFee: { min: 0, label: 'Mensalidade' },
      amount: { min: 0.01, label: 'Valor da cobrança' },
      receivedAmount: { min: 0, label: 'Valor recebido' },
      price: { min: 0, label: 'Mensalidade' },
    };
    for (const [key, rule] of Object.entries(numericRules)) {
      if (form[key] == null || form[key].trim() === '') continue;
      const value = Number(form[key].replace(',', '.'));
      if (!Number.isFinite(value) || value < rule.min || (rule.max != null && value > rule.max)) {
        setError(rule.max != null
          ? rule.label + ' deve ficar entre ' + rule.min + ' e ' + rule.max + '.'
          : rule.min > 0 ? rule.label + ' deve ser maior que zero.' : rule.label + ' não pode ser negativo.');
        return;
      }
    }
    if (section === 'payments' && form.receivedAmount?.trim() && form.amount?.trim()) {
      const amount = Number(form.amount.replace(',', '.'));
      const received = Number(form.receivedAmount.replace(',', '.'));
      if (Number.isFinite(amount) && Number.isFinite(received) && received > amount) {
        setError('O valor recebido não pode ser maior que o valor da cobrança.');
        return;
      }
    }
    setSaving(true);
    setError('');
    try {
      if (editing) {
        await api.put('/api/' + section + '/' + editing.id, form);
      } else {
        await api.post('/api/' + section, form);
      }
      setForm({});
      setAdding(false);
      setEditing(null);
      await load(section);
      if (section === 'students' || section === 'modalities' || section === 'classes' || section === 'lessons') {
        try {
          await refreshReferenceData();
        } catch {
          setError('Cadastro salvo, mas não foi possível atualizar as listas relacionadas. Atualize a tela antes de continuar.');
        }
      }
    } catch {
      setError(
        'Não foi possível salvar. Verifique os dados e tente novamente.'
      );
    } finally {
      setSaving(false);
    }
  };

  const startEditing = (item: RecordItem) => {
    setEditing(item);
    setAdding(true);
    setError('');
    setForm({
      ...Object.fromEntries(current.fields.map(([key]) => [key, String(item[key] ?? '')])),
      ...(item.studentId != null ? { studentId: String(item.studentId) } : {}),
    });
    window.scrollTo({ top: 0, behavior: 'smooth' });
  };

  const exportCsv = () => {
    const fields = current.fields as readonly (readonly [string, string])[];
    if (!filtered.length || !fields.length) {
      setError('Não há registros para exportar.');
      return;
    }
    const escapeCell = (value: unknown) => '"' + String(value ?? '').replace(/"/g, '""') + '"';
    const rows = [fields.map(([, label]) => escapeCell(label)).join(';'), ...filtered.map(item => fields.map(([key]) => escapeCell(item[key])).join(';'))];
    const blob = new Blob(['\uFEFF' + rows.join('\r\n')], { type: 'text/csv;charset=utf-8;' });
    const url = URL.createObjectURL(blob);
    const link = document.createElement('a');
    link.href = url;
    link.download = 'kovian-' + section + '-' + new Date().toISOString().slice(0, 10) + '.csv';
    document.body.appendChild(link);
    link.click();
    link.remove();
    window.setTimeout(() => URL.revokeObjectURL(url), 1000);
  };

  const generateMonthlyPayments = async () => {
    const now = new Date();
    const month = [now.getFullYear(), String(now.getMonth() + 1).padStart(2, '0')].join('-');
    if (!window.confirm('Gerar mensalidades pendentes para os alunos ativos de ' + month + '? Registros já existentes para o mês serão ignorados.')) return;
    setError('');
    setLoading(true);
    try {
      const result = await api.post('/api/payments/generate-monthly', { month });
      await load('payments');
      setError('Mensalidades de ' + month + ': ' + Number(result.data.created || 0) + ' criada(s), ' + Number(result.data.skipped || 0) + ' ignorada(s).');
    } catch {
      setError('Não foi possível gerar as mensalidades. Confira a conexão e tente novamente.');
    } finally {
      setLoading(false);
    }
  };

  const generateRecurringLessons = async () => {
    const now = new Date();
    const dateValue = (date: Date) => [date.getFullYear(), String(date.getMonth() + 1).padStart(2, '0'), String(date.getDate()).padStart(2, '0')].join('-');
    const end = new Date(now.getFullYear(), now.getMonth(), now.getDate() + 30);
    const startDate = dateValue(now);
    const endDate = dateValue(end);
    if (!window.confirm('Gerar aulas recorrentes de ' + startDate + ' até ' + endDate + ' para as turmas ativas? Aulas já existentes serão ignoradas.')) return;
    setError('');
    setLoading(true);
    try {
      const result = await api.post('/api/lessons/generate-recurring', { startDate, endDate });
      await load('lessons');
      try { await refreshReferenceData(); } catch { /* the generation result is already persisted */ }
      setError('Agenda gerada: ' + Number(result.data.createdLessons || 0) + ' aula(s) e ' + Number(result.data.createdAttendance || 0) + ' chamada(s) criada(s).');
    } catch (e) {
      const status = (e as { status?: number })?.status;
      setError(status === 409
        ? 'Geração bloqueada por segurança: uma lista atingiu o limite atual. É necessário implementar paginação antes de gerar mais aulas.'
        : 'Não foi possível gerar a agenda. Confira se as turmas e matrículas estão cadastradas e tente novamente.');
    } finally {
      setLoading(false);
    }
  };

  const startStudentPayment = (student: RecordItem) => {
    const now = new Date();
    const dueDay = Math.min(28, Math.max(1, Number(student.dueDay) || 10));
    const due = new Date(now.getFullYear(), now.getMonth(), dueDay);
    const dateValue = (date: Date) => [date.getFullYear(), String(date.getMonth() + 1).padStart(2, '0'), String(date.getDate()).padStart(2, '0')].join('-');
    setSection('payments');
    setAdding(true);
    setEditing(null);
    setSearch('');
    setError('');
    setForm({ student: String(student.name || ''), studentId: String(student.id || ''), amount: String(student.monthlyFee || ''), dueDate: dateValue(due), paidDate: '', status: 'Pendente' });
    window.scrollTo({ top: 0, behavior: 'smooth' });
  };

  const importStudents = async (file?: File) => {
    if (!file) return;
    setError('');
    setImporting(true);
    try {
      const text = await file.text();
      const firstLine = text.split(/\r?\n/, 1)[0] || '';
      const delimiter = (firstLine.match(/;/g) || []).length >= (firstLine.match(/,/g) || []).length ? ';' : ',';
      const parseLine = (line: string) => {
        const cells: string[] = [];
        let value = '';
        let quoted = false;
        for (let i = 0; i < line.length; i++) {
          const char = line[i];
          if (char === '"' && quoted && line[i + 1] === '"') { value += '"'; i++; }
          else if (char === '"') quoted = !quoted;
          else if (char === delimiter && !quoted) { cells.push(value.trim()); value = ''; }
          else value += char;
        }
        cells.push(value.trim());
        return cells;
      };
      const lines = text.replace(/^\uFEFF/, '').split(/\r?\n/);
      const firstNonEmpty = lines.findIndex(line => line.trim());
      if (firstNonEmpty < 0) throw new Error('O CSV não contém alunos.');
      const normalize = (value: string) => value.normalize('NFD').replace(/[\u0300-\u036f]/g, '').toLowerCase().replace(/[^a-z0-9]+/g, '');
      const firstCells = parseLine(lines[firstNonEmpty]).map(normalize);
      const isAppExport = firstCells[0] === 'table' && firstCells[1] === 'students';
      const headerIndex = isAppExport ? firstNonEmpty + 1 : firstNonEmpty;
      if (!lines[headerIndex]?.trim()) throw new Error('Não encontrei o cabeçalho dos alunos no CSV.');
      const headers = parseLine(lines[headerIndex]).map(normalize);
      const find = (row: string[], names: string[]) => {
        const index = headers.findIndex(header => names.includes(header));
        return index >= 0 ? (row[index] || '').trim() : '';
      };
      let dataLines = lines.slice(headerIndex + 1);
      if (isAppExport) {
        const nextSection = dataLines.findIndex(line => !line.trim());
        if (nextSection >= 0) dataLines = dataLines.slice(0, nextSection);
      } else {
        dataLines = dataLines.filter(line => line.trim());
      }
      const records = dataLines.map(line => {
        const row = parseLine(line);
        const cents = find(row, ['feecents', 'mensalidadecentavos', 'valorcentavos']);
        const fee = find(row, ['monthlyfee', 'mensalidade', 'valor', 'fee']);
        const rawFee = cents ? String(Number(cents.replace(/[^0-9-]/g, '')) / 100) : fee.replace(/R\$\s?/gi, '').replace(/\./g, '').replace(',', '.');
        const active = find(row, ['active', 'ativo', 'status']);
        return {
          name: find(row, ['name', 'nome', 'aluno']),
          phone: find(row, ['phone', 'telefone', 'celular', 'whatsapp']),
          modality: find(row, ['modality', 'modalidade']),
          frequency: find(row, ['frequency', 'frequencia', 'frequenciasemanal']),
          monthlyFee: rawFee && Number.isFinite(Number(rawFee)) ? String(Number(rawFee)) : '',
          dueDay: find(row, ['dueday', 'diavencimento', 'diadevencimento']),
          startDate: find(row, ['startdate', 'datainicio', 'inicio']),
          status: /^(0|false|inativo|inact|inactive)$/i.test(active) ? 'Inativo' : (/^(1|true|ativo|active)$/i.test(active) || !active ? 'Ativo' : active),
          notes: find(row, ['notes', 'observacoes', 'obs']),
        };
      }).filter(record => record.name);
      if (!records.length) throw new Error('Nenhum aluno com nome válido foi encontrado.');
      const result = await api.post('/api/students/import', { records });
      setSection('students');
      setSearch('');
      await load('students');
      let referenceRefreshFailed = false;
      try {
        await refreshReferenceData();
      } catch {
        referenceRefreshFailed = true;
      }
      const imported = Number(result.data.imported || 0);
      const skipped = Number(result.data.skipped || 0);
      setError('Importação concluída: ' + imported + ' aluno(s) incluído(s)' + (skipped ? ', ' + skipped + ' duplicado(s) ignorado(s).' : '.') + (referenceRefreshFailed ? ' Atualize a tela para recarregar as listas relacionadas.' : ''));
    } catch (e) {
      setError(e instanceof Error ? e.message : 'Não foi possível importar o arquivo CSV.');
    } finally {
      setImporting(false);
    }
  };

  const remove = async (id: string) => {
    if (
      !window.confirm('Excluir este registro? Esta ação não pode ser desfeita.')
    )
      return;
    try {
      await api.delete('/api/' + section + '/' + id);
      await load(section);
    } catch {
      setError('Não foi possível excluir o registro.');
    }
  };

  if (!user)
    return (
      <main className="login-shell">
        <div className="login-card">
          <img className="brand-mark brand-mark-image" src={`${import.meta.env.BASE_URL}kovian-icon.svg`} alt="Logo oficial KOVIAN" />
          <p className="eyebrow">GESTÃO INTELIGENTE</p>
          <h1>
            KOVIAN <span>Gestão</span>
          </h1>
          <p className="muted">Seu estúdio organizado em um só lugar.</p>
          <button className="primary google" onClick={signIn}>
            <span className="google-g">G</span> Entrar com Google
          </button>
          <p className="fine">
            Acesso exclusivo à conta administradora autorizada.
          </p>
          {error && <p className="error">{error}</p>}
        </div>
      </main>
    );

  return (
    <div className="layout">
      <aside className="sidebar">
        <div className="brand">
          <img className="brand-mark brand-mark-image small" src={`${import.meta.env.BASE_URL}kovian-icon.svg`} alt="Logo oficial KOVIAN" />
          <div className="brand-title">
            <b>KOVIAN</b>
            <small>GESTÃO</small>
          </div>
          <div className="mobile-account" aria-label="Usuário conectado">
            <span className="mobile-user-name">{user.name || 'Administrador'}</span>
            <button
              className="mobile-logout"
              onClick={async () => {
                await auth.signOut();
                setUser(null);
                setItems([]);
              }}
            >
              <LogOut size={14} /> Sair
            </button>
          </div>
        </div>
        <nav aria-label="Menu principal">
          {sections.map(s => (
            <button
              key={s.id}
              className={section === s.id ? 'nav-item active' : 'nav-item'}
              onClick={() => {
                setSection(s.id);
                setSearch('');
                setAdding(false);
                setEditing(null);
              }}
            >
              <s.icon size={18} />
              {s.label}
            </button>
          ))}
          {ecosystemApps.filter(app => app.href).map(app => (
            <a key={app.label} className="nav-item ecosystem-link" href={app.href} target="_blank" rel="noopener noreferrer">
              <app.icon size={18} />
              {app.label}
            </a>
          ))}
        </nav>
        <div className="sidebar-bottom">
          <div className="user-chip">
            <div className="avatar">
              {(user.name || user.email || 'R').slice(0, 1).toUpperCase()}
            </div>
            <div className="user-text">
              <b>{user.name || 'Administrador'}</b>
            </div>
          </div>
          <button
            className="logout"
            onClick={async () => {
              await auth.signOut();
              setUser(null);
              setItems([]);
            }}
          >
            <LogOut size={17} /> Sair
          </button>
        </div>
      </aside>
      <main className="main">
        <header className="topbar">
          <div>
            <p className="eyebrow">PAINEL ADMINISTRATIVO</p>
            <h1>{current.label}</h1>
          </div>
          <button
            className="icon-button"
            onClick={() => void load()}
            aria-label="Atualizar"
          >
            <RefreshCw size={18} />
          </button>
        </header>
        {error && (
          <div className="notice">
            {error}
            <button onClick={() => setError('')}>×</button>
          </div>
        )}
        {section === 'reports' ? (
          <>
            <div className="stats-grid dashboard-stats">
              <button className="stat-card stat-action" onClick={() => setSection('students')}>
                <span><UserCheck size={16} /> Alunos ativos</span>
                <strong>{dashboard.activeStudents}</strong>
                <small>{dashboard.inactiveStudents} inativos · tocar para abrir alunos</small>
              </button>
              <div className="stat-card">
                <span><Wallet size={16} /> Receita mensal prevista</span>
                <strong>{dashboard.monthlyProjection.toLocaleString('pt-BR', { style: 'currency', currency: 'BRL' })}</strong>
                <small>Somatório das mensalidades dos alunos ativos</small>
              </div>
              <button className="stat-card stat-action" onClick={() => setSection('payments')}>
                <span><AlertCircle size={16} /> Pagamentos em atraso</span>
                <strong>{dashboard.overduePayments}</strong>
                <small>{dashboard.overdueAmount.toLocaleString('pt-BR', { style: 'currency', currency: 'BRL' })} vencidos · tocar para abrir</small>
              </button>
              <button className="stat-card stat-action" onClick={() => setSection('payments')}>
                <span><Wallet size={16} /> Em aberto</span>
                <strong>{dashboard.outstandingAmount.toLocaleString('pt-BR', { style: 'currency', currency: 'BRL' })}</strong>
                <small>Saldo restante quando o valor recebido está informado; parciais antigas sem valor recebido são omitidas</small>
              </button>
              <button className="stat-card">
                <span><CreditCard size={16} /> Recebido neste mês</span>
                <strong>{dashboard.paidAmountThisMonth.toLocaleString('pt-BR', { style: 'currency', currency: 'BRL' })}</strong>
                <small>Valores marcados como pagos com data neste mês</small>
              </button>
              <button className="stat-card stat-action" onClick={() => setSection('payments')}>
                <span><Clock3 size={16} /> Pagamentos neste mês</span>
                <strong>{dashboard.paymentsThisMonth}</strong>
                <small>Registros com data de pagamento neste mês</small>
              </button>
            </div>
            <section className="panel occupancy-panel">
              <div className="occupancy-heading">
                <div><h2>Ocupação das turmas</h2><p className="muted">Matrículas ativas em relação às vagas cadastradas</p></div>
                <strong>{occupancyPercent}%</strong>
              </div>
              <div className="occupancy-bar" role="progressbar" aria-valuenow={Math.min(100, occupancyPercent)} aria-valuemin={0} aria-valuemax={100} aria-label="Ocupação das turmas">
                <span style={{ width: Math.min(100, occupancyPercent) + '%' }} />
              </div>
              <div className="occupancy-meta"><span>{occupiedSeats} matrículas ativas</span><span>{totalSeats} vagas · {activeClasses.length} turmas ativas</span></div>
              {occupancyPercent > 100 && <p className="occupancy-warning">Atenção: as matrículas atuais excedem a capacidade total cadastrada. Revise as turmas e matrículas.</p>}
            </section>
            <section className="panel reminders-panel">
              <div className="occupancy-heading">
                <div><h2>Próximos vencimentos</h2><p className="muted">Pendências nos próximos 7 dias, incluindo atrasos</p></div>
                <button className="secondary" onClick={() => setSection('payments')}>Ver pagamentos</button>
              </div>
              <div className="reminder-grid">
                <button className="reminder-card" onClick={() => setSection('payments')}>
                  <span>Mensalidades em aberto</span>
                  <strong>{paymentReminders.length}</strong>
                  <small>Com vencimento até {reminderHorizon}</small>
                </button>
                <button className="reminder-card" onClick={() => setSection('enrollments')}>
                  <span>Matrículas a renovar</span>
                  <strong>{enrollmentReminders.length}</strong>
                  <small>Encerram até {reminderHorizon}</small>
                </button>
              </div>
              <p className="calendar-note">Este painel apenas sinaliza pendências dentro do sistema. Não envia mensagens nem altera cobranças automaticamente.</p>
            </section>
            <section className="panel dashboard-shortcuts">
              <div>
                <h2>Acesso rápido</h2>
                <p className="muted">Vá direto às tarefas mais frequentes.</p>
              </div>
              <div className="shortcut-grid">
                <button className="secondary" onClick={() => { setSection('students'); setAdding(true); setEditing(null); setForm({}); }}><Plus size={17} /> Novo aluno</button>
                <button className="secondary" onClick={() => { setSection('payments'); setAdding(true); setEditing(null); setForm({}); }}><CreditCard size={17} /> Registrar pagamento</button>
                <button className="secondary" onClick={() => { setSection('lessons'); setAdding(true); setEditing(null); setForm({}); }}><CalendarDays size={17} /> Registrar aula</button>
                <button className="secondary" onClick={() => setSection('modalities')}><Layers size={17} /> Ver modalidades</button>
              </div>
            </section>
            <section className="panel dashboard-summary">
              <h2>Resumo dos cadastros</h2>
              <div className="summary-list">
                {sections.filter(s => s.id !== 'reports').map(s => (
                  <button key={s.id} onClick={() => setSection(s.id)}><span><s.icon size={17} /> {s.label}</span><strong>{counts[s.id] ?? '—'}</strong></button>
                ))}
              </div>
            </section>
          </>
        ) : (
          <>
            {section === 'lessons' && (
              <section className="panel calendar-panel">
                <div className="calendar-heading">
                  <div><h2>Calendário semanal</h2><p className="muted">{calendarMonthLabel}</p></div>
                  <div className="calendar-nav">
                    <button className={calendarView === 'week' ? 'primary' : 'secondary'} onClick={() => { setCalendarView('week'); setCalendarOffset(0); }}>Semana</button>
                    <button className={calendarView === 'month' ? 'primary' : 'secondary'} onClick={() => { setCalendarView('month'); setCalendarOffset(0); }}>Mês</button>
                    <button className="secondary" onClick={() => setCalendarOffset(value => value - 1)} aria-label={calendarView === 'week' ? 'Semana anterior' : 'Mês anterior'}>‹</button>
                    <button className="secondary" onClick={() => setCalendarOffset(0)}>Hoje</button>
                    <button className="secondary" onClick={() => setCalendarOffset(value => value + 1)} aria-label={calendarView === 'week' ? 'Próxima semana' : 'Próximo mês'}>›</button>
                  </div>
                </div>
                <div className="calendar-grid">
                  {calendarDays.map(day => {
                    const dayLessons = items.filter(item => String(item.date || '').slice(0, 10) === day.key);
                    const scheduledClasses = referenceClasses.filter(item =>
                      classOccursOn(item, day.date) &&
                      !/^(inativo|inactive|false|0)$/i.test(String(item.status ?? 'Ativo').trim()) &&
                      !dayLessons.some(lesson => String(lesson.classId || '') === String(item.id))
                    );
                    return <div className={day.inMonth ? "calendar-day" : "calendar-day outside-month"} key={day.key}>
                      <div className="calendar-day-heading"><b>{day.label}</b><span>{day.shortDate}</span></div>
                      {scheduledClasses.map(item => <div className="calendar-event recurring" key={'class-' + item.id}><b>{String(item.time || '—').slice(0, 5)} · {String(item.name || 'Turma')}</b><span>{String(item.modality || 'Modalidade')} · {String(item.capacity || '—')} vagas</span><small>Turma recorrente</small></div>)}
                      {dayLessons.map(item => <div className="calendar-event" key={'lesson-' + item.id}><b>{String(item.time || '—').slice(0, 5)} · {String(item.student || item.className || 'Aula')}</b><span>{String(item.modality || 'Modalidade')} · {String(item.status || 'Agendada')}</span><small>{String(item.attendance || 'Presença pendente')}</small></div>)}
                      {!scheduledClasses.length && !dayLessons.length && <p className="calendar-empty">Sem aulas</p>}
                    </div>;
                  })}
                </div>
                <p className="calendar-note">As turmas ativas aparecem conforme os dias cadastrados. Use “Gerar próximos 30 dias” para criar as aulas e as chamadas das matrículas vigentes. Aulas já existentes são preservadas.</p>
              </section>
            )}
            <div className="toolbar">
              <div className="search">
                <Search size={17} />
                <input
                  value={search}
                  onChange={e => setSearch(e.target.value)}
                  placeholder={'Buscar ' + current.label.toLowerCase()}
                  aria-label={'Buscar ' + current.label.toLowerCase()}
                />
              </div>
              {section === 'students' && (
                <select className="status-filter" value={studentStatusFilter} onChange={e => setStudentStatusFilter(e.target.value)} aria-label="Filtrar situação dos alunos">
                  <option value="all">Todos os alunos</option>
                  <option value="active">Ativos</option>
                  <option value="inactive">Inativos</option>
                </select>
              )}
              {section === 'payments' && (
                <select className="status-filter" value={paymentStatusFilter} onChange={e => setPaymentStatusFilter(e.target.value)} aria-label="Filtrar pagamentos por situação">
                  <option value="all">Todos os pagamentos</option>
                  <option value="pendente">Pendentes</option>
                  <option value="pago">Pagos</option>
                  <option value="parcial">Parciais</option>
                  <option value="overdue">Atrasados</option>
                </select>
              )}
              {section === 'leads' && (
                <select className="status-filter" value={leadStatusFilter} onChange={e => setLeadStatusFilter(e.target.value)} aria-label="Filtrar leads por etapa">
                  <option value="all">Todas as etapas</option>
                  <option value="novo">Novos</option>
                  <option value="contatado">Contatados</option>
                  <option value="qualificado">Qualificados</option>
                  <option value="convertido">Convertidos</option>
                  <option value="perdido">Perdidos</option>
                </select>
              )}
              <div className="toolbar-actions">
                <button className="secondary export-button" onClick={exportCsv} disabled={loading || filtered.length === 0}>
                  <Download size={16} /> Exportar CSV
                </button>
                {section === 'lessons' && (
                  <button className="secondary monthly-generate-button" onClick={() => void generateRecurringLessons()} disabled={loading}>
                    <RefreshCw size={16} /> Gerar próximos 30 dias
                  </button>
                )}
                {section === 'payments' && (
                  <button className="secondary monthly-generate-button" onClick={() => void generateMonthlyPayments()} disabled={loading}>
                    <RefreshCw size={16} /> Gerar mensalidades do mês
                  </button>
                )}
                {section === 'students' && (
                  <>
                    <input className="file-input" id="student-csv" type="file" accept=".csv,text/csv" onChange={e => { void importStudents(e.target.files?.[0]); e.currentTarget.value = ''; }} />
                    <label className="secondary import-button" htmlFor="student-csv"><Upload size={17} /> {importing ? 'Importando…' : 'Importar CSV'}</label>
                  </>
                )}
                <button
                  className="primary"
                  onClick={() => {
                    setAdding(!adding);
                    setEditing(null);
                    setForm({});
                    setError('');
                  }}
                >
                  <Plus size={17} /> Novo cadastro
                </button>
              </div>
            </div>
            {adding && (
              <section className="panel form-panel">
                <h2>{editing ? 'Editar cadastro' : 'Novo registro'}</h2>
                <div className="form-grid">
                  {current.fields.filter(([key]) => section !== 'attendance' || !['classId', 'className', 'date'].includes(key)).map(([key, label]) => (
                    <label key={key}>
                      {label}
                      {key === 'status' ? (
                        <select
                          value={form[key] || (section === 'students' || section === 'classes' || section === 'enrollments' ? 'Ativo' : section === 'leads' ? 'Novo' : section === 'payments' ? 'Pendente' : '')}
                          onChange={e => setForm(p => ({ ...p, [key]: e.target.value }))}
                        >
                          {(section === 'students' || section === 'classes' || section === 'enrollments' ? ['Ativo', 'Inativo'] : section === 'leads' ? ['Novo', 'Contatado', 'Qualificado', 'Convertido', 'Perdido'] : section === 'payments' ? ['Pendente', 'Pago', 'Parcial', 'Atrasado'] : section === 'attendance' ? ['Pendente', 'Presente', 'Falta', 'Falta justificada', 'Reposição'] : ['Agendada', 'Realizada', 'Cancelada']).map(value => <option key={value} value={value}>{value}</option>)}
                        </select>
                      ) : key === 'modality' ? (
                        <select
                          required={section === 'students' || section === 'lessons'}
                          value={form[key] || ''}
                          onChange={e => {
                            const value = e.target.value;
                            const selected = referenceModalities.find(item => String(item.name || '') === value);
                            setForm(p => ({
                              ...p,
                              [key]: value,
                              ...(section === 'students' && selected ? {
                                ...(selected.price != null && String(selected.price).trim() !== '' ? { monthlyFee: String(selected.price) } : {}),
                                ...(selected.frequency != null && String(selected.frequency).trim() !== '' ? { frequency: String(selected.frequency) } : {}),
                              } : {}),
                            }));
                          }}
                        >
                          <option value="">{referenceModalities.length ? 'Selecione uma modalidade cadastrada' : 'Nenhuma modalidade cadastrada'}</option>
                          {form[key] && !referenceModalities.some(item => String(item.name) === form[key]) && <option value={form[key]}>{form[key]} (atual)</option>}
                          {referenceModalities.map(item => (
                            <option key={item.id} value={String(item.name || '')}>
                              {String(item.name || 'Modalidade')}
                            </option>
                          ))}
                        </select>
                      ) : key === 'lessonId' ? (
                        <select required value={form.lessonId || ''} onChange={e => {
                          const selected = referenceLessons.find(item => String(item.id) === e.target.value);
                          setForm(p => ({ ...p, lessonId: selected ? String(selected.id) : '', classId: String(selected?.classId || ''), className: String(selected?.className || ''), date: String(selected?.date || ''), ...(selected?.modality ? { modality: String(selected.modality) } : {}) }));
                        }}>
                          <option value="">Selecione uma aula</option>
                          {referenceLessons.filter(item => String(item.classId || '') !== '').map(item => <option key={item.id} value={String(item.id)}>{String(item.date || '')} · {String(item.time || '').slice(0, 5)} · {String(item.className || 'Turma')}</option>)}
                        </select>
                      ) : key === 'classId' ? (
                        <select required value={form.classId || ''} onChange={e => {
                          const selected = referenceClasses.find(item => String(item.id) === e.target.value);
                          setForm(p => ({ ...p, classId: selected ? String(selected.id) : '', className: String(selected?.name || ''), ...(section === 'lessons' && selected ? { modality: String(selected.modality || p.modality || ''), time: String(selected.time || p.time || ''), duration: String(selected.duration || p.duration || '') } : {}) }));
                        }}>
                          <option value="">{referenceClasses.length ? 'Selecione uma turma' : 'Cadastre uma turma primeiro'}</option>
                          {form.classId && !referenceClasses.some(item => String(item.id) === String(form.classId)) && <option value={form.classId}>{form.className || 'Turma vinculada'} (registro antigo)</option>}
                          {referenceClasses.filter(item => !/^(inativo|inactive|false|0)$/i.test(String(item.status ?? 'Ativo').trim())).map(item => <option key={item.id} value={String(item.id)}>{String(item.name || 'Turma')} · {String(item.days || '')} · {String(item.time || '')}</option>)}
                        </select>
                      ) : key === 'attendance' ? (
                        <select value={form[key] || 'Pendente'} onChange={e => setForm(p => ({ ...p, [key]: e.target.value }))}>
                          {['Pendente', 'Presente', 'Falta', 'Reposição'].map(value => <option key={value} value={value}>{value}</option>)}
                        </select>
                      ) : key === 'student' ? (
                        <select
                          required={section === 'lessons' || section === 'payments' || section === 'enrollments' || section === 'attendance'}
                          value={form.studentId && referenceStudents.some(item => String(item.id) === String(form.studentId)) ? String(form.studentId) : (form[key] ? 'legacy:' + form[key] : '')}
                          onChange={e => {
                            const value = e.target.value;
                            const selected = referenceStudents.find(item => String(item.id) === value);
                            setForm(p => ({
                              ...p,
                              [key]: String(selected?.name || ''),
                              studentId: selected ? String(selected.id) : '',
                              ...(selected && section === 'payments' ? {
                                ...(selected.monthlyFee != null ? { amount: String(selected.monthlyFee) } : {}),
                                ...(!p.dueDate ? { dueDate: (() => {
                                  const now = new Date();
                                  const day = Math.min(28, Math.max(1, Number(selected.dueDay) || 10));
                                  return [now.getFullYear(), String(now.getMonth() + 1).padStart(2, '0'), String(day).padStart(2, '0')].join('-');
                                })() } : {}),
                                ...(!p.status ? { status: 'Pendente' } : {}),
                              } : {}),
                              ...(selected && (section === 'lessons' || section === 'enrollments' || section === 'attendance') && selected.modality ? { modality: String(selected.modality) } : {}),
                            }));
                          }}
                        >
                          <option value="">{referenceStudents.length ? 'Selecione um aluno cadastrado' : 'Nenhum aluno cadastrado'}</option>
                          {form[key] && (!form.studentId || !referenceStudents.some(item => String(item.id) === String(form.studentId))) && <option value={'legacy:' + form[key]}>{form[key]} (cadastro antigo)</option>}
                          {referenceStudents
                            .filter(item => section !== 'lessons' || !/^(inativo|inactive|false|0)$/i.test(String(item.status ?? 'Ativo').trim()))
                            .map(item => (
                              <option key={item.id} value={String(item.id || '')}>
                                {String(item.name || 'Aluno')}
                                {referenceStudents.filter(candidate => String(candidate.name || '').trim().toLocaleLowerCase('pt-BR') === String(item.name || '').trim().toLocaleLowerCase('pt-BR')).length > 1
                                  ? ' · ' + (String(item.phone || '').trim() || ('ID ' + String(item.id || '').slice(-4)))
                                  : ''}
                                {/^(inativo|inactive|false|0)$/i.test(String(item.status ?? 'Ativo').trim()) ? ' · Inativo' : ''}
                              </option>
                            ))}
                        </select>
                      ) : (
                        <input
                          type={['startDate', 'date', 'dueDate', 'paidDate', 'nextFollowUp'].includes(key) ? 'date' : key === 'time' ? 'time' : ['monthlyFee', 'amount', 'price', 'frequency', 'dueDay'].includes(key) ? 'number' : key === 'email' ? 'email' : 'text'}
                          inputMode={['monthlyFee', 'amount', 'price', 'frequency', 'dueDay'].includes(key) ? 'decimal' : undefined}
                          min={key === 'frequency' || key === 'dueDay' ? '1' : key === 'amount' ? '0.01' : ['monthlyFee', 'price'].includes(key) ? '0' : undefined}
                          step={['monthlyFee', 'amount', 'price'].includes(key) ? '0.01' : ['frequency', 'dueDay'].includes(key) ? '1' : undefined}
                          value={key === 'time' ? String(form[key] || '').slice(0, 5) : form[key] || ''}
                          onChange={e => setForm(p => ({ ...p, [key]: e.target.value }))}
                          placeholder={label}
                        />
                      )}
                    </label>
                  ))}
                </div>
                <div className="form-actions">
                  <button
                    className="secondary"
                    onClick={() => { setAdding(false); setEditing(null); setForm({}); }}
                  >
                    Cancelar
                  </button>
                  <button className="primary" onClick={() => void save()} disabled={saving || loading}>
                    <Check size={16} /> {saving ? 'Salvando…' : editing ? 'Salvar alterações' : 'Salvar cadastro'}
                  </button>
                </div>
              </section>
            )}
            <section className="panel table-panel">
              {loading ? (
                <div className="empty">Carregando registros…</div>
              ) : filtered.length === 0 ? (
                <div className="empty">
                  <div className="empty-icon">
                    <current.icon size={22} />
                  </div>
                  <b>Nenhum registro encontrado</b>
                  <span>Adicione um cadastro para começar.</span>
                </div>
              ) : (
                <div className={section + '-table table-wrap'}>
                  <table>
                    <thead>
                      <tr>
                        {current.fields.map(([key, label]) => (
                          <th key={key}>{label}</th>
                        ))}
                        <th></th>
                      </tr>
                    </thead>
                    <tbody>
                      {filtered.map(item => (
                        <tr key={item.id}>
                          {current.fields.map(([key, label]) => (
                            <td key={key} data-label={label}>
                              {String((key === 'classId' ? referenceClasses.find(klass => String(klass.id) === String(item[key]))?.name : key === 'lessonId' ? (() => { const lesson = referenceLessons.find(candidate => String(candidate.id) === String(item[key])); return lesson ? String(lesson.date || '') + ' · ' + String(lesson.time || '').slice(0, 5) + ' · ' + String(lesson.className || 'Aula') : item[key]; })() : item[key]) ?? '—')}
                            </td>
                          ))}
                          <td data-label="Ações" className="row-actions">
                            <button
                              className="edit-button"
                              onClick={() => startEditing(item)}
                              aria-label={'Editar ' + String(item.name ?? item.id)}
                            >
                              <Pencil size={15} /> <span>Editar</span>
                            </button>
                            {section === 'students' && (
                              <button
                                className="quick-payment-button"
                                onClick={() => startStudentPayment(item)}
                                aria-label={'Registrar pagamento de ' + String(item.name ?? item.id)}
                                title="Registrar pagamento"
                              >
                                <CreditCard size={15} /> <span>Pagamento</span>
                              </button>
                            )}
                            <button
                              className="delete"
                              onClick={() => void remove(item.id)}
                            >
                              Excluir
                            </button>
                          </td>
                        </tr>
                      ))}
                    </tbody>
                  </table>
                </div>
              )}
            </section>
          </>
        )}
        <footer>
          KOVIAN Gestão <span>•</span> Dados privados da sua operação
        </footer>
      </main>
    </div>
  );
}
export default App;
