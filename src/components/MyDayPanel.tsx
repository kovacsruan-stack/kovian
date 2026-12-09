import React, { useCallback, useEffect, useMemo, useRef, useState } from "react";
import {
  CalendarDays,
  Clock3,
  Users,
  CheckCircle2,
  XCircle,
  MessageSquare,
  Sparkles,
  RefreshCw,
  Wallet,
  Dumbbell,
  Copy,
  Check,
  ChevronRight,
  Send,
  AlertTriangle,
  Trophy,
  Video,
  Activity,
  Star,
  Baby,
  Bot,
  Rocket,
  Plus,
  ArrowUpRight,
  ChevronDown,
} from "lucide-react";
import {
  listBookings,
  listCustomers,
  listServices,
  listFinanceDocuments,
  getFinanceRevenueSummary,
  listCustomerGuardians,
  listTrainerAssessments,
  updateBookingStatus,
  askKoviAssistant,
  type Booking,
  type Customer,
  type Service,
  type FinanceDocument,
  type FinanceRevenueSummary,
  type TrainerPhysicalAssessment,
  type ApiClientOptions,
  type KoviAssistantChatResponse,
} from "../lib/api";

export interface MyDayPanelProps {
  tenantSlug: string;
  apiOptions: ApiClientOptions;
  timeZone: string;
  onNavigateToTrainer?: () => void;
  onNavigateToAgenda?: () => void;
  onNavigateToFinance?: () => void;
  onNavigateToCustomers?: () => void;
  onNavigateToMessages?: () => void;
  onNavigateToStudent360?: (customerId: string) => void;
  onNewBookingClick?: (type?: string) => void;
}

type QuickMessage = {
  type: string;
  title: string;
  audience: string;
  text: string;
};

const QUICK_MESSAGES: QuickMessage[] = [
  {
    type: "LEMBRETE_TREINO",
    title: "Lembrete de treino",
    audience: "Aluno individual",
    text: "Olá! Passando para lembrar do seu treino de hoje no Studio RK. Qualquer imprevisto, avise a gente por aqui.",
  },
  {
    type: "TURMA_INFANTIL",
    title: "Aviso da turma infantil",
    audience: "Pais e responsáveis",
    text: "Olá! Hoje temos aula de Treinamento Funcional Kids no Studio RK. Lembre-se de enviar uma garrafinha de água e tênis confortável.",
  },
  {
    type: "ALUNO_AUSENTE",
    title: "Acompanhamento de aluno",
    audience: "Relacionamento",
    text: "Olá! Sentimos sua falta nos treinos. Está tudo bem? Quando puder, fale com a gente para organizarmos seu retorno.",
  },
  {
    type: "COBRANCA_CORDIAL",
    title: "Lembrete de mensalidade",
    audience: "Financeiro",
    text: "Olá! Identificamos uma mensalidade em aberto no seu cadastro do Studio RK. Quando puder, entre em contato para conferirmos a situação.",
  },
];

const ATTENDANCE_STATUSES = new Set(["PENDING", "CONFIRMED"]);

function dateKeyInTimeZone(value: Date, timeZone: string): string {
  const parts = new Intl.DateTimeFormat("en-CA", {
    timeZone,
    year: "numeric",
    month: "2-digit",
    day: "2-digit",
  }).formatToParts(value);
  const part = (type: string) => parts.find((item) => item.type === type)?.value ?? "";
  return part("year") + "-" + part("month") + "-" + part("day");
}

function formatTime(value: string, timeZone: string): string {
  const date = new Date(value);
  if (!Number.isFinite(date.getTime())) return "Horário inválido";
  return date.toLocaleTimeString("pt-BR", {
    timeZone,
    hour: "2-digit",
    minute: "2-digit",
  });
}

function getGreeting(_hour: number): string {
  return "Bem-vindo";
}

function handleKeyboardActivation(
  event: React.KeyboardEvent<HTMLElement>,
  action: () => void,
): void {
  if (event.key !== "Enter" && event.key !== " ") return;
  event.preventDefault();
  action();
}

export const MyDayPanel: React.FC<MyDayPanelProps> = ({
  tenantSlug,
  apiOptions,
  timeZone,
  onNavigateToTrainer,
  onNavigateToAgenda,
  onNavigateToFinance,
  onNavigateToCustomers,
  onNavigateToMessages,
  onNavigateToStudent360,
  onNewBookingClick,
}) => {
  const [bookings, setBookings] = useState<Booking[]>([]);
  const [customers, setCustomers] = useState<Customer[]>([]);
  const [services, setServices] = useState<Service[]>([]);
  const [financeDocs, setFinanceDocs] = useState<FinanceDocument[]>([]);
  const [financeSummary, setFinanceSummary] = useState<FinanceRevenueSummary[]>([]);
  const [financeSummaryError, setFinanceSummaryError] = useState<string | null>(null);
  const [assessments, setAssessments] = useState<TrainerPhysicalAssessment[]>([]);
  const [loading, setLoading] = useState(true);
  const [refreshing, setRefreshing] = useState(false);
  const [loadError, setLoadError] = useState<string | null>(null);
  const [notice, setNotice] = useState<string | null>(null);
  const [busyBookingId, setBusyBookingId] = useState<string | null>(null);
  const [copiedType, setCopiedType] = useState<string | null>(null);
  const [copyError, setCopyError] = useState<string | null>(null);
  const loadGenerationRef = useRef(0);

  // Meta Mensal Configurável
  const [monthlyGoal, setMonthlyGoal] = useState<number | null>(null);
  const [isEditingGoal, setIsEditingGoal] = useState(false);
  const [goalInputValue, setGoalInputValue] = useState("");

  // Assistente Treinador Ruan IA
  const [aiPrompt, setAiPrompt] = useState("");
  const [aiBusy, setAiBusy] = useState(false);
  const [aiResponse, setAiResponse] = useState<KoviAssistantChatResponse | null>(null);
  const [showAiModal, setShowAiModal] = useState(false);

  // Dropdown Novo Atendimento no card de boas-vindas
  const [showQuickActionMenu, setShowQuickActionMenu] = useState(false);

  const safeTimeZone = useMemo(() => {
    try {
      new Intl.DateTimeFormat("pt-BR", { timeZone });
      return timeZone;
    } catch {
      return "America/Sao_Paulo";
    }
  }, [timeZone]);

  const currentHour = useMemo(() => {
    try {
      const parts = new Intl.DateTimeFormat("pt-BR", {
        timeZone: safeTimeZone,
        hour: "numeric",
        hourCycle: "h23",
      }).formatToParts(new Date());
      return parseInt(parts.find((p) => p.type === "hour")?.value || "9", 10);
    } catch {
      return new Date().getHours();
    }
  }, [safeTimeZone]);

  const greetingText = useMemo(() => getGreeting(currentHour), [currentHour]);
  const todayKey = useMemo(() => dateKeyInTimeZone(new Date(), safeTimeZone), [safeTimeZone]);
  const todayLabel = useMemo(
    () =>
      new Date().toLocaleDateString("pt-BR", {
        timeZone: safeTimeZone,
        weekday: "long",
        day: "numeric",
        month: "long",
      }),
    [safeTimeZone]
  );

  // Carregar Meta Mensal do LocalStorage
  useEffect(() => {
    try {
      const saved = localStorage.getItem(`kovian:monthly-goal:${tenantSlug}`);
      if (saved && !isNaN(parseFloat(saved))) {
        const parsed = parseFloat(saved);
        setMonthlyGoal(parsed);
        setGoalInputValue(parsed.toString());
      } else {
        setMonthlyGoal(null);
        setGoalInputValue("");
      }
    } catch {
      setMonthlyGoal(null);
    }
  }, [tenantSlug]);

  const handleSaveGoal = (valStr: string) => {
    const val = parseFloat(valStr.replace(/[^\d.,]/g, "").replace(",", "."));
    if (!Number.isFinite(val) || val <= 0) {
      localStorage.removeItem(`kovian:monthly-goal:${tenantSlug}`);
      setMonthlyGoal(null);
      setGoalInputValue("");
      setIsEditingGoal(false);
      return;
    }
    localStorage.setItem(`kovian:monthly-goal:${tenantSlug}`, val.toString());
    setMonthlyGoal(val);
    setGoalInputValue(val.toString());
    setIsEditingGoal(false);
  };

  const loadData = useCallback(
    async (isInitial = false) => {
      const generation = ++loadGenerationRef.current;
      if (isInitial) setLoading(true);
      else setRefreshing(true);
      setLoadError(null);
      setFinanceSummaryError(null);
      try {
        const [fetchedBookings, fetchedCustomers, fetchedServices] = await Promise.all([
          listBookings(tenantSlug, apiOptions),
          listCustomers(tenantSlug, apiOptions),
          listServices(tenantSlug, apiOptions),
        ]);
        if (generation !== loadGenerationRef.current) return;
        setBookings(fetchedBookings);
        setCustomers(fetchedCustomers);
        setServices(fetchedServices);

        // A lista paginada alimenta pendências; KPIs usam agregação no banco sem limite de 200 itens.
        try {
          const fetchedDocs = await listFinanceDocuments(tenantSlug, apiOptions, 200);
          if (generation !== loadGenerationRef.current) return;
          setFinanceDocs(fetchedDocs);
        } catch (cause) {
          if (generation !== loadGenerationRef.current) return;
          setFinanceDocs([]);
        }

        try {
          const monthStart = `${todayKey.slice(0, 7)}-01`;
          const rollingStartDate = new Date(`${todayKey}T12:00:00.000Z`);
          rollingStartDate.setUTCDate(rollingStartDate.getUTCDate() - 29);
          const rollingStart = rollingStartDate.toISOString().slice(0, 10);
          const summary = await getFinanceRevenueSummary(tenantSlug, {
            monthStart, rollingStart, endDate: todayKey, timeZone: safeTimeZone,
          }, apiOptions);
          if (generation !== loadGenerationRef.current) return;
          setFinanceSummary(summary);
          setFinanceSummaryError(null);
        } catch (cause) {
          if (generation !== loadGenerationRef.current) return;
          setFinanceSummary([]);
          setFinanceSummaryError(cause instanceof Error ? cause.message : "Não foi possível carregar os indicadores financeiros.");
        }

        try {
          const fetchedAssessments = await listTrainerAssessments(tenantSlug, apiOptions);
          if (generation !== loadGenerationRef.current) return;
          setAssessments(fetchedAssessments);
        } catch {
          if (generation !== loadGenerationRef.current) return;
          setAssessments([]);
        }
      } catch (cause) {
        if (generation !== loadGenerationRef.current) return;
        setLoadError(
          cause instanceof Error ? cause.message : "Não foi possível carregar a rotina do Studio RK."
        );
      } finally {
        if (generation === loadGenerationRef.current) {
          setLoading(false);
          setRefreshing(false);
        }
      }
    },
    [tenantSlug, apiOptions, todayKey, safeTimeZone]
  );

  useEffect(() => {
    void loadData(true);
    return () => {
      // Invalidates pending responses when the tenant, API identity or component changes.
      loadGenerationRef.current += 1;
    };
  }, [loadData]);

  // Atendimentos do dia
  const todayBookings = useMemo(
    () =>
      bookings
        .filter((booking) => {
          const startsAt = new Date(booking.startsAt);
          return (
            Number.isFinite(startsAt.getTime()) &&
            dateKeyInTimeZone(startsAt, safeTimeZone) === todayKey
          );
        })
        .sort((left, right) => left.startsAt.localeCompare(right.startsAt)),
    [bookings, safeTimeZone, todayKey]
  );

  // Cálculos Reais de KPIs
  const activeStudentsCount = useMemo(
    () => customers.filter((c) => c.status === "ACTIVE").length,
    [customers]
  );

  const onlineCount = useMemo(() => {
    return todayBookings.filter((b) => {
      const s = services.find((srv) => srv.id === b.serviceId);
      const name = (s?.name || "").toLowerCase();
      return name.includes("online") || name.includes("consultoria");
    }).length;
  }, [todayBookings, services]);

  const presencialCount = todayBookings.length - onlineCount;

  // KPIs financeiros usam baixas reais agregadas no banco, sem truncamento da lista operacional.
  const currentMonthRevenue = useMemo(() => {
    const brl = financeSummary.find((item) => item.currency.toUpperCase() === "BRL");
    const amount = Number(brl?.monthAmount ?? 0);
    return Number.isFinite(amount) && amount > 0 ? amount : 0;
  }, [financeSummary]);

  const currentMonthOtherCurrencyTotals = useMemo(() => financeSummary
    .filter((item) => item.currency.toUpperCase() !== "BRL")
    .map((item) => [item.currency.toUpperCase(), Number(item.monthAmount)] as [string, number])
    .filter(([, amount]) => Number.isFinite(amount) && amount > 0), [financeSummary]);

  const past30DaysRevenue = useMemo(() => {
    const brl = financeSummary.find((item) => item.currency.toUpperCase() === "BRL");
    const amount = Number(brl?.rollingAmount ?? 0);
    return Number.isFinite(amount) && amount > 0 ? amount : 0;
  }, [financeSummary]);

  // Recebíveis em aberto, ordenados por vencimento. Nenhum pagamento é baixado automaticamente.
  const openReceivables = useMemo(() => {
    const today = dateKeyInTimeZone(new Date(), safeTimeZone);
    return financeDocs
      .filter((doc) =>
        doc.kind === "RECEIVABLE" &&
        (doc.status === "OPEN" || doc.status === "PARTIALLY_SETTLED") &&
        Number(doc.outstandingAmount) > 0
      )
      .map((doc) => ({ ...doc, overdue: doc.dueDate < today, outstanding: Number(doc.outstandingAmount) }))
      .filter((doc) => Number.isFinite(doc.outstanding) && doc.outstanding > 0)
      .sort((left, right) => left.dueDate.localeCompare(right.dueDate));
  }, [financeDocs, safeTimeZone]);

  const overdueReceivables = useMemo(
    () => openReceivables.filter((doc) => doc.overdue),
    [openReceivables]
  );
  const sumByCurrency = useCallback((documents: typeof openReceivables) => {
    const totals = new Map<string, number>();
    for (const document of documents) {
      const currency = /^[A-Z]{3}$/.test(document.currency) ? document.currency : "BRL";
      totals.set(currency, (totals.get(currency) ?? 0) + document.outstanding);
    }
    return [...totals.entries()].sort(([left], [right]) => left.localeCompare(right));
  }, []);
  const outstandingTotals = useMemo(() => sumByCurrency(openReceivables), [openReceivables, sumByCurrency]);
  const overdueTotals = useMemo(() => sumByCurrency(overdueReceivables), [overdueReceivables, sumByCurrency]);
  const formatMoney = useCallback((amount: number, currency: string) => amount.toLocaleString("pt-BR", {
    style: "currency",
    currency: /^[A-Z]{3}$/.test(currency) ? currency : "BRL",
  }), []);

  const prepareCollectionMessage = useCallback(async (document: FinanceDocument) => {
    const customer = customers.find((item) => item.id === document.customerId);
    if (!customer) {
      setNotice("Este recebível não está vinculado a um aluno. Abra o Financeiro para conferir o contato antes de cobrar.");
      return;
    }
    // Abre a janela no clique inicial para evitar bloqueio de popup durante a consulta assíncrona do responsável.
    const whatsappWindow = window.open("about:blank", "_blank");
    if (!whatsappWindow) {
      setNotice("O navegador bloqueou a nova janela. Permita pop-ups para abrir o WhatsApp.");
      return;
    }
    whatsappWindow.opener = null;

    let phone = customer.phone ?? "";
    try {
      // Para Funcional Kids, prioriza o responsável financeiro cadastrado.
      const guardians = await listCustomerGuardians(tenantSlug, customer.id, apiOptions);
      const primaryGuardian = guardians.find((guardian) => guardian.isPrimaryContact && guardian.guardianPhone);
      const anyGuardian = guardians.find((guardian) => guardian.guardianPhone);
      phone = primaryGuardian?.guardianPhone ?? anyGuardian?.guardianPhone ?? phone;
    } catch {
      // Permite preparar a mensagem mesmo se ainda não houver responsáveis associados.
    }
    const digits = phone.replace(/\D/g, "");
    if (digits.length < 10 || digits.length > 15) {
      whatsappWindow.close();
      setNotice("Não há telefone válido cadastrado para este aluno ou responsável. Confira o cadastro antes de enviar a cobrança.");
      return;
    }
    const dueDate = new Date(document.dueDate + "T12:00:00");
    const dueDateLabel = Number.isFinite(dueDate.getTime()) ? dueDate.toLocaleDateString("pt-BR") : document.dueDate;
    const message = [
      "Olá! Tudo bem?",
      "Estou entrando em contato sobre o pagamento de " + (document.description || "aulas no Studio RK") + ".",
      "Valor em aberto: " + formatMoney(Number(document.outstandingAmount) || 0, document.currency) + ".",
      "Vencimento: " + dueDateLabel + ".",
      "Se você já realizou o pagamento, pode desconsiderar esta mensagem e nos avisar para conferirmos. Obrigado!",
    ].join("\n");
    whatsappWindow.location.href = "https://wa.me/" + digits + "?text=" + encodeURIComponent(message);
    setNotice("Mensagem preparada no WhatsApp. Revise o destinatário e o texto antes de enviar.");
  }, [apiOptions, customers, formatMoney, tenantSlug]);
  const formattedMonthRevenue = useMemo(() => {
    if (financeSummaryError) return "Indisponível";
    return currentMonthRevenue.toLocaleString("pt-BR", {
      style: "currency",
      currency: "BRL",
    });
  }, [currentMonthRevenue, financeSummaryError]);

  // Progresso real da Meta do Mês
  const goalProgress = useMemo(() => {
    if (financeSummaryError || !monthlyGoal || monthlyGoal <= 0) return null;
    return Math.min(100, Math.round((currentMonthRevenue / monthlyGoal) * 100));
  }, [currentMonthRevenue, financeSummaryError, monthlyGoal]);

  // Frequência real nos últimos 30 dias-calendário do Studio RK.
  const firstThirtyDayKey = useMemo(() => {
    const firstDay = new Date(`${todayKey}T12:00:00.000Z`);
    firstDay.setUTCDate(firstDay.getUTCDate() - 29);
    return firstDay.toISOString().slice(0, 10);
  }, [todayKey]);

  const past30DaysAttendanceRate = useMemo(() => {
    const pastBookings = bookings.filter((booking) => {
      const startsAt = new Date(booking.startsAt);
      if (!Number.isFinite(startsAt.getTime())) return false;
      const bookingDateKey = dateKeyInTimeZone(startsAt, safeTimeZone);
      return bookingDateKey >= firstThirtyDayKey && bookingDateKey <= todayKey;
    });
    const completed = pastBookings.filter((booking) => booking.status === "COMPLETED").length;
    const noShows = pastBookings.filter((booking) => booking.status === "NO_SHOW").length;
    const total = completed + noShows;
    if (total === 0) return null;
    return Math.round((completed / total) * 100);
  }, [bookings, firstThirtyDayKey, safeTimeZone, todayKey]);

  const formattedPast30DaysRevenue = useMemo(() => {
    if (financeSummaryError) return "Indisponível";
    return past30DaysRevenue.toLocaleString("pt-BR", {
      style: "currency",
      currency: "BRL",
    });
  }, [financeSummaryError, past30DaysRevenue]);

  // Próximas Ações Reais derivadas do banco
  const dynamicActions = useMemo(() => {
    const actions: { id: string; text: string; num: number; type: "overdue" | "assessment" | "absent" }[] = [];
    const now = new Date();

    // 1. Mensalidades vencidas
    const overdueDocs = financeDocs.filter(
      (d) =>
        d.kind === "RECEIVABLE" &&
        (d.status === "OPEN" || d.status === "PARTIALLY_SETTLED") &&
        new Date(d.dueDate) < now
    );
    if (overdueDocs.length > 0) {
      actions.push({
        id: "overdue",
        num: actions.length + 1,
        text: `${overdueDocs.length} ${overdueDocs.length === 1 ? "mensalidade em aberto vencida" : "mensalidades em aberto vencidas"}`,
        type: "overdue",
      });
    }

    // 2. Alunos ativos sem avaliação há mais de 60 dias
    const activeStudents = customers.filter((c) => c.status === "ACTIVE");
    const sixtyDaysMs = 60 * 24 * 60 * 60 * 1000;
    const studentsNeedingAssessment = activeStudents.filter((student) => {
      const studentAssessments = assessments.filter((a) => a.customerId === student.id);
      if (studentAssessments.length === 0) return true;
      const latestDate = Math.max(...studentAssessments.map((a) => new Date(a.assessedAt).getTime()));
      return now.getTime() - latestDate > sixtyDaysMs;
    });
    if (studentsNeedingAssessment.length > 0) {
      actions.push({
        id: "assessment",
        num: actions.length + 1,
        text: `${studentsNeedingAssessment.length} ${studentsNeedingAssessment.length === 1 ? "aluno ativo sem avaliação recente (>60d)" : "alunos ativos sem avaliação recente (>60d)"}`,
        type: "assessment",
      });
    }

    // 3. Alunos ausentes nos últimos 7 dias
    const sevenDaysAgo = new Date();
    sevenDaysAgo.setDate(sevenDaysAgo.getDate() - 7);
    const recentNoShows = bookings.filter((b) => {
      const d = new Date(b.startsAt);
      return b.status === "NO_SHOW" && d >= sevenDaysAgo;
    });
    if (recentNoShows.length > 0) {
      actions.push({
        id: "absent",
        num: actions.length + 1,
        text: `Enviar mensagem de retorno para ${recentNoShows.length} ${recentNoShows.length === 1 ? "aluno ausente" : "alunos ausentes"}`,
        type: "absent",
      });
    }

    return actions;
  }, [financeDocs, customers, assessments, bookings]);

  // Presença e Falta com garantia de confirmação de rede
  const handleStatusChange = async (booking: Booking, newStatus: "COMPLETED" | "NO_SHOW") => {
    if (busyBookingId || !ATTENDANCE_STATUSES.has(booking.status)) return;
    setBusyBookingId(booking.id);
    setNotice(null);
    setLoadError(null);
    try {
      await updateBookingStatus(tenantSlug, booking.id, { status: newStatus }, apiOptions);
      setBookings((prev) =>
        prev.map((b) => (b.id === booking.id ? { ...b, status: newStatus } : b))
      );
      setNotice(
        newStatus === "COMPLETED"
          ? "Presença confirmada no atendimento."
          : "Falta registrada no atendimento."
      );
    } catch (cause) {
      setLoadError(
        cause instanceof Error ? cause.message : "Não foi possível atualizar o atendimento."
      );
    } finally {
      setBusyBookingId(null);
    }
  };

  const handleCopyText = async (message: QuickMessage) => {
    setCopyError(null);
    try {
      if (!navigator.clipboard?.writeText) {
        throw new Error("A cópia não está disponível neste ambiente.");
      }
      await navigator.clipboard.writeText(message.text);
      setCopiedType(message.type);
      setNotice("Mensagem copiada para a área de transferência. Cole no WhatsApp.");
      setTimeout(() => setCopiedType(null), 3000);
    } catch (cause) {
      setCopyError(cause instanceof Error ? cause.message : "Não foi possível copiar a mensagem.");
    }
  };

  const handleAskAi = async (promptText: string) => {
    const question = promptText.trim();
    if (!question || aiBusy) return;
    setAiBusy(true);
    setAiPrompt(question);
    setAiResponse(null);
    try {
      const response = await askKoviAssistant(tenantSlug, question, apiOptions);
      setAiResponse(response);
    } catch (cause) {
      setAiResponse({
        reply:
          "Não foi possível consultar o assistente agora: " +
          (cause instanceof Error ? cause.message : "erro de conexão."),
        toolUsed: null,
      });
    } finally {
      setAiBusy(false);
    }
  };

  // Frases motivacionais rotativas Studio RK
  const motivationalQuotes = [
    { quote: "Consistência gera resultados.", sub: "Disciplina, constância e propósito levam mais longe." },
    { quote: "Você inspira resultados!", sub: "Cada atendimento é uma oportunidade de transformar uma vida." },
    { quote: "Pequenos avanços merecem celebração.", sub: "Mantenha seus alunos focados no progresso diário." },
  ];
  const motivational = motivationalQuotes[1];

  return (
    <div className="fitness-dashboard-root" data-module="overview">
      {/* Texto semântico para contrato operacional */}
      <h2 className="sr-only">Meu dia de trabalho - Studio RK</h2>

      {/* 1. SEÇÃO DE BOAS-VINDAS / GREETING HEADER */}
      <div className="fitness-welcome-banner">
        <div className="fitness-welcome-left">
          <div className="fitness-rk-badge" aria-hidden="true">
            <span>RK</span>
          </div>
          <div className="fitness-welcome-text">
            <h1>
              {greetingText}, Ruan!
            </h1>
            <p><span className="fitness-date-chip"><CalendarDays size={13} />{todayLabel}</span><span className="fitness-welcome-separator" aria-hidden="true">·</span>Vamos fazer a diferença hoje? 💪</p>
          </div>
        </div>

        <div className="fitness-welcome-right">
          <button
            type="button"
            className="fitness-refresh-btn"
            onClick={() => void loadData()}
            disabled={refreshing}
            title="Atualizar dados do dia"
          >
            <RefreshCw size={15} className={refreshing ? "is-spinning" : ""} />
            <span>{refreshing ? "Atualizando…" : "Atualizar"}</span>
          </button>

          <div className="fitness-action-dropdown-wrap">
            <button
              type="button"
              className="fitness-cta-button"
              onClick={() => setShowQuickActionMenu((v) => !v)}
              aria-expanded={showQuickActionMenu}
            >
              <Plus size={16} />
              <span>Novo Atendimento</span>
              <ChevronDown size={14} />
            </button>

            {showQuickActionMenu && (
              <div className="fitness-dropdown-menu" role="menu">
                <button
                  type="button"
                  className="fitness-dropdown-item"
                  onClick={() => {
                    setShowQuickActionMenu(false);
                    if (onNewBookingClick) onNewBookingClick("presencial");
                    else if (onNavigateToAgenda) onNavigateToAgenda();
                  }}
                >
                  <Dumbbell size={15} /> Novo atendimento presencial
                </button>
                <button
                  type="button"
                  className="fitness-dropdown-item"
                  onClick={() => {
                    setShowQuickActionMenu(false);
                    if (onNewBookingClick) onNewBookingClick("online");
                    else if (onNavigateToAgenda) onNavigateToAgenda();
                  }}
                >
                  <Video size={15} /> Nova consultoria online
                </button>
                <button
                  type="button"
                  className="fitness-dropdown-item"
                  onClick={() => {
                    setShowQuickActionMenu(false);
                    if (onNewBookingClick) onNewBookingClick("funcional_adulto");
                    else if (onNavigateToAgenda) onNavigateToAgenda();
                  }}
                >
                  <Activity size={15} /> Nova sessão de funcional adulto
                </button>
                <button
                  type="button"
                  className="fitness-dropdown-item"
                  onClick={() => {
                    setShowQuickActionMenu(false);
                    if (onNewBookingClick) onNewBookingClick("funcional_kids");
                    else if (onNavigateToAgenda) onNavigateToAgenda();
                  }}
                >
                  <Baby size={15} /> Nova sessão de funcional infantil
                </button>
                <button
                  type="button"
                  className="fitness-dropdown-item"
                  onClick={() => {
                    setShowQuickActionMenu(false);
                    if (onNewBookingClick) onNewBookingClick("avaliacao");
                    else if (onNavigateToTrainer) onNavigateToTrainer();
                  }}
                >
                  <Star size={15} /> Nova avaliação física
                </button>
              </div>
            )}
          </div>
        </div>
      </div>

      {notice && (
        <div className="auth-notice" role="status">
          <CheckCircle2 size={16} /> <span>{notice}</span>
        </div>
      )}
      {loadError && (
        <div className="auth-error" role="alert">
          <AlertTriangle size={16} /> <span>{loadError}</span>
        </div>
      )}

      <section className="kovian-operations-center" aria-labelledby="kovian-operations-title">
        <div className="kovian-operations-heading">
          <div>
            <span className="kovian-operations-eyebrow">CENTRAL DE OPERAÇÕES</span>
            <h2 id="kovian-operations-title">Prioridades do seu negócio</h2>
            <p>Indicadores e ações calculados a partir dos dados carregados do Studio RK.</p>
          </div>
          <span className={dynamicActions.length > 0 ? "kovian-operations-status has-pending" : "kovian-operations-status"}>
            <span aria-hidden="true" />{dynamicActions.length > 0 ? `${dynamicActions.length} prioridade(s)` : "Tudo em dia"}
          </span>
        </div>
        <div className="kovian-operations-grid">
          <article className="kovian-operation-card">
            <span className="kovian-operation-icon"><Users size={18} /></span>
            <div><small>Alunos ativos</small><strong>{activeStudentsCount}</strong><span>Cadastros com status ativo</span></div>
            <button type="button" onClick={onNavigateToCustomers} aria-label="Abrir gestão de alunos"><ChevronRight size={17} /></button>
          </article>
          <article className="kovian-operation-card">
            <span className="kovian-operation-icon"><CalendarDays size={18} /></span>
            <div><small>Agenda de hoje</small><strong>{todayBookings.length}</strong><span>{presencialCount} presenciais · {onlineCount} online</span></div>
            <button type="button" onClick={onNavigateToAgenda} aria-label="Abrir agenda"><ChevronRight size={17} /></button>
          </article>
          <article className={overdueReceivables.length ? "kovian-operation-card is-warning" : "kovian-operation-card"}>
            <span className="kovian-operation-icon"><Wallet size={18} /></span>
            <div><small>Cobranças vencidas</small><strong>{overdueReceivables.length}</strong><span>{overdueReceivables.length ? "Precisam de conferência" : "Nenhuma vencida identificada"}</span></div>
            <button type="button" onClick={onNavigateToFinance} aria-label="Abrir financeiro"><ChevronRight size={17} /></button>
          </article>
          <article className={dynamicActions.some((action) => action.type === "assessment") ? "kovian-operation-card is-attention" : "kovian-operation-card"}>
            <span className="kovian-operation-icon"><Activity size={18} /></span>
            <div><small>Revisões de avaliação</small><strong>{dynamicActions.some((action) => action.type === "assessment") ? "!" : "—"}</strong><span>{dynamicActions.find((action) => action.type === "assessment")?.text ?? "Sem alerta de avaliação"}</span></div>
            <button type="button" onClick={onNavigateToTrainer} aria-label="Abrir avaliações"><ChevronRight size={17} /></button>
          </article>
        </div>
        {dynamicActions.length > 0 && (
          <div className="kovian-priority-list" aria-label="Ações recomendadas">
            <div className="kovian-priority-title"><AlertTriangle size={15} /><strong>Requer atenção</strong></div>
            {dynamicActions.map((action) => (
              <div className="kovian-priority-item" key={action.id}>
                <span>{action.text}</span>
                <button type="button" onClick={() => {
                  if (action.type === "overdue") onNavigateToFinance?.();
                  else if (action.type === "assessment") onNavigateToTrainer?.();
                  else onNavigateToMessages?.();
                }}>Resolver <ArrowUpRight size={14} /></button>
              </div>
            ))}
          </div>
        )}
      </section>

      {/* 2. OS 4 CARDS DE INDICADORES (TOP KPI METRICS) COM DADOS REAIS */}
      <div className="fitness-kpi-grid">
        {/* Card 1: Alunos Ativos (Roxo) */}
        <article
          className="fitness-card kpi-purple"
          onClick={onNavigateToCustomers}
          role="button"
          tabIndex={0}
          title="Ver gestão de alunos"
          aria-label={`Abrir alunos. ${activeStudentsCount} alunos ativos`}
          onKeyDown={(event) => handleKeyboardActivation(event, () => onNavigateToCustomers?.())}
        >
          <div className="kpi-header">
            <span className="kpi-icon-box purple-box"><Users size={20} /></span>
            <div className="kpi-badge-trend">Ativos</div>
          </div>
          <small className="kpi-label">Alunos Ativos</small>
          <strong className="kpi-value">{activeStudentsCount}</strong>
          <div className="kpi-mini-chart">
            <svg viewBox="0 0 100 24" className="sparkline-svg purple-line" aria-hidden="true">
              <path d="M 0 18 Q 20 8, 40 14 T 70 6 T 100 12" fill="none" strokeWidth="2.5" />
            </svg>
          </div>
        </article>

        {/* Card 2: Atendimentos de Hoje (Verde/Teal) */}
        <article
          className="fitness-card kpi-green"
          onClick={onNavigateToAgenda}
          role="button"
          tabIndex={0}
          title="Abrir agenda de hoje"
          aria-label={`Abrir agenda de hoje. ${todayBookings.length} atendimentos`}
          onKeyDown={(event) => handleKeyboardActivation(event, () => onNavigateToAgenda?.())}
        >
          <div className="kpi-header">
            <span className="kpi-icon-box green-box"><CalendarDays size={20} /></span>
            <span className="kpi-sub-badge">{todayBookings.length} agendados</span>
          </div>
          <small className="kpi-label">Hoje</small>
          <strong className="kpi-value">{todayBookings.length}</strong>
          <p className="kpi-details">
            {presencialCount} presenciais • {onlineCount} online
          </p>
        </article>

        {/* Card 3: Financeiro do Mês (Dourado/Âmbar) */}
        <article
          className="fitness-card kpi-amber"
          onClick={onNavigateToFinance}
          role="button"
          tabIndex={0}
          title="Ver financeiro do mês"
          aria-label={`Abrir financeiro. Faturamento do mês: ${formattedMonthRevenue}`}
          onKeyDown={(event) => handleKeyboardActivation(event, () => onNavigateToFinance?.())}
        >
          <div className="kpi-header">
            <span className="kpi-icon-box amber-box"><Wallet size={20} /></span>
            <div className="kpi-badge-trend">Mês atual</div>
          </div>
          <small className="kpi-label">Financeiro do Mês</small>
          <strong className="kpi-value">{formattedMonthRevenue}</strong>
          {financeSummaryError && (
            <p className="kpi-details" role="alert">Indicadores financeiros indisponíveis. Tente atualizar o painel.</p>
          )}
          {!financeSummaryError && currentMonthOtherCurrencyTotals.length > 0 && (
            <p className="kpi-details" aria-label="Receitas em outras moedas, não incluídas na meta em reais">
              {currentMonthOtherCurrencyTotals.map(([currency, amount]) => formatMoney(amount, currency)).join(" · ")} em outras moedas
            </p>
          )}
          <div className="kpi-mini-bars">
            <span style={{ height: currentMonthRevenue > 0 ? "40%" : "5%" }} />
            <span style={{ height: currentMonthRevenue > 0 ? "65%" : "5%" }} />
            <span style={{ height: currentMonthRevenue > 0 ? "50%" : "5%" }} />
            <span style={{ height: currentMonthRevenue > 0 ? "80%" : "5%" }} />
            <span style={{ height: currentMonthRevenue > 0 ? "100%" : "5%" }} />
          </div>
        </article>

        {/* Card 4: Meta do Mês (Azul) */}
        <article
          className="fitness-card kpi-blue"
          onClick={() => setIsEditingGoal(true)}
          role="button"
          tabIndex={0}
          title="Definir ou alterar meta de faturamento"
          aria-label="Configurar meta mensal de faturamento"
          onKeyDown={(event) => handleKeyboardActivation(event, () => setIsEditingGoal(true))}
        >
          <div className="kpi-header">
            <span className="kpi-icon-box blue-box"><Star size={20} /></span>
            <span className="kpi-sub-badge">
              {monthlyGoal
                ? `Alvo: ${monthlyGoal.toLocaleString("pt-BR", { style: "currency", currency: "BRL" })}`
                : "Definir meta"}
            </span>
          </div>
          <small className="kpi-label">Meta do Mês</small>
          <strong className="kpi-value">
            {financeSummaryError ? "Indisponível" : goalProgress !== null ? `${goalProgress}%` : "Não configurada"}
          </strong>
          <div
            className="kpi-progress-bar"
            role="progressbar"
            aria-label="Progresso da meta mensal em reais"
            aria-valuetext={financeSummaryError ? "Dados financeiros indisponíveis" : goalProgress !== null ? `${goalProgress}%` : "Meta não configurada"}
            aria-valuenow={goalProgress ?? 0}
            aria-valuemin={0}
            aria-valuemax={100}
          >
            <div className="kpi-progress-fill" style={{ width: `${goalProgress ?? 0}%` }} />
          </div>
        </article>
      </div>

      {/* 3. GRID CENTRAL: AGENDA DE HOJE + CARD MOTIVACIONAL */}
      <section className="fitness-card receivables-overview" aria-labelledby="receivables-overview-title">
        <div className="receivables-overview-header">
          <div>
            <h3 id="receivables-overview-title">Cobranças e valores a receber</h3>
            <p>Confira pendências e prepare uma mensagem individual pelo WhatsApp.</p>
          </div>
          <button type="button" className="fitness-text-link" onClick={onNavigateToFinance}>
            Abrir financeiro <ChevronRight size={14} />
          </button>
        </div>
        <div className="receivables-summary">
          <div>
            <span>Total em aberto</span>
            {outstandingTotals.length === 0 ? <strong>{formatMoney(0, "BRL")}</strong> : outstandingTotals.map(([currency, amount]) => (<strong key={currency}>{formatMoney(amount, currency)}</strong>))}
            <small>{openReceivables.length} cobrança(s)</small>
          </div>
          <div className={overdueReceivables.length > 0 ? "is-overdue" : ""}>
            <span>Em atraso</span>
            {overdueTotals.length === 0 ? <strong>{formatMoney(0, "BRL")}</strong> : overdueTotals.map(([currency, amount]) => (<strong key={currency}>{formatMoney(amount, currency)}</strong>))}
            <small>{overdueReceivables.length} vencida(s)</small>
          </div>
        </div>
        {openReceivables.length === 0 ? (
          <p className="receivables-empty">Nenhuma cobrança em aberto nos registros carregados.</p>
        ) : (
          <ul className="receivables-list">
            {openReceivables.slice(0, 5).map((document) => (
              <li key={document.id}>
                <div className="receivable-details">
                  <strong>{document.counterpartyName || "Aluno sem identificação"}</strong>
                  <span>{document.description}</span>
                  <small>
                    Vencimento: {new Date(document.dueDate + "T12:00:00").toLocaleDateString("pt-BR")}
                    {document.overdue ? " · Em atraso" : ""}
                  </small>
                </div>
                <div className="receivable-actions">
                  <strong>{formatMoney(document.outstanding, document.currency)}</strong>
                  <button type="button" onClick={() => void prepareCollectionMessage(document)}>
                    <MessageSquare size={14} /> Preparar cobrança
                  </button>
                </div>
              </li>
            ))}
          </ul>
        )}
        {openReceivables.length > 5 && (
          <p className="receivables-footnote">Exibindo as 5 cobranças mais próximas; veja o Financeiro para consultar as demais.</p>
        )}
      </section>
      <div className="fitness-middle-grid">
        {/* CARD ESQUERDO: SUA AGENDA DE HOJE */}
        <section className="fitness-card fitness-agenda-card" aria-labelledby="today-agenda-title">
          <div className="fitness-card-header">
            <div className="agenda-title-wrap">
              <CalendarDays size={20} className="icon-purple" />
              <h2 id="today-agenda-title">Sua Agenda de Hoje</h2>
            </div>
            {onNavigateToAgenda && (
              <button
                type="button"
                className="fitness-text-link"
                onClick={onNavigateToAgenda}
              >
                <span>Ver agenda</span>
                <ChevronRight size={15} />
              </button>
            )}
          </div>

          <p className="sr-only">Atendimentos de hoje</p>

          {loading ? (
            <p className="loading-note" role="status">Carregando atendimentos do Studio RK…</p>
          ) : todayBookings.length === 0 ? (
            <div className="live-empty-state">
              <CalendarDays size={26} />
              <strong>Nenhum atendimento agendado para hoje</strong>
              <p>Os atendimentos e turmas aparecerão organizados aqui assim que forem marcados.</p>
              {onNavigateToAgenda && (
                <button type="button" className="primary-button" onClick={onNavigateToAgenda}>
                  Abrir agenda completa
                </button>
              )}
            </div>
          ) : (
            <ul className="fitness-appointment-list">
              {todayBookings.map((booking) => {
                const customer = customers.find((c) => c.id === booking.customerId);
                const service = services.find((s) => s.id === booking.serviceId);
                const isOnline = /online|consultoria/i.test(service?.name || "");
                const isKids = /kids|infantil/i.test(service?.name || "");
                const isAssessment = /avaliação|avaliacao/i.test(service?.name || "");
                const canCheckIn = ATTENDANCE_STATUSES.has(booking.status);
                const isBusy = busyBookingId === booking.id;

                let iconNode = <Dumbbell size={16} className="apt-icon-dumbbell" />;
                if (isOnline) iconNode = <Video size={16} className="apt-icon-video" />;
                else if (isAssessment) iconNode = <Activity size={16} className="apt-icon-eval" />;
                else if (isKids) iconNode = <Baby size={16} className="apt-icon-kids" />;

                return (
                  <li key={booking.id} className="fitness-appointment-row">
                    <span className="apt-time">{formatTime(booking.startsAt, safeTimeZone)}</span>

                    <span className="apt-icon-wrapper" aria-hidden="true">
                      {iconNode}
                    </span>

                    <div className="apt-info">
                      <strong className="apt-student-name">
                        {customer ? (
                          onNavigateToStudent360 ? (
                            <button
                              type="button"
                              className="fitness-text-link"
                              style={{ fontWeight: 600, color: "inherit", textDecoration: "none", cursor: "pointer", border: "none", background: "none", padding: 0 }}
                              onClick={() => onNavigateToStudent360(customer.id)}
                              title={`Abrir ${customer.fullName} no Aluno 360°`}
                            >
                              {customer.fullName}
                            </button>
                          ) : (
                            customer.fullName
                          )
                        ) : (
                          "Aluno"
                        )}
                      </strong>
                      <span className="apt-separator">•</span>
                      <span className="apt-modality-label">
                        {service ? service.name : "Treino Presencial"}
                      </span>
                    </div>

                    <div className="apt-status-badge is-confirmed">
                      {booking.status === "COMPLETED"
                        ? "Presença registrada"
                        : booking.status === "CONFIRMED"
                        ? "Confirmado"
                        : booking.status === "NO_SHOW"
                        ? "Falta"
                        : booking.status}
                    </div>

                    {canCheckIn && (
                      <div className="apt-actions">
                        <button
                          type="button"
                          className="apt-checkin-btn"
                          disabled={isBusy}
                          onClick={() => void handleStatusChange(booking, "COMPLETED")}
                          title="Registrar presença"
                        >
                          <Check size={14} /> Presença
                        </button>
                        <button
                          type="button"
                          className="apt-noshow-btn"
                          disabled={isBusy}
                          onClick={() => void handleStatusChange(booking, "NO_SHOW")}
                          title="Registrar falta"
                        >
                          <XCircle size={14} /> Falta
                        </button>
                      </div>
                    )}
                  </li>
                );
              })}
            </ul>
          )}
        </section>

        {/* CARD DIREITO: MOTIVACIONAL STUDIO RK */}
        <aside className="fitness-card fitness-motivational-card">
          <img className="motivational-athlete-image" src="/assets/studio-athlete-reference.webp" alt="" aria-hidden="true" loading="lazy" decoding="async" />
          <div className="motivational-trophy-badge" aria-hidden="true">
            <Trophy size={28} />
          </div>

          <h3 className="motivational-title">{motivational.quote}</h3>
          <p className="motivational-body">{motivational.sub}</p>

          <button
            type="button"
            className="motivational-btn"
            onClick={onNavigateToTrainer}
          >
            <span>Ver conquistas</span>
            <ChevronRight size={15} />
          </button>
        </aside>
      </div>

      {/* 4. LINHA INFERIOR COM 3 CARDS COMPACTOS */}
      <div className="fitness-lower-grid">
        {/* Card 1: Desempenho dos Alunos */}
        <article className="fitness-card lower-card">
          <div className="lower-card-header">
            <div className="lower-card-title">
              <Activity size={18} className="icon-blue" />
              <h4>Desempenho dos Alunos</h4>
            </div>
            <span className="lower-card-period">Últimos 30 dias</span>
          </div>

          <div className="lower-card-stat">
            <strong>{past30DaysAttendanceRate !== null ? `${past30DaysAttendanceRate}%` : "0%"}</strong>
            <small>{past30DaysAttendanceRate !== null ? "de frequência média" : "sem registros no período"}</small>
            {past30DaysAttendanceRate !== null && <span className="trend-green">Real</span>}
          </div>

          <div className="lower-card-histogram" aria-hidden="true">
            <span style={{ height: `${past30DaysAttendanceRate ?? 10}%` }} />
            <span style={{ height: `${Math.min(100, (past30DaysAttendanceRate ?? 10) * 0.9)}%` }} />
            <span style={{ height: `${Math.min(100, (past30DaysAttendanceRate ?? 10) * 1.1)}%` }} />
          </div>
        </article>

        {/* Card 2: Financeiro */}
        <article className="fitness-card lower-card">
          <div className="lower-card-header">
            <div className="lower-card-title">
              <Wallet size={18} className="icon-green" />
              <h4>Financeiro</h4>
            </div>
            <span className="lower-card-period">Últimos 30 dias</span>
          </div>

          <div className="lower-card-stat">
            <strong>{formattedPast30DaysRevenue}</strong>
            <small>faturamento consolidado</small>
            <span className="trend-green">Real</span>
          </div>

          <div className="lower-card-area-chart" aria-hidden="true">
            <svg viewBox="0 0 120 32" className="sparkline-svg green-line">
              <path d="M 0 28 Q 30 18, 60 22 T 95 10 T 120 4" fill="none" strokeWidth="2.5" />
            </svg>
          </div>
        </article>

        {/* Card 3: Próximas Ações */}
        <article className="fitness-card lower-card">
          <div className="lower-card-header">
            <div className="lower-card-title">
              <CheckCircle2 size={18} className="icon-cyan" />
              <h4>Próximas Ações</h4>
            </div>
            {onNavigateToMessages && (
              <button
                type="button"
                className="fitness-text-link"
                onClick={onNavigateToMessages}
              >
                <span>Ver todas</span>
                <ChevronRight size={14} />
              </button>
            )}
          </div>

          <ul className="fitness-action-list">
            {dynamicActions.length === 0 ? (
              <li className="fitness-action-item">
                <span className="action-num green-num">✓</span>
                <span>Nenhuma pendência no momento. Tudo em dia no Studio RK!</span>
              </li>
            ) : (
              dynamicActions.map((action) => (
                <li key={action.id} className="fitness-action-item">
                  <span className={`action-num ${action.num === 1 ? "red-num" : action.num === 2 ? "purple-num" : "blue-num"}`}>
                    {action.num}
                  </span>
                  <span>{action.text}</span>
                </li>
              ))
            )}
          </ul>
        </article>
      </div>

      {/* 5. BANNER TREINADOR RUAN IA (ROXO) */}
      <section className="fitness-assistant-banner" aria-label="Assistente Treinador Ruan IA">
        <div className="assistant-banner-left">
          <div className="assistant-rocket-box" aria-hidden="true">
            <Rocket size={24} />
          </div>
          <div className="assistant-banner-text">
            <h3>Treinador Ruan IA</h3>
            <p>Tire dúvidas, crie rotinas e motive seus alunos com inteligência!</p>
          </div>
        </div>

        <button
          type="button"
          className="assistant-banner-cta"
          onClick={() => setShowAiModal(true)}
        >
          <span>Conversar agora</span>
          <Bot size={18} />
        </button>
      </section>

      {/* MODAL / CONFIGURAR META MENSAL */}
      {isEditingGoal && (
        <div className="live-modal-backdrop">
          <section className="live-modal" role="dialog" aria-modal="true" aria-labelledby="goal-modal-title">
            <div className="live-panel-title">
              <h2 id="goal-modal-title">Configurar Meta Mensal de Faturamento</h2>
              <button type="button" className="secondary-button" onClick={() => setIsEditingGoal(false)}>
                Fechar
              </button>
            </div>
            <p className="live-help-note">
              Defina a meta de faturamento do mês para o Studio RK. O progresso será calculado automaticamente em relação aos recebimentos consolidados.
            </p>
            <div style={{ marginTop: "1rem" }}>
              <label htmlFor="monthly-goal-input" style={{ display: "block", marginBottom: "0.5rem", fontWeight: 600 }}>
                Meta Mensal (R$)
              </label>
              <input
                id="monthly-goal-input"
                type="number"
                step="100"
                min="0"
                value={goalInputValue}
                onChange={(e) => setGoalInputValue(e.target.value)}
                placeholder="Ex.: 30000"
                style={{
                  width: "100%",
                  padding: "0.5rem 0.75rem",
                  borderRadius: "6px",
                  border: "1px solid var(--border, #333)",
                  background: "var(--input-bg, #1a1a24)",
                  color: "inherit",
                }}
              />
            </div>
            <div style={{ display: "flex", gap: "0.75rem", justifyContent: "flex-end", marginTop: "1.25rem" }}>
              <button
                type="button"
                className="secondary-button"
                onClick={() => handleSaveGoal("")}
              >
                Limpar Meta
              </button>
              <button
                type="button"
                className="primary-button"
                onClick={() => handleSaveGoal(goalInputValue)}
              >
                Salvar Meta
              </button>
            </div>
          </section>
        </div>
      )}

      {/* MODAL / DRAWER INTERATIVO DO TREINADOR RUAN IA */}
      {showAiModal && (
        <div className="live-modal-backdrop">
          <section className="live-modal studio-ai-modal" role="dialog" aria-modal="true" aria-labelledby="ai-chat-title">
            <div className="live-panel-title">
              <div style={{ display: "flex", alignItems: "center", gap: "10px" }}>
                <Rocket size={20} className="icon-purple" />
                <h2 id="ai-chat-title">Treinador Ruan IA · Copiloto Studio RK</h2>
              </div>
              <button
                type="button"
                className="secondary-button"
                onClick={() => setShowAiModal(false)}
              >
                Fechar
              </button>
            </div>

            <p className="live-help-note">
              Conectado às 10 ferramentas operacionais do Studio RK: agenda, treinos, alunos, nutrição e financeiro.
            </p>

            <div className="studio-ai-suggestions">
              {[
                "Resumir agenda de hoje",
                "Quais alunos faltaram esta semana?",
                "Como está o faturamento deste mês?",
                "Mensagem motivacional para turma kids",
              ].map((chip) => (
                <button
                  key={chip}
                  type="button"
                  className="studio-chip-btn"
                  onClick={() => void handleAskAi(chip)}
                >
                  {chip}
                </button>
              ))}
            </div>

            <div className="studio-ai-response-area">
              {aiBusy ? (
                <p className="loading-note" role="status">Consultando dados reais com o Treinador Ruan IA…</p>
              ) : aiResponse ? (
                <div className="studio-ai-bubble">
                  {aiResponse.toolUsed && (
                    <small className="tool-tag">Ferramenta executada: {aiResponse.toolUsed}</small>
                  )}
                  <p>{aiResponse.reply}</p>
                </div>
              ) : (
                <p className="empty-chat-note">Faça uma pergunta ou clique em uma das sugestões acima.</p>
              )}
            </div>

            <div className="studio-ai-input-row">
              <input
                type="text"
                placeholder="Ex.: Quantas vagas temos hoje às 18h no Funcional Adulto?"
                value={aiPrompt}
                onChange={(e) => setAiPrompt(e.target.value)}
                onKeyDown={(e) => e.key === "Enter" && void handleAskAi(aiPrompt)}
              />
              <button
                type="button"
                className="primary-button"
                disabled={aiBusy || !aiPrompt.trim()}
                onClick={() => void handleAskAi(aiPrompt)}
              >
                <Send size={15} />
                <span>Enviar</span>
              </button>
            </div>
          </section>
        </div>
      )}
    </div>
  );
};
