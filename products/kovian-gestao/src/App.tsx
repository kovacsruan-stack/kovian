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
  Wallet,
  Clock3,
  AlertCircle,
} from 'lucide-react';

type RecordItem = { id: string; [key: string]: unknown };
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
    id: 'lessons',
    label: 'Aulas',
    icon: CalendarDays,
    fields: [
      ['student', 'Aluno'],
      ['modality', 'Modalidade'],
      ['date', 'Data'],
      ['time', 'Horário'],
      ['status', 'Status'],
    ],
  },
  {
    id: 'payments',
    label: 'Pagamentos',
    icon: CreditCard,
    fields: [
      ['student', 'Aluno'],
      ['amount', 'Valor (R$)'],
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
  const [counts, setCounts] = useState<Record<string, number>>({});
  const [loading, setLoading] = useState(false);
  const [error, setError] = useState('');
  const [search, setSearch] = useState('');
  const [form, setForm] = useState<Record<string, string>>({});
  const [adding, setAdding] = useState(false);
  const [editing, setEditing] = useState<RecordItem | null>(null);
  const [importing, setImporting] = useState(false);
  const [studentStatusFilter, setStudentStatusFilter] = useState('all');
  const [paymentStatusFilter, setPaymentStatusFilter] = useState('all');
  const [dashboard, setDashboard] = useState({ activeStudents: 0, inactiveStudents: 0, monthlyProjection: 0, overduePayments: 0, paymentsThisMonth: 0 });

  const current = sections.find(s => s.id === section)!;
  const load = async (target = section) => {
    setLoading(true);
    setError('');
    try {
      const result = await api.get('/api/' + target);
      setItems(result.data.items || []);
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
        const overduePayments = payments.filter(payment => {
          const status = String(payment.status || '').toLowerCase();
          const due = String(payment.dueDate || '');
          const isUnpaid = /pendente|atrasad|aberto|unpaid|pending|vencid|parcial/i.test(status);
          return isUnpaid && /^\d{4}-\d{2}-\d{2}/.test(due) && due.slice(0, 10) < todayKey;
        }).length;
        setDashboard({
          activeStudents: activeStudents.length,
          inactiveStudents: students.length - activeStudents.length,
          monthlyProjection: activeStudents.reduce((sum, student) => sum + (Number(String(student.monthlyFee ?? '0').replace(',', '.')) || 0), 0),
          overduePayments,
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