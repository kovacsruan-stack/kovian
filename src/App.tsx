import { useEffect, useMemo, useState, type FormEvent } from "react";
import {
  Activity, Archive, ArrowDownLeft, ArrowUpRight, CalendarDays, Check, CheckCircle2,
  ChevronLeft, ChevronRight, ChevronDown, Clock3, Command, CreditCard, Download, Edit3, Eye, FileSpreadsheet, Filter,
  LayoutDashboard, Menu, Phone, Plus, RotateCcw, Search, Settings2, Sparkles,
  Users, Wallet, X
} from "lucide-react";
import { hasBookingConflict, isCsvFormulaLike, isValidEmailAddress, isValidFutureBookingTime, normalizePhoneDigits, parseCalendarDate } from "./lib/demo-domain";
import { useKovianLanguage, type KovianLocale } from "./lib/i18n";
import { CompactLanguageSwitch } from "./components/CompactLanguageSwitch";
import { CsvImportModal } from "./components/CsvImportModal";
import { downloadCsvFile, generateSampleCsv } from "./lib/csvImport";

type Customer = { id: number; name: string; email: string; phone: string; countryCode: string; notes?: string; status: "Ativo" | "Lead" | "Arquivado" };
type Booking = { id: number; customer: string; service: string; date: string; time: string; status: "Confirmado" | "Aguardando" | "Concluído" | "Cancelado" | "Ausente" };
type Entry = { id: number; description: string; type: "Receita" | "Despesa"; amount: number; date: string; status: "Recebido" | "Pendente"; category?: string };
type Service = { id: number; name: string; duration: number; price: number; category: string; active?: boolean };
type Membership = { id: number; customer: string; plan: string; interval: "Semanal" | "Mensal" | "Trimestral" | "Anual"; price: number; startDate: string; endDate: string; status: "Ativo" | "Congelado" | "Cancelado" };
type GroupSession = { id: number; title: string; date: string; time: string; capacity: number; enrolledCustomers: string[]; waitlistCustomers: string[]; attendedCustomers: string[]; status: "Agendada" | "Cancelada" | "Concluída" };
type TenantBranding = { businessName: string; shortName: string; accentColor: string };

function relativeLuminance(hexColor: string): number {
  const channels = hexColor.slice(1).match(/[0-9a-f]{2}/gi);
  if (!channels || channels.length !== 3) return 0.16;
  const linear = channels.map(channel => {
    const value = parseInt(channel, 16) / 255;
    return value <= 0.04045 ? value / 12.92 : ((value + 0.055) / 1.055) ** 2.4;
  });
  return 0.2126 * linear[0] + 0.7152 * linear[1] + 0.0722 * linear[2];
}

function getBrandContrastColor(hexColor: string): "#000000" | "#ffffff" {
  return relativeLuminance(hexColor) > 0.179 ? "#000000" : "#ffffff";
}

function getReadableBrandForeground(hexColor: string): string {
  const luminance = relativeLuminance(hexColor);
  return 1.05 / (luminance + 0.05) >= 4.5 ? hexColor : "#4338a8";
}

const localDate = () => {
  const d = new Date();
  return `${d.getFullYear()}-${String(d.getMonth() + 1).padStart(2, "0")}-${String(d.getDate()).padStart(2, "0")}`;
};

const seedCustomers: Customer[] = [];

const seedBookings: Booking[] = [];

const seedEntries: Entry[] = [];

const seedServices: Service[] = [
  { id: 1, name: "Funcional", duration: 50, price: 0, category: "Aula em grupo", active: true },
  { id: 2, name: "Funcional Kids", duration: 50, price: 0, category: "Aula em grupo", active: true },
  { id: 3, name: "Personal Trainer", duration: 60, price: 0, category: "Treinamento individual", active: true },
];

const seedGroupSessions: GroupSession[] = [];

const seedMemberships: Membership[] = [];

const money = (value: number) => value.toLocaleString("pt-BR", { style: "currency", currency: "BRL" });
const today = localDate;

const readDemo = <T,>(key: string, fallback: T): T => {
  try {
    const raw = localStorage.getItem(key);
    return raw ? JSON.parse(raw) as T : fallback;
  } catch {
    return fallback;
  }
};

const writeDemo = (key: string, value: unknown) => {
  try {
    localStorage.setItem(key, JSON.stringify(value));
    return true;
  } catch {
    // Surface persistence failures so the operator does not mistake unsaved data for a successful save.
    window.dispatchEvent(new CustomEvent("kovian-demo-storage-error", { detail: { key } }));
    return false;
  }
};


const demoMessageTranslations: Record<string, string> = {
  "Informe o nome do cliente.": "Enter the customer name.",
  "Já existe um cliente ativo com esse e-mail.": "An active customer already uses this email.",
  "Já existe um cliente ativo com esse telefone.": "An active customer already uses this phone number.",
  "Cliente adicionado aos dados demonstrativos.": "Customer added to demo data.",
  "Selecione um cliente ativo antes de criar um agendamento.": "Select an active customer before creating an appointment.",
  "Selecione um serviço ativo antes de criar um agendamento.": "Select an active service before creating an appointment.",
  "Informe uma data futura ou de hoje e um horário válido que ainda não passou.": "Choose today or a future date and a valid time that has not passed.",
  "Esse horário se sobrepõe a outro compromisso considerando a duração dos serviços. Escolha outro horário.": "This time overlaps another appointment based on service duration. Choose another time.",
  "Agendamento demonstrativo criado sem sobreposição de horário.": "Demo appointment created without a scheduling conflict.",
  "Informe um valor maior que zero.": "Enter an amount greater than zero.",
  "Lançamento salvo apenas na demonstração local; não houve movimentação bancária.": "Entry saved only in the local demo; no bank transaction occurred.",
  "Informe nome, duração entre 5 e 1440 minutos e preço válido.": "Enter a name, a duration between 5 and 1,440 minutes, and a valid price.",
  "Já existe um serviço com esse nome. Use um nome diferente.": "A service with this name already exists. Choose a different name.",
  "Serviço adicionado aos dados demonstrativos. Nenhuma alteração foi enviada ao servidor.": "Service added to demo data. No changes were sent to the server.",
  "Selecione um cliente válido para o contrato.": "Select a valid customer for the contract.",
  "Informe o nome do plano e um valor válido.": "Enter the plan name and a valid amount.",
  "A data final não pode ser anterior ao início do contrato.": "The end date cannot be earlier than the contract start date.",
  "Contrato demonstrativo criado. Nenhuma cobrança foi lançada no Financeiro.": "Demo contract created. No charge was added to Finance.",
  "Informe título da turma e capacidade entre 1 e 500 vagas.": "Enter a session title and a capacity between 1 and 500.",
  "Turma / sessão em grupo criada com sucesso.": "Group session created successfully.",
  "Cliente arquivado. O histórico de agendamentos e contratos foi preservado.": "Customer archived. Appointment and contract history was preserved.",
  "O nome do cliente não pode ficar em branco.": "The customer name cannot be blank.",
  "Dados do cliente atualizados com sucesso.": "Customer details updated successfully.",
  "Informe nome, duração válida (mín. 5 min) e preço válido.": "Enter a name, a valid duration (at least 5 minutes), and a valid price.",
  "Serviço atualizado com sucesso no catálogo local.": "Service updated successfully in the local catalog.",
  "Esse horário se sobrepõe a outro compromisso existente. Escolha outro horário.": "This time overlaps an existing appointment. Choose another time.",
  "Agendamento atualizado com sucesso.": "Appointment updated successfully.",
  "Agendamentos concluídos ou cancelados são estados finais nesta demonstração.": "Completed or cancelled appointments are final states in this demo.",
  "Contrato cancelado é um estado final nesta demonstração; crie um novo contrato para reativar o cliente.": "A cancelled contract is final in this demo; create a new contract to reactivate the customer.",
  "Backup JSON exportado. Guarde o arquivo em local seguro; ele contém dados deste workspace de demonstração.": "JSON backup exported. Store it securely; it contains data from this demo workspace.",
  "Backup importado com sucesso para este navegador. Os dados não foram enviados ao servidor.": "Backup imported into this browser. No data was sent to the server.",
  "Todos os clientes demonstrativos já estão inscritos ou na lista de espera.": "All demo customers are already enrolled or on the waitlist.",
  "Não há inscrições pendentes de presença nesta sessão.": "There are no pending check-ins for this session.",
};

const navigation = [
  { label: "Visão geral", displayLabel: "Início", icon: LayoutDashboard },
  { label: "Clientes", displayLabel: "Alunos", icon: Users },
  { label: "Agenda", displayLabel: "Agenda", icon: CalendarDays },
  { label: "Financeiro", displayLabel: "Dinheiro", icon: Wallet },
];

const secondaryNavigation = [
  { label: "Serviços", icon: Activity },
  { label: "Planos e contratos", icon: CreditCard },
  { label: "Pagamentos", icon: Wallet },
];

export function DemoDashboard() {
  const { language, locale, changeLocale, t, formatMoney } = useKovianLanguage();
  const money = (value: number) => formatMoney(value, "BRL");
  const [userProfile, setUserProfile] = useState<{
    name: string;
    email: string;
    role: "OWNER" | "ADMIN" | "STAFF";
    workspace: string;
    businessName?: string;
    planCode?: string;
  } | null>(() => {
    try {
      const raw = sessionStorage.getItem("kovian_user_profile");
      if (raw) return JSON.parse(raw);
    } catch {}
    return null;
  });

  const handleSwitchRole = (newRole: "OWNER" | "ADMIN" | "STAFF") => {
    const updated = {
      name: userProfile?.name || (newRole === "OWNER" ? "Proprietário" : newRole === "ADMIN" ? "Administrador" : "Colaborador"),
      email: userProfile?.email || "admin@empresa.com.br",
      role: newRole,
      workspace: userProfile?.workspace || "minha-empresa",
      businessName: userProfile?.businessName || branding.businessName,
      planCode: "BUSINESS",
      authenticatedAt: new Date().toISOString(),
    };
    try {
      sessionStorage.setItem("kovian_active_role", newRole);
      sessionStorage.setItem("kovian_user_profile", JSON.stringify(updated));
    } catch {}
    setUserProfile(updated);
    setNotice(`Papel alterado para: ${newRole}. Permissões operacionais atualizadas.`);
  };

  const handleSignOut = () => {
    try {
      sessionStorage.removeItem("kovian_user_profile");
      sessionStorage.removeItem("kovian_active_role");
    } catch {}
    window.history.pushState({}, "", "/login");
    window.dispatchEvent(new Event("popstate"));
  };

  const [active, setActive] = useState("Visão geral");
  const [menuOpen, setMenuOpen] = useState(false);\n  const [showMoreModules, setShowMoreModules] = useState(false);
  const [csvImportOpen, setCsvImportOpen] = useState(false);
  const [query, setQuery] = useState("");
  const [notice, setNotice] = useState("Studio RK: cadastros e alterações deste ambiente ficam salvos somente neste navegador.");
  const [branding, setBranding] = useState<TenantBranding>(() => readDemo("kovian-demo-branding", { businessName: "Studio RK", shortName: "RK", accentColor: "#16845B" }));
  const [customers, setCustomers] = useState<Customer[]>(() => readDemo<Customer[]>("kovian-demo-customers", seedCustomers).map(c => ({ ...c, countryCode: c.countryCode || "BR" })));
  const [bookings, setBookings] = useState<Booking[]>(() => readDemo("kovian-demo-bookings", seedBookings));
  const [entries, setEntries] = useState<Entry[]>(() => readDemo("kovian-demo-entries", seedEntries));
  const [services, setServices] = useState<Service[]>(() => readDemo("kovian-demo-services", seedServices));
  const [memberships, setMemberships] = useState<Membership[]>(() => readDemo("kovian-demo-memberships", seedMemberships));
  const [groupSessions, setGroupSessions] = useState<GroupSession[]>(() => readDemo("kovian-demo-group-sessions", seedGroupSessions));
  const [demoPaymentProvider, setDemoPaymentProvider] = useState<"NONE" | "STRIPE_CONNECT" | "MERCADO_PAGO" | "ASAAS" | "PAGARME">(() => readDemo("kovian-demo-payment-provider", "NONE"));

  // Modal and drawer states
  const [modal, setModal] = useState<"customer" | "booking" | "entry" | "membership" | "service" | "groupSession" | null>(null);
  const [editingCustomer, setEditingCustomer] = useState<Customer | null>(null);
  const [editingService, setEditingService] = useState<Service | null>(null);
  const [editingBooking, setEditingBooking] = useState<Booking | null>(null);
  const [customerDetail, setCustomerDetail] = useState<Customer | null>(null);

  // Agenda view state
  const [agendaDate, setAgendaDate] = useState(today());
  const [agendaView, setAgendaView] = useState<"list" | "day" | "week" | "month">("list");
  const [agendaStatusFilter, setAgendaStatusFilter] = useState("Todos");
  const [agendaServiceFilter, setAgendaServiceFilter] = useState("Todos");

  // Filters for other modules
  const [customerStatusFilter, setCustomerStatusFilter] = useState<"Todos" | "Ativo" | "Lead" | "Arquivado">("Todos");
  const [financePeriodFilter, setFinancePeriodFilter] = useState<"Todos" | "Hoje" | "Semana" | "Mês">("Todos");
  const [financeTypeFilter, setFinanceTypeFilter] = useState<"Todos" | "Receita" | "Despesa">("Todos");
  const [serviceCategoryFilter, setServiceCategoryFilter] = useState("Todas");
  const [membershipStatusFilter, setMembershipStatusFilter] = useState("Todos");

  const [form, setForm] = useState({
    name: "", email: "", phone: "", notes: "", countryCode: "BR",
    customer: "", service: "", date: today(), time: "15:00",
    description: "", type: "Receita", amount: "", status: "Recebido",
    planName: "", billingInterval: "Mensal", endsOn: "",
    serviceName: "", serviceDuration: "30", servicePrice: "", serviceCategory: "Atendimento",
    groupTitle: "", groupCapacity: "10", groupDate: today(), groupTime: "18:00"
  });

  useEffect(() => {
    const onStorageError = (event: Event) => {
      const key = (event as CustomEvent<{ key?: string }>).detail?.key;
      setNotice(key
        ? `Não foi possível salvar "${key}" neste navegador. Exporte um backup e libere espaço antes de continuar.`
        : "Não foi possível salvar os dados neste navegador. Exporte um backup e libere espaço antes de continuar.");
    };
    window.addEventListener("kovian-demo-storage-error", onStorageError);
    return () => window.removeEventListener("kovian-demo-storage-error", onStorageError);
  }, []);

  useEffect(() => { writeDemo("kovian-demo-customers", customers); }, [customers]);
  useEffect(() => {
    const onKeyDown = (event: KeyboardEvent) => {
      if (event.key === "Escape") {
        setCsvImportOpen(false);
        setModal(null);
        setCustomerDetail(null);
        setEditingCustomer(null);
        setEditingService(null);
        setEditingBooking(null);
      }
    };
    window.addEventListener("keydown", onKeyDown);
    return () => window.removeEventListener("keydown", onKeyDown);
  }, []);

  useEffect(() => { writeDemo("kovian-demo-bookings", bookings); }, [bookings]);
  useEffect(() => { writeDemo("kovian-demo-entries", entries); }, [entries]);
  useEffect(() => { writeDemo("kovian-demo-services", services); }, [services]);
  useEffect(() => { writeDemo("kovian-demo-memberships", memberships); }, [memberships]);
  useEffect(() => { writeDemo("kovian-demo-group-sessions", groupSessions); }, [groupSessions]);
  useEffect(() => { writeDemo("kovian-demo-payment-provider", demoPaymentProvider); }, [demoPaymentProvider]);
  useEffect(() => { writeDemo("kovian-demo-branding", branding); }, [branding]);

  // Filtered queries
  const filteredCustomers = useMemo(() => {
    return customers.filter((c) => {
      const matchSearch = `${c.name} ${c.email} ${c.phone} ${c.notes ?? ""}`.toLowerCase().includes(query.toLowerCase());
      const matchStatus = customerStatusFilter === "Todos" ? true : c.status === customerStatusFilter;
      return matchSearch && matchStatus;
    });
  }, [customers, query, customerStatusFilter]);

  const filteredBookings = useMemo(() => {
    return bookings.filter((b) => {
      const matchSearch = `${b.customer} ${b.service} ${b.date} ${b.status}`.toLowerCase().includes(query.toLowerCase());
      const matchStatus = agendaStatusFilter === "Todos" ? true : b.status === agendaStatusFilter;
      const matchService = agendaServiceFilter === "Todos" ? true : b.service === agendaServiceFilter;
      return matchSearch && matchStatus && matchService;
    });
  }, [bookings, query, agendaStatusFilter, agendaServiceFilter]);

  const filteredEntries = useMemo(() => {
    return entries.filter((e) => {
      const matchSearch = `${e.description} ${e.type} ${e.date} ${e.status} ${e.category || ""}`.toLowerCase().includes(query.toLowerCase());
      const matchType = financeTypeFilter === "Todos" ? true : e.type === financeTypeFilter;
      let matchPeriod = true;
      if (financePeriodFilter === "Hoje") matchPeriod = e.date === today();
      else if (financePeriodFilter === "Semana") {
        const d = new Date(e.date + "T00:00:00");
        const diff = (Date.now() - d.getTime()) / (1000 * 60 * 60 * 24);
        matchPeriod = diff >= 0 && diff <= 7;
      } else if (financePeriodFilter === "Mês") {
        matchPeriod = e.date.slice(0, 7) === today().slice(0, 7);
      }
      return matchSearch && matchType && matchPeriod;
    });
  }, [entries, query, financeTypeFilter, financePeriodFilter]);

  const filteredServices = useMemo(() => {
    return services.filter((s) => {
      const matchSearch = `${s.name} ${s.category} ${s.duration} ${s.price} ${s.active === false ? "inativo" : "ativo"}`.toLowerCase().includes(query.toLowerCase());
      const matchCat = serviceCategoryFilter === "Todas" ? true : s.category === serviceCategoryFilter;
      return matchSearch && matchCat;
    });
  }, [services, query, serviceCategoryFilter]);

  const filteredMemberships = useMemo(() => {
    return memberships.filter((m) => {
      const matchSearch = `${m.customer} ${m.plan} ${m.interval} ${m.status}`.toLowerCase().includes(query.toLowerCase());
      const matchStatus = membershipStatusFilter === "Todos" ? true : m.status === membershipStatusFilter;
      return matchSearch && matchStatus;
    });
  }, [memberships, query, membershipStatusFilter]);

  const revenue = entries.filter((e) => e.type === "Receita" && e.status === "Recebido").reduce((sum, e) => sum + e.amount, 0);
  const expenses = entries.filter((e) => e.type === "Despesa" && e.status === "Recebido").reduce((sum, e) => sum + e.amount, 0);
  const receivable = entries.filter((e) => e.type === "Receita" && e.status === "Pendente").reduce((sum, e) => sum + e.amount, 0);
  const todayBookings = bookings.filter((b) => b.date === today() && b.status !== "Cancelado").sort((a, b) => a.time.localeCompare(b.time));

  // Service categories
  const serviceCategories = useMemo(() => {
    const set = new Set(services.map(s => s.category));
    return ["Todas", ...Array.from(set)];
  }, [services]);

  const openModal = (kind: "customer" | "booking" | "entry" | "membership" | "service" | "groupSession") => {
    setForm({
      name: "", email: "", phone: "", notes: "", countryCode: "BR",
      customer: customers.find(c => c.status !== "Arquivado")?.name ?? "",
      service: services.find(s => s.active !== false)?.name ?? "",
      date: today(), time: "15:00",
      description: "", type: "Receita", amount: "", status: "Recebido",
      planName: "", billingInterval: "Mensal", endsOn: "",
      serviceName: "", serviceDuration: "30", servicePrice: "", serviceCategory: "Atendimento",
      groupTitle: "", groupCapacity: "10", groupDate: today(), groupTime: "18:00"
    });
    setModal(kind);
  };

  const saveForm = (event: FormEvent<HTMLFormElement>) => {
    event.preventDefault();
    if (modal === "customer") {
      const name = form.name.trim();
      const email = form.email.trim().toLocaleLowerCase();
      const phoneDigits = normalizePhoneDigits(form.phone);
      if (name.length < 2 || name.length > 120) { setNotice("Informe um nome com pelo menos 2 e no máximo 120 caracteres."); return; }
      if (customers.some(customer => customer.status !== "Arquivado" && customer.name.trim().toLocaleLowerCase("pt-BR") === name.toLocaleLowerCase("pt-BR"))) {
        setNotice("Já existe outro cliente ativo com esse nome. Utilize um nome diferente.");
        return;
      }
      if (!isValidEmailAddress(email)) { setNotice("Informe um e-mail válido ou deixe o campo vazio."); return; }
      if (form.phone.trim() && phoneDigits.length < 8) { setNotice("Informe um telefone válido com pelo menos 8 dígitos ou deixe o campo vazio."); return; }
      if (email && customers.some(customer => customer.email.trim().toLowerCase() === email && customer.status !== "Arquivado")) {
        setNotice("Já existe um cliente ativo com esse e-mail."); return;
      }
      if (phoneDigits && customers.some(customer => customer.countryCode === form.countryCode && normalizePhoneDigits(customer.phone) === phoneDigits && customer.status !== "Arquivado")) {
        setNotice("Já existe um cliente ativo com esse telefone."); return;
      }
      setCustomers(old => {
        const id = old.reduce((maxId, customer) => Math.max(maxId, customer.id), 0) + 1;
        return [...old, { id, name, email, phone: form.phone.trim(), countryCode: form.countryCode, notes: form.notes.trim(), status: "Lead" }];
      });
      setActive("Clientes"); setNotice("Cliente adicionado aos dados demonstrativos.");
    } else if (modal === "booking") {
      if (!customers.some(customer => customer.name === form.customer && customer.status !== "Arquivado")) {
        setNotice("Selecione um cliente ativo antes de criar um agendamento."); return;
      }
      if (!services.some(service => service.name === form.service && service.active !== false)) {
        setNotice("Selecione um serviço ativo antes de criar um agendamento."); return;
      }
      if (!isValidFutureBookingTime(form.date, form.time, today())) {
        setNotice("Informe uma data futura ou de hoje e um horário válido que ainda não passou."); return;
      }
      const durationFor = (serviceName: string) => services.find((service) => service.name === serviceName)?.duration ?? 30;
      const conflict = hasBookingConflict(form.date, form.time, durationFor(form.service), bookings, durationFor);
      if (conflict) {
        setNotice("Esse horário se sobrepõe a outro compromisso considerando a duração dos serviços. Escolha outro horário."); return;
      }
      setBookings((old) => {
        const id = old.reduce((maxId, booking) => Math.max(maxId, booking.id), 0) + 1;
        return [...old, { id, customer: form.customer, service: form.service, date: form.date, time: form.time, status: "Confirmado" as Booking["status"] }]
          .sort((a, b) => a.date.localeCompare(b.date) || a.time.localeCompare(b.time));
      });
      setActive("Agenda"); setNotice("Agendamento demonstrativo criado sem sobreposição de horário.");
    } else if (modal === "entry") {
      const amount = Number(form.amount);
      const description = form.description.trim();
      if (!description || description.length > 140 || !Number.isFinite(amount) || amount <= 0 || parseCalendarDate(form.date) === null) {
        setNotice("Informe uma descrição (até 140 caracteres), valor maior que zero e uma data válida.");
        return;
      }
      setEntries((old) => {
        const id = old.reduce((maxId, entry) => Math.max(maxId, entry.id), 0) + 1;
        return [{ id, description, type: form.type as Entry["type"], amount, date: form.date, status: form.status as Entry["status"], category: form.type === "Receita" ? "Serviços" : "Geral" }, ...old];
      });
      setActive("Financeiro"); setNotice("Lançamento salvo apenas na demonstração local; não houve movimentação bancária.");
    } else if (modal === "service") {
      const duration = Number(form.serviceDuration);
      const price = Number(form.servicePrice);
      const name = form.serviceName.trim();
      if (!name || name.length > 180 || form.serviceCategory.trim().length > 80 || !Number.isInteger(duration) || duration < 5 || duration > 1440 || !Number.isFinite(price) || price < 0) {
        setNotice("Informe nome, duração entre 5 e 1440 minutos e preço válido."); return;
      }
      if (services.some(service => service.name.toLocaleLowerCase() === name.toLocaleLowerCase())) {
        setNotice("Já existe um serviço com esse nome. Use um nome diferente."); return;
      }
      setServices(old => {
        const id = old.reduce((maxId, service) => Math.max(maxId, service.id), 0) + 1;
        return [...old, { id, name, duration, price, category: form.serviceCategory.trim() || "Geral", active: true }];
      });
      setActive("Serviços"); setNotice("Serviço adicionado aos dados demonstrativos. Nenhuma alteração foi enviada ao servidor.");
    } else if (modal === "membership") {
      if (!customers.some((customer) => customer.name === form.customer && customer.status !== "Arquivado")) {
        setNotice("Selecione um cliente válido para o contrato."); return;
      }
      const price = Number(form.amount);
      if (!form.planName.trim() || form.planName.trim().length > 120 || !Number.isFinite(price) || price < 0 ||
          !["Semanal", "Mensal", "Trimestral", "Anual"].includes(form.billingInterval) ||
          parseCalendarDate(form.date) === null || (form.endsOn && parseCalendarDate(form.endsOn) === null)) {
        setNotice("Informe um plano (até 120 caracteres), periodicidade, valor e datas válidas."); return;
      }
      if (form.endsOn && form.endsOn < form.date) {
        setNotice("A data final não pode ser anterior ao início do contrato."); return;
      }
      setMemberships((old) => {
        const id = old.reduce((maxId, membership) => Math.max(maxId, membership.id), 0) + 1;
        return [{ id, customer: form.customer, plan: form.planName.trim(), interval: form.billingInterval as Membership["interval"], price, startDate: form.date, endDate: form.endsOn, status: "Ativo" }, ...old];
      });
      setActive("Planos e contratos"); setNotice("Contrato demonstrativo criado. Nenhuma cobrança foi lançada no Financeiro.");
    } else if (modal === "groupSession") {
      const title = form.groupTitle.trim();
      const capacity = Number(form.groupCapacity);
      if (!title || title.length > 120 || !Number.isInteger(capacity) || capacity < 1 || capacity > 500) {
        setNotice("Informe título da turma (até 120 caracteres) e capacidade entre 1 e 500 vagas."); return;
      }
      if (!isValidFutureBookingTime(form.groupDate, form.groupTime, today())) {
        setNotice("Informe uma data futura ou de hoje e um horário válido que ainda não passou para a turma."); return;
      }
      setGroupSessions(old => {
        const id = old.reduce((maxId, session) => Math.max(maxId, session.id), 0) + 1;
        return [{ id, title, date: form.groupDate, time: form.groupTime, capacity, enrolledCustomers: [], waitlistCustomers: [], attendedCustomers: [], status: "Agendada" }, ...old];
      });
      setActive("Agenda"); setNotice("Turma / sessão em grupo criada com sucesso.");
    }
    setModal(null);
  };

  const removeCustomer = (id: number) => {
    const customer = customers.find((item) => item.id === id);
    if (!customer || customer.status === "Arquivado") return;
    setCustomers((old) => old.map((item) => item.id === id ? { ...item, status: "Arquivado" } : item));
    setNotice("Cliente arquivado. O histórico de agendamentos e contratos foi preservado.");
  };

  const restoreCustomer = (id: number) => {
    const customer = customers.find((item) => item.id === id);
    if (!customer || customer.status !== "Arquivado") return;
    const email = customer.email.trim().toLowerCase();
    const phoneDigits = normalizePhoneDigits(customer.phone);
    const duplicate = customers.some(item =>
      item.id !== id && item.status !== "Arquivado" &&
      ((email && item.email.trim().toLowerCase() === email) ||
        (phoneDigits && item.countryCode === customer.countryCode && normalizePhoneDigits(item.phone) === phoneDigits) ||
        item.name.trim().toLocaleLowerCase("pt-BR") === customer.name.trim().toLocaleLowerCase("pt-BR"))
    );
    if (duplicate) {
      setNotice("Não foi possível restaurar: outro cliente ativo já utiliza esse nome, e-mail ou telefone. Atualize o cadastro arquivado primeiro.");
      return;
    }
    setCustomers((old) => old.map((item) => item.id === id ? { ...item, status: "Ativo" } : item));
    setNotice(`Cliente ${customer.name} restaurado para o status Ativo.`);
  };

  const saveEditedCustomer = (e: FormEvent) => {
    e.preventDefault();
    if (!editingCustomer) return;
    const name = editingCustomer.name.trim();
    const email = editingCustomer.email.trim().toLowerCase();
    const phone = editingCustomer.phone.trim();
    const phoneDigits = normalizePhoneDigits(phone);
    if (!name || name.length < 2 || name.length > 120) {
      setNotice("Informe um nome com pelo menos 2 e no máximo 120 caracteres.");
      return;
    }
    if (!isValidEmailAddress(email)) {
      setNotice("Informe um e-mail válido ou deixe o campo vazio.");
      return;
    }
    if (phone && phoneDigits.length < 8) {
      setNotice("Informe um telefone válido com pelo menos 8 dígitos ou deixe o campo vazio.");
      return;
    }
    const duplicate = customers.some(customer =>
      customer.id !== editingCustomer.id &&
      customer.status !== "Arquivado" &&
      ((email && customer.email.trim().toLowerCase() === email) ||
        (phoneDigits && customer.countryCode === editingCustomer.countryCode && normalizePhoneDigits(customer.phone) === phoneDigits))
    );
    if (duplicate) {
      setNotice("Já existe outro cliente ativo com esse e-mail ou telefone.");
      return;
    }
    const currentCustomer = customers.find(customer => customer.id === editingCustomer.id);
    if (!currentCustomer) {
      setNotice("Este cliente não está mais disponível. Atualize a lista e tente novamente.");
      setEditingCustomer(null);
      return;
    }
    const previousName = currentCustomer.name;
    const normalizedName = name.toLocaleLowerCase("pt-BR");
    const duplicateName = customers.some(customer =>
      customer.id !== editingCustomer.id && customer.status !== "Arquivado" &&
      customer.name.trim().toLocaleLowerCase("pt-BR") === normalizedName
    );
    if (duplicateName) {
      setNotice("Já existe outro cliente ativo com esse nome. Utilize um nome diferente.");
      return;
    }
    setCustomers(old => old.map(c => c.id === editingCustomer.id
      ? { ...editingCustomer, name, email, phone, notes: editingCustomer.notes?.trim() ?? "" }
      : c));
    if (previousName !== name) {
      // Keep all name-based demo relations consistent when a customer is renamed.
      setBookings(old => old.map(item => item.customer === previousName ? { ...item, customer: name } : item));
      setMemberships(old => old.map(item => item.customer === previousName ? { ...item, customer: name } : item));
      setGroupSessions(old => old.map(item => ({
        ...item,
        enrolledCustomers: item.enrolledCustomers.map(value => value === previousName ? name : value),
        waitlistCustomers: item.waitlistCustomers.map(value => value === previousName ? name : value),
        attendedCustomers: item.attendedCustomers.map(value => value === previousName ? name : value),
      })));
      setCustomerDetail(current => current?.id === editingCustomer.id ? { ...current, name, email, phone, notes: editingCustomer.notes?.trim() ?? "" } : current);
    }
    setEditingCustomer(null);
    setNotice("Dados do cliente atualizados. Agendamentos, contratos e turmas vinculados também foram atualizados.");
  };

  const saveEditedService = (e: FormEvent) => {
    e.preventDefault();
    if (!editingService) return;
    const name = editingService.name.trim();
    if (!name || name.length > 180 || editingService.category.trim().length > 80 ||
        !Number.isInteger(editingService.duration) || editingService.duration < 5 || editingService.duration > 1440 ||
        !Number.isFinite(editingService.price) || editingService.price < 0) {
      setNotice("Informe nome (até 180 caracteres), categoria (até 80), duração entre 5 e 1440 minutos e preço válido."); return;
    }
    if (services.some(service => service.id !== editingService.id && service.name.trim().toLocaleLowerCase() === name.toLocaleLowerCase())) {
      setNotice("Já existe outro serviço com esse nome. Use um nome diferente."); return;
    }
    setServices(old => old.map(s => s.id === editingService.id ? { ...editingService, name, category: editingService.category.trim() } : s));
    setEditingService(null);
    setNotice("Serviço atualizado com sucesso no catálogo local.");
  };

  const saveEditedBooking = (e: FormEvent) => {
    e.preventDefault();
    if (!editingBooking) return;
    if (!customers.some(customer => customer.name === editingBooking.customer && customer.status !== "Arquivado")) {
      setNotice("Selecione um cliente ativo antes de atualizar o agendamento.");
      return;
    }
    if (!services.some(service => service.name === editingBooking.service && service.active !== false)) {
      setNotice("Selecione um serviço ativo antes de atualizar o agendamento.");
      return;
    }
    if (!isValidFutureBookingTime(editingBooking.date, editingBooking.time, today())) {
      setNotice("Informe uma data futura ou de hoje e um horário válido que ainda não passou.");
      return;
    }
    const durationFor = (serviceName: string) => services.find((service) => service.name === serviceName)?.duration ?? 30;
    const otherBookings = bookings.filter(b => b.id !== editingBooking.id);
    const conflict = hasBookingConflict(editingBooking.date, editingBooking.time, durationFor(editingBooking.service), otherBookings, durationFor);
    if (conflict) {
      setNotice("Esse horário se sobrepõe a outro compromisso existente. Escolha outro horário.");
      return;
    }
    setBookings(old => old.map(b => b.id === editingBooking.id ? editingBooking : b));
    setEditingBooking(null);
    setNotice("Agendamento atualizado com sucesso.");
  };

  const updateBookingStatus = (id: number, status: Booking["status"]) => {
    const current = bookings.find(b => b.id === id);
    if (!current) return;
    if ((current.status === "Concluído" || current.status === "Cancelado") && status !== current.status) {
      setNotice("Agendamentos concluídos ou cancelados são estados finais nesta demonstração."); return;
    }
    setBookings((old) => old.map((b) => b.id === id ? { ...b, status } : b));
    setNotice(status === "Cancelado" ? "Agendamento cancelado; o histórico foi preservado e o horário foi liberado." : `Agendamento atualizado para: ${status}.`);
  };

  const updateMembershipStatus = (id: number, status: Membership["status"]) => {
    const current = memberships.find(m => m.id === id);
    if (!current) return;
    if (current.status === "Cancelado" && status !== "Cancelado") {
      setNotice("Contrato cancelado é um estado final nesta demonstração; crie um novo contrato para reativar o cliente."); return;
    }
    setMemberships((old) => old.map((m) => m.id === id ? { ...m, status } : m));
    setNotice(`Contrato demonstrativo atualizado para: ${status}. Nenhuma cobrança foi alterada.`);
  };

  const toggleServiceStatus = (id: number) => {
    const service = services.find(item => item.id === id);
    if (!service) return;
    setServices(old => old.map(item => item.id === id ? { ...item, active: item.active === false } : item));
    setNotice(`Serviço ${service.active === false ? "reativado" : "inativado"} na demonstração. O histórico não foi removido.`);
  };

  const exportCsv = (filename: string, rows: Array<Array<string | number>>) => {
    const csv = rows.map(row => row.map(value => {
      const raw = String(value);
      const safe = isCsvFormulaLike(raw) ? `\u0027${raw}` : raw;
      return `"${safe.replace(/"/g, '""')}"`;
    }).join(";")).join("\r\n");
    const blob = new Blob(["\uFEFF", csv], { type: "text/csv;charset=utf-8;" });
    const url = URL.createObjectURL(blob);
    const anchor = document.createElement("a");
    anchor.href = url;
    anchor.download = filename;
    document.body.appendChild(anchor);
    anchor.click();
    anchor.remove();
    URL.revokeObjectURL(url);
    setNotice(`Arquivo ${filename} exportado com os dados locais de demonstração.`);
  };

  const exportWorkspaceBackup = () => {
    const backup = { format: "kovian-demo-backup", version: 2, exportedAt: new Date().toISOString(), branding, customers, bookings, entries, services, memberships, groupSessions, demoPaymentProvider };
    const blob = new Blob([JSON.stringify(backup, null, 2)], { type: "application/json;charset=utf-8" });
    const url = URL.createObjectURL(blob);
    const anchor = document.createElement("a");
    anchor.href = url;
    anchor.download = `kovian-backup-${today()}.json`;
    document.body.appendChild(anchor);
    anchor.click();
    anchor.remove();
    window.setTimeout(() => URL.revokeObjectURL(url), 1000);
    setNotice("Backup JSON exportado. Guarde o arquivo em local seguro; ele contém dados deste workspace de demonstração.");
  };

  const importWorkspaceBackup = async (file: File) => {
    try {
      if (file.size > 5 * 1024 * 1024) throw new Error("O arquivo ultrapassa o limite de 5 MB.");
      const parsed: unknown = JSON.parse(await file.text());
      if (!parsed || typeof parsed !== "object") throw new Error("O arquivo não contém um backup válido.");
      const data = parsed as Record<string, unknown>;
      const isRecordArray = (value: unknown): value is Array<Record<string, unknown>> => Array.isArray(value) && value.every(item => item !== null && typeof item === "object" && !Array.isArray(item));
      if (data.format !== "kovian-demo-backup" || ![1, 2].includes(Number(data.version)) || !data.branding || typeof data.branding !== "object" || !isRecordArray(data.customers) || !isRecordArray(data.bookings) || !isRecordArray(data.entries) || !isRecordArray(data.services) || !isRecordArray(data.memberships) || !isRecordArray(data.groupSessions)) throw new Error("Estrutura incompatível. Selecione um backup JSON exportado pelo KOVIAN.");
      const validPaymentProvider = (value: unknown): value is "NONE" | "STRIPE_CONNECT" | "MERCADO_PAGO" | "ASAAS" | "PAGARME" =>
        value === undefined || ["NONE", "STRIPE_CONNECT", "MERCADO_PAGO", "ASAAS", "PAGARME"].includes(String(value));
      if (!validPaymentProvider(data.demoPaymentProvider)) throw new Error("O provedor de pagamento informado no backup é inválido.");
      const nextBranding = data.branding as TenantBranding;
      if (typeof nextBranding.businessName !== "string" || typeof nextBranding.shortName !== "string" || typeof nextBranding.accentColor !== "string" || !/^#[0-9a-fA-F]{6}$/.test(nextBranding.accentColor)) throw new Error("A identidade visual do backup é inválida.");
      const validDate = (value: unknown) => typeof value === "string" && (value === "" || /^\d{4}-\d{2}-\d{2}$/.test(value) && !Number.isNaN(Date.parse(`${value}T00:00:00Z`)) && new Date(`${value}T00:00:00Z`).toISOString().slice(0, 10) === value);
      const validTime = (value: unknown) => typeof value === "string" && /^([01]\d|2[0-3]):[0-5]\d$/.test(value);
      const validId = (value: unknown) => typeof value === "number" && Number.isSafeInteger(value) && value > 0;
      const uniqueIds = (rows: Array<Record<string, unknown>>) => rows.every(row => validId(row.id)) && new Set(rows.map(row => row.id)).size === rows.length;
      const isStringArray = (value: unknown): value is string[] => Array.isArray(value) && value.every(item => typeof item === "string");
      const uniqueStrings = (values: string[]) => new Set(values).size === values.length;
      const activeCustomers = data.customers.filter(c => c.status !== "Arquivado");
      const activeNames = activeCustomers.map(c => String(c.name ?? "").trim().toLocaleLowerCase("pt-BR")).filter(Boolean);
      const activeEmails = activeCustomers.map(c => String(c.email ?? "").trim().toLowerCase()).filter(Boolean);
      const activePhones = activeCustomers.map(c => `${String(c.countryCode ?? "").toUpperCase()}:${normalizePhoneDigits(String(c.phone ?? ""))}`).filter(value => !value.endsWith(":"));
      const uniqueActiveContacts = uniqueStrings(activeNames) && uniqueStrings(activeEmails) && uniqueStrings(activePhones);
      const validCustomers = uniqueIds(data.customers) && data.customers.every(c =>
        typeof c.name === "string" && c.name.trim().length >= 2 && c.name.length <= 120 &&
        typeof c.email === "string" && c.email.length <= 180 && isValidEmailAddress(c.email) &&
        typeof c.phone === "string" && c.phone.length <= 40 &&
        (!c.phone.trim() || normalizePhoneDigits(c.phone).length >= 8) &&
        typeof c.countryCode === "string" && c.countryCode.length <= 8 &&
        (c.notes === undefined || typeof c.notes === "string" && c.notes.length <= 1000) &&
        ["Ativo", "Lead", "Arquivado"].includes(String(c.status))
      );
      const validBookings = uniqueIds(data.bookings) && data.bookings.every(b => typeof b.customer === "string" && b.customer.trim().length > 0 && typeof b.service === "string" && b.service.trim().length > 0 && validDate(b.date) && validTime(b.time) && ["Confirmado", "Aguardando", "Concluído", "Cancelado", "Ausente"].includes(String(b.status)));
      const validEntries = uniqueIds(data.entries) && data.entries.every(e => typeof e.description === "string" && e.description.trim().length > 0 && e.description.length <= 140 && ["Receita", "Despesa"].includes(String(e.type)) && typeof e.amount === "number" && Number.isFinite(e.amount) && e.amount >= 0 && validDate(e.date) && ["Recebido", "Pendente"].includes(String(e.status)));
      const validServices = uniqueIds(data.services) && data.services.every(s => typeof s.name === "string" && s.name.trim().length > 0 && s.name.length <= 180 && typeof s.category === "string" && s.category.length <= 80 && typeof s.duration === "number" && Number.isInteger(s.duration) && s.duration >= 5 && s.duration <= 1440 && typeof s.price === "number" && Number.isFinite(s.price) && s.price >= 0 && (s.active === undefined || typeof s.active === "boolean"));
      const validMemberships = uniqueIds(data.memberships) && data.memberships.every(m => typeof m.customer === "string" && m.customer.trim().length > 0 && typeof m.plan === "string" && m.plan.trim().length > 0 && m.plan.length <= 120 && ["Semanal", "Mensal", "Trimestral", "Anual"].includes(String(m.interval)) && typeof m.price === "number" && Number.isFinite(m.price) && m.price >= 0 && validDate(m.startDate) && validDate(m.endDate) && ["Ativo", "Congelado", "Cancelado"].includes(String(m.status)));
      const validGroups = uniqueIds(data.groupSessions) && data.groupSessions.every(g => typeof g.title === "string" && g.title.trim().length > 0 && g.title.length <= 140 && validDate(g.date) && validTime(g.time) && typeof g.capacity === "number" && Number.isInteger(g.capacity) && g.capacity > 0 && isStringArray(g.enrolledCustomers) && uniqueStrings(g.enrolledCustomers) && g.enrolledCustomers.length <= g.capacity && isStringArray(g.waitlistCustomers) && uniqueStrings(g.waitlistCustomers) && isStringArray(g.attendedCustomers) && uniqueStrings(g.attendedCustomers) && g.attendedCustomers.every(name => (g.enrolledCustomers as string[]).includes(name)) && !g.waitlistCustomers.some(name => (g.enrolledCustomers as string[]).includes(name)) && ["Agendada", "Cancelada", "Concluída"].includes(String(g.status)));
      if (!uniqueActiveContacts) throw new Error("Não foi possível restaurar: outro cliente ativo já utiliza esse nome, e-mail ou telefone. Nenhum dado foi alterado.");
      if (!validCustomers || !validBookings || !validEntries || !validServices || !validMemberships || !validGroups) throw new Error("Há registros com campos inválidos, datas incorretas ou IDs duplicados. Nenhum dado foi alterado.");
      const customerNames = new Set(data.customers.map(c => c.name));
      const serviceNames = new Set(data.services.map(s => s.name));
      if (data.bookings.some(b => !customerNames.has(b.customer as string) || !serviceNames.has(b.service as string)) || data.memberships.some(m => !customerNames.has(m.customer as string)) || data.groupSessions.some(g => [...g.enrolledCustomers as string[], ...g.waitlistCustomers as string[], ...g.attendedCustomers as string[]].some(name => !customerNames.has(name)))) throw new Error("O backup contém referências a clientes ou serviços inexistentes. Nenhum dado foi alterado.");
      const proceed = typeof window !== "undefined" && typeof window.confirm === "function" ? window.confirm(`Importar este backup substituirá os dados locais atuais de ${branding.businessName || "Minha empresa"}. Essa ação não pode ser desfeita. Continuar?`) : true;
      if (!proceed) return;
      setBranding(nextBranding); setCustomers(data.customers as Customer[]); setBookings(data.bookings as Booking[]); setEntries(data.entries as Entry[]); setServices(data.services as Service[]); setMemberships(data.memberships as Membership[]); setGroupSessions(data.groupSessions as GroupSession[]); setDemoPaymentProvider((data.demoPaymentProvider as typeof demoPaymentProvider | undefined) ?? "NONE"); setQuery(""); setActive("Visão geral");
      setNotice("Backup importado com sucesso para este navegador. Os dados não foram enviados ao servidor.");
    } catch (error) { setNotice(`Não foi possível importar o backup: ${error instanceof Error ? error.message : "arquivo inválido"}`); }
  };

  const enrollInGroupSession = (id: number) => {
    const session = groupSessions.find((item) => item.id === id);
    if (!session) return;
    if (session.status !== "Agendada") {
      setNotice("Inscrições disponíveis somente para sessões agendadas.");
      return;
    }
    const customer = customers.find((item) => item.status !== "Arquivado" && !session.enrolledCustomers.includes(item.name) && !session.waitlistCustomers.includes(item.name));
    if (!customer) { setNotice("Todos os clientes demonstrativos já estão inscritos ou na lista de espera."); return; }
    setGroupSessions((old) => old.map((item) => item.id !== id ? item : item.enrolledCustomers.length < item.capacity ? { ...item, enrolledCustomers: [...item.enrolledCustomers, customer.name] } : { ...item, waitlistCustomers: [...item.waitlistCustomers, customer.name] }));
    setNotice(session.enrolledCustomers.length < session.capacity ? `${customer.name} inscrito na sessão.` : `${customer.name} adicionado à lista de espera.`);
  };

  const checkInGroupSession = (id: number, customerName: string) => {
    const session = groupSessions.find((item) => item.id === id);
    if (!session || session.status !== "Agendada") return;
    if (!session.enrolledCustomers.includes(customerName)) {
      setNotice("Somente clientes inscritos podem ter presença registrada.");
      return;
    }
    if (session.attendedCustomers.includes(customerName)) {
      setNotice("A presença deste cliente já foi registrada.");
      return;
    }
    setGroupSessions((old) => old.map((item) => item.id === id
      ? { ...item, attendedCustomers: item.attendedCustomers.includes(customerName) ? item.attendedCustomers : [...item.attendedCustomers, customerName] }
      : item));
    setNotice(`Presença registrada para ${customerName}.`);
  };

  const removeGroupEnrollment = (id: number, customerName: string) => {
    const session = groupSessions.find((item) => item.id === id);
    if (!session || session.status !== "Agendada" || !session.enrolledCustomers.includes(customerName)) return;
    if (session.attendedCustomers.includes(customerName)) {
      setNotice("Não é possível remover uma inscrição após a presença ter sido registrada.");
      return;
    }
    setGroupSessions((old) => old.map((item) => item.id === id ? {
      ...item,
      enrolledCustomers: item.enrolledCustomers.filter(name => name !== customerName),
    } : item));
    setNotice(`${customerName} removido(a) da turma. A vaga ficou disponível para a lista de espera.`);
  };

  const promoteWaitlistCustomer = (id: number) => {
    const session = groupSessions.find((item) => item.id === id);
    if (!session || session.status !== "Agendada") return;
    if (session.enrolledCustomers.length >= session.capacity || session.waitlistCustomers.length === 0) {
      setNotice("Não há vaga disponível ou clientes aguardando nesta sessão.");
      return;
    }
    const [nextCustomer, ...remaining] = session.waitlistCustomers;
    setGroupSessions((old) => old.map((item) => item.id === id
      ? { ...item, enrolledCustomers: [...item.enrolledCustomers, nextCustomer], waitlistCustomers: remaining }
      : item));
    setNotice(`${nextCustomer} promovido(a) da lista de espera.`);
  };

  const updateGroupSessionStatus = (id: number, status: GroupSession["status"]) => {
    const session = groupSessions.find((item) => item.id === id);
    if (!session || session.status !== "Agendada" || !["Cancelada", "Concluída"].includes(status)) return;
    setGroupSessions((old) => old.map((item) => item.id === id ? { ...item, status } : item));
    setNotice(status === "Cancelada" ? "Turma cancelada. Inscrições e presenças foram preservadas no histórico." : "Turma concluída. O histórico de presenças foi preservado.");
  };

  const shiftDate = (deltaDays: number) => {
    const current = new Date(agendaDate + "T12:00:00");
    current.setDate(current.getDate() + deltaDays);
    const nextStr = `${current.getFullYear()}-${String(current.getMonth() + 1).padStart(2, "0")}-${String(current.getDate()).padStart(2, "0")}`;
    setAgendaDate(nextStr);
  };

  const pageTitle = language === "en" ? (({ "Visão geral": "Dashboard", "Clientes": "Customers", "Agenda": "Schedule", "Financeiro": "Finance", "Serviços": "Services", "Configurações": "Settings", "Planos e contratos": "Plans & contracts", "Pagamentos": "Payments" } as Record<string, string>)[active] ?? active) : (active === "Visão geral" ? "Painel de controle" : active);
  const subtitle = language === "en"
    ? (({ "Visão geral": "Key metrics, today’s schedule, and operational shortcuts.", Clientes: "Manage contacts, appointment history, and contracts.", Agenda: "Individual appointments and group sessions with conflict prevention.", Financeiro: "Local cash flow and demo income and expense entries.", Serviços: "Service catalog, individual durations, and pricing.", Configurações: "White-label customization and secure workspace backup.", "Planos e contratos": "Manage recurring plans, contracts, and validity periods.", "Pagamentos": "Choose a payment provider for this demo workspace; no provider is connected." } as Record<string, string>)[active] ?? "Organize your business routine.")
    : (({ "Visão geral": "Indicadores essenciais, agenda do dia e atalhos operacionais.", Clientes: "Gestão completa de contatos, histórico de atendimentos e contratos.", Agenda: "Agendamentos individuais e turmas com prevenção contra conflitos de horário.", Financeiro: "Fluxo de caixa local, lançamentos de receitas e despesas demonstrativas.", Serviços: "Catálogo de procedimentos, durações individuais e tabela de preços.", Configurações: "Personalização white-label e backup seguro do workspace.", "Planos e contratos": "Gestão de planos recorrentes, contratos e períodos de vigência.", "Pagamentos": "Escolha um provedor para esta demonstração; nenhuma conta está conectada." } as Record<string, string>)[active] ?? "Organize a rotina da sua empresa.");

  const newButton = active === "Serviços" ? t("Novo serviço", "New service") : "";

  const localizedDemoValue = (value: string) => language === "en"
    ? (({
        Todos: "All", Ativo: "Active", Lead: "Lead", Arquivado: "Archived",
        Confirmado: "Confirmed", Aguardando: "Pending", Concluído: "Completed",
        Cancelado: "Cancelled", "Ausente / Falta": "No-show", Ausente: "No-show",
        Livre: "Available", Receita: "Income", Despesa: "Expense",
        Recebido: "Received", Pendente: "Pending", Receitas: "Income",
        Despesas: "Expenses", Semanal: "Weekly", Mensal: "Monthly",
        Trimestral: "Quarterly", Anual: "Yearly", Congelado: "Frozen",
        Agendada: "Scheduled", "Todos os status": "All statuses",
        "Todos os serviços": "All services", "Todos os tipos": "All types",
      } as Record<string, string>)[value] ?? value)
    : value;


  return (
    <div className="app-shell" style={{ "--purple": branding.accentColor, "--purple-contrast": getBrandContrastColor(branding.accentColor), "--purple-foreground": getReadableBrandForeground(branding.accentColor) } as React.CSSProperties}>
      <aside className={`sidebar ${menuOpen ? "sidebar-open" : ""}`}>
        <div className="brand">
          <div className="brand-mark"><Command size={21} strokeWidth={2.5} /></div>
          <div><strong>Kovian</strong><span>PLATAFORMA WHITE-LABEL</span></div>
          <button className="icon-button mobile-close" aria-label={t("Fechar menu", "Close menu")} onClick={() => setMenuOpen(false)}><X size={18} /></button>
        </div>

        <div className="workspace-switch" aria-label="Workspace de demonstração">
          <div className="workspace-avatar">{branding.shortName || "ME"}</div>
          <div className="workspace-copy">
            <strong>{branding.businessName || "Minha empresa"}</strong>
            <span>{t("Workspace de demonstração", "Demo workspace")}</span>
          </div>
        </div>

        <div className="nav-caption">{t("ESPAÇO DE TRABALHO", "WORKSPACE")}</div>
        <nav className="navigation" aria-label={t("Navegação principal", "Main navigation")}>
          {navigation.map(({ label, displayLabel, icon: Icon }) => (
            <button
              key={label}
              className={`nav-item ${active === label ? "active" : ""}`}
              onClick={() => { setActive(label); setMenuOpen(false); setQuery(""); }}
            >
              <Icon size={18} />
              <span>{language === "en" ? ({ "Início": "Home", "Alunos": "Students", "Agenda": "Schedule", "Dinheiro": "Money" } as Record<string, string>)[displayLabel] ?? displayLabel : displayLabel}</span>
              {label === "Agenda" && <span className="nav-count tabular-nums">{todayBookings.length}</span>}
            </button>
          ))}
          <button
            type="button"
            className={`nav-item more-modules-toggle ${showMoreModules ? "active" : ""}`}
            aria-expanded={showMoreModules}
            onClick={() => setShowMoreModules(value => !value)}
          >
            <ChevronDown size={18} />
            <span>{t("Mais", "More")}</span>
            <span className="nav-count">{showMoreModules ? "−" : "+"}</span>
          </button>
          {showMoreModules && (
            <div className="secondary-navigation" aria-label={t("Mais opções", "More options")}>
              {secondaryNavigation.map(({ label, icon: Icon }) => (
                <button
                  key={label}
                  type="button"
                  className={`nav-item ${active === label ? "active" : ""}`}
                  onClick={() => { setActive(label); setMenuOpen(false); setQuery(""); }}
                >
                  <Icon size={18} /><span>{language === "en" ? ({ "Serviços": "Services", "Planos e contratos": "Plans & contracts", "Pagamentos": "Payments" } as Record<string, string>)[label] : label}</span>
                </button>
              ))}
              <button type="button" className={`nav-item ${active === "Configurações" ? "active" : ""}`} onClick={() => { setActive("Configurações"); setMenuOpen(false); }}>
                <Settings2 size={18} /><span>{t("Configurações", "Settings")}</span>
              </button>
              <button type="button" className="nav-item" onClick={() => { window.history.pushState({}, "", "/cliente"); window.dispatchEvent(new Event("popstate")); }}>
                <Users size={18} /><span>{t("Portal do Cliente", "Customer Portal")}</span>
              </button>
              <button type="button" className="nav-item" onClick={() => { window.history.pushState({}, "", "/"); window.dispatchEvent(new Event("popstate")); }}>
                <Command size={18} /><span>{t("Página institucional", "Landing page")}</span>
              </button>
            </div>
          )}
        </nav>

        <div className="sidebar-spacer" />
        <div className="profile">
          <div className="profile-avatar">{userProfile?.name ? userProfile.name.slice(0, 2).toUpperCase() : "KD"}</div>
          <div className="profile-copy">
            <strong>{userProfile?.name || t("Administrador demo", "Demo administrator")}</strong>
            <span>{userProfile ? `${userProfile.role} · Plano ${userProfile.planCode || "BUSINESS"}` : t("Modo seguro local", "Local demo mode")}</span>
          </div>
        </div>
      </aside>

      {menuOpen && <button className="scrim" aria-label="Fechar menu" onClick={() => setMenuOpen(false)} />}

      <main className="main-area">
        <header className="topbar">
          <button className="icon-button mobile-menu" aria-label={t("Abrir menu", "Open menu")} onClick={() => setMenuOpen(true)}>
            <Menu size={20} />
          </button>
          <div className="breadcrumbs">
            <span>{t("Workspace", "Workspace")}</span><span className="crumb-separator">/</span><strong>{active}</strong>
          </div>
          <div className="top-actions">
            <CompactLanguageSwitch />
            {userProfile && (
              <div style={{ display: "inline-flex", alignItems: "center", gap: 6, background: "#f3f4f8", padding: "4px 8px", borderRadius: 8, fontSize: 11 }}>
                <span style={{ fontWeight: 700, color: "#008F78" }}>{userProfile.role}</span>
                <button
                  type="button"
                  onClick={handleSignOut}
                  title="Sair da conta e voltar ao login da empresa"
                  style={{ border: 0, background: "transparent", color: "#b42318", cursor: "pointer", fontSize: 11, padding: "0 2px", fontWeight: 600 }}
                >
                  Sair
                </button>
              </div>
            )}
            <button
              className="secondary-button"
              style={{ fontSize: "11px", padding: "6px 10px", display: "inline-flex", alignItems: "center", gap: "6px" }}
              onClick={() => { window.history.pushState({}, "", "/cliente"); window.dispatchEvent(new Event("popstate")); }}
            >
              <Users size={14} /> {t("Área do Cliente", "Customer Area")}
            </button>
            <div className="top-avatar" title={userProfile?.name || t("Administrador local", "Local administrator")}>
              {userProfile?.name ? userProfile.name.slice(0, 2).toUpperCase() : "KD"}
            </div>
          </div>
        </header>

        <div className="content">
          <div className="welcome-row">
            <div>
              <div className="eyebrow"><span className="status-dot" /> {t("DEMONSTRAÇÃO", "DEMO")}</div>
              <h1>{pageTitle}</h1>
              <p className="subtitle">{subtitle}</p>
            </div>
            <div style={{ display: "flex", gap: "8px", flexWrap: "wrap", alignItems: "center" }}>
              {active === "Clientes" && (
                <>
                  <button className="secondary-button" onClick={() => setCsvImportOpen(true)}>
                    <FileSpreadsheet size={16} /> {t("Importar CSV", "Import CSV")}
                  </button>
                  <button className="secondary-button" onClick={() => downloadCsvFile(generateSampleCsv(";"), "kovian-modelo-alunos-clientes.csv")} title={t("Baixar modelo de planilha CSV", "Download CSV template")}>
                    <Download size={16} /> {t("Modelo CSV", "CSV Template")}
                  </button>
                  <button className="primary-button" onClick={() => openModal("customer")}>
                    <Plus size={16} /> {t("Novo cliente", "New customer")}
                  </button>
                </>
              )}
              {active === "Agenda" && (
                <>
                  <button className="secondary-button" onClick={() => openModal("groupSession")}>
                    <Plus size={16} /> {t("Nova turma", "New group session")}
                  </button>
                  <button className="primary-button" onClick={() => openModal("booking")}>
                    <Plus size={16} /> {t("Novo agendamento", "New appointment")}
                  </button>
                </>
              )}
              {active === "Financeiro" && (
                <button className="primary-button" onClick={() => openModal("entry")}>
                  <Plus size={16} /> {t("Novo lançamento", "New entry")}
                </button>
              )}
              {active === "Planos e contratos" && (
                <button className="primary-button" onClick={() => openModal("membership")}>
                  <Plus size={16} /> {t("Novo contrato", "New contract")}
                </button>
              )}
              {newButton && (
                <button className="primary-button" onClick={() => openModal("service")}>
                  <Plus size={16} /> {newButton}
                </button>
              )}
            </div>
          </div>

          {notice && (
            <div className="notice" role="status">
              <CheckCircle2 size={17} />
              <span>{t(notice, demoMessageTranslations[notice] ?? notice)}</span>
              <button aria-label={t("Dispensar aviso", "Dismiss notice")} onClick={() => setNotice("")}><X size={15} /></button>
            </div>
          )}

          {/* DASHBOARD OVERVIEW */}
          {active === "Visão geral" && (
            <>
              <section className="stats-grid" aria-label={t("Indicadores principais", "Key metrics")}>
                {[
                  { label: t("Receita recebida", "Revenue received"), value: money(revenue), delta: t("Lançamentos locais", "Local entries"), icon: Wallet, tone: "violet" },
                  { label: t("Clientes cadastrados", "Customers"), value: String(customers.length), delta: `${customers.filter(c => c.status === "Ativo").length} ${t("ativos", "active")}`, icon: Users, tone: "blue" },
                  { label: t("Compromissos hoje", "Appointments today"), value: String(todayBookings.length), delta: `${todayBookings.filter(b => b.status === "Confirmado").length} ${t("confirmados", "confirmed")}`, icon: CalendarDays, tone: "amber" },
                  { label: t("A receber", "Receivables"), value: money(receivable), delta: t("Valores pendentes", "Pending amounts"), icon: CreditCard, tone: "green" },
                ].map(({ label, value, delta, icon: Icon, tone }) => (
                  <article className="stat-card" key={label}>
                    <div className="stat-top">
                      <span>{label}</span>
                      <span className={`stat-icon ${tone}`}><Icon size={18} /></span>
                    </div>
                    <div className="stat-value tabular-nums">{value}</div>
                    <div className="stat-delta neutral"><Clock3 size={14} /><span>{delta}</span></div>
                  </article>
                ))}
              </section>

              <section className="main-grid">
                <article className="panel revenue-panel">
                  <div className="panel-heading">
                    <div>
                      <h2>{t("Resumo financeiro", "Financial summary")}</h2>
                      <p>{t("Valores derivados dos lançamentos locais", "Values derived from local entries")}</p>
                    </div>
                    <span className="demo-tag">DEMO</span>
                  </div>
                  <div className="finance-summary">
                    <div>
                      <span>{t("Entradas recebidas", "Income received")}</span>
                      <strong className="positive tabular-nums">{money(revenue)}</strong>
                    </div>
                    <div>
                      <span>{t("Despesas pagas", "Expenses paid")}</span>
                      <strong className="negative tabular-nums">{money(expenses)}</strong>
                    </div>
                    <div>
                      <span>{t("Saldo demonstrativo", "Demo balance")}</span>
                      <strong className="tabular-nums">{money(revenue - expenses)}</strong>
                    </div>
                  </div>
                  <div className="chart-caption">{t("Este saldo não representa saldo bancário ou contabilidade oficial.", "This balance is not a bank balance or official accounting record.")}</div>
                  <div className="quick-actions">
                    <button onClick={() => openModal("entry")}><ArrowDownLeft size={16} /> {t("Registrar receita/despesa", "Record income/expense")}</button>
                    <button onClick={() => setActive("Financeiro")}>{t("Ver lançamentos", "View entries")} <ArrowUpRight size={15} /></button>
                  </div>
                </article>

                <article className="panel agenda-panel">
                  <div className="panel-heading">
                    <div>
                      <h2>{t("Agenda de hoje", "Today’s schedule")}</h2>
                      <p>{t("Próximos compromissos locais", "Upcoming local appointments")}</p>
                    </div>
                    <button className="text-button" onClick={() => setActive("Agenda")}>{t("Ver agenda completa", "View full schedule")} <ArrowUpRight size={15} /></button>
                  </div>
                  <div className="agenda-date">
                    <CalendarDays size={16} />
                    <span>{new Date().toLocaleDateString(locale, { weekday: "long", day: "2-digit", month: "long" })}</span>
                    <span className="agenda-total tabular-nums">{todayBookings.length} {t("compromissos", "appointments")}</span>
                  </div>
                  <div className="booking-list">
                    {todayBookings.slice(0, 4).map((b) => (
                      <div className="booking" key={b.id}>
                        <span className="booking-avatar lilac">{b.customer.split(" ").map(n => n[0]).slice(0, 2).join("")}</span>
                        <div className="booking-details">
                          <strong>{b.customer}</strong>
                          <span>{b.service}</span>
                          <small><Clock3 size={12} /> <span className="tabular-nums">{b.time}</span></small>
                        </div>
                        <span className={`booking-status ${b.status === "Cancelado" ? "cancelled" : b.status === "Confirmado" ? "confirmed" : b.status === "Concluído" ? "in-progress" : "waiting"}`}>
                          {localizedDemoValue(b.status)}
                        </span>
                      </div>
                    ))}
                    {todayBookings.length === 0 && (
                      <p className="empty-state">{t("Nenhum compromisso para hoje. Crie um agendamento para começar.", "No appointments today. Create an appointment to get started.")}</p>
                    )}
                  </div>
                </article>
              </section>

              <section className="bottom-grid">
                <article className="panel activity-panel">
                  <div className="panel-heading">
                    <div>
                      <h2>{t("Atividade recente", "Recent activity")}</h2>
                      <p>{t("Resumo do ambiente local", "Local workspace summary")}</p>
                    </div>
                  </div>
                  <div className="activity-row">
                    <span className="activity-icon activity-green"><CheckCircle2 size={17} /></span>
                    <div>
                      <strong className="tabular-nums">{customers.length} clientes cadastrados</strong>
                      <p>{t("Registros armazenados com validação de duplicidade", "Records stored with duplicate validation")}</p>
                    </div>
                  </div>
                  <div className="activity-row">
                    <span className="activity-icon activity-blue"><CalendarDays size={17} /></span>
                    <div>
                      <strong className="tabular-nums">{bookings.length} agendamentos registrados</strong>
                      <p>{t("Conflitos e sobreposições verificados com precisão", "Scheduling conflicts and overlaps checked precisely")}</p>
                    </div>
                  </div>
                  <div className="activity-row">
                    <span className="activity-icon activity-violet"><Wallet size={17} /></span>
                    <div>
                      <strong className="tabular-nums">{entries.length} lançamentos financeiros</strong>
                      <p>{t("Classificação por receitas e despesas com exportação CSV", "Income and expense classification with CSV export")}</p>
                    </div>
                  </div>
                </article>

                <article className="panel getting-started">
                  <div className="getting-icon"><Sparkles size={20} /></div>
                  <div className="getting-copy">
                    <span className="eyebrow">{t("ARQUITETURA & VISÃO", "ARCHITECTURE & VISION")}</span>
                    <h2>{t("Um só lugar para o seu negócio.", "One place for your business.")}</h2>
                    <p>{t("Esta base interativa valida fluxos genéricos. A API tenant-scoped já começou; ainda falta ligar a interface à autenticação OIDC real, persistência no servidor e ferramentas autorizadas do Kovi AI.", "This interactive foundation validates generic workflows. The tenant-scoped API has started; real OIDC authentication, server persistence, and authorized Kovi AI tools still need to be connected.")}</p>
                  </div>
                </article>
              </section>
            </>
          )}

          {/* CUSTOMERS / CRM */}
          {active === "Clientes" && (
            <section className="panel data-panel">
              <div className="panel-heading">
                <div>
                  <h2>{t("Clientes e contatos", "Customers and contacts")}</h2>
                  <p>{filteredCustomers.length} {t("registros encontrados", "records found")}</p>
                </div>
                <div className="quick-actions">
                  <div className="segmented-control" role="tablist">
                    {(["Todos", "Ativo", "Lead", "Arquivado"] as const).map(tab => (
                      <button
                        key={tab}
                        className={`segmented-tab ${customerStatusFilter === tab ? "active" : ""}`}
                        onClick={() => setCustomerStatusFilter(tab)}
                      >
                        {tab}
                      </button>
                    ))}
                  </div>
                  <button onClick={() => exportCsv("kovian-clientes-demo.csv", [
                    ["Nome", "E-mail", "País", "Telefone", "Status"],
                    ...filteredCustomers.map(c => [c.name, c.email, c.countryCode, c.phone, c.status])
                  ])}>
                    Exportar CSV
                  </button>
                  <button className="secondary-button" onClick={() => setCsvImportOpen(true)}>
                    <FileSpreadsheet size={15} /> {t("Importar CSV", "Import CSV")}
                  </button>
                  <button className="secondary-button" onClick={() => downloadCsvFile(generateSampleCsv(";"), "kovian-modelo-alunos-clientes.csv")} title={t("Baixar modelo de planilha CSV", "Download CSV template")}>
                    <Download size={15} /> {t("Modelo CSV", "CSV Template")}
                  </button>
                  <button className="secondary-button" onClick={() => openModal("customer")}>
                    <Plus size={15} /> Novo cliente
                  </button>
                </div>
              </div>

              <div className="table-wrap">
                <table>
                  <thead>
                    <tr>
                      <th>{t("Cliente", "Customer")}</th>
                      <th>{t("Contato", "Contact")}</th>
                      <th>{t("Status", "Status")}</th>
                      <th>{t("Histórico", "History")}</th>
                      <th>{t("Ações", "Actions")}</th>
                    </tr>
                  </thead>
                  <tbody>
                    {filteredCustomers.map(c => (
                      <tr key={c.id}>
                        <td>
                          <strong>{c.name}</strong>
                          <small>{t("ID local", "Local ID")} #{c.id}</small>
                        </td>
                        <td>
                          {c.email || "—"}
                          <small>{c.countryCode || "BR"} · {c.phone || t("Sem telefone", "No phone")}</small>
                        </td>
                        <td>
                          <span className={`booking-status ${c.status === "Ativo" ? "confirmed" : c.status === "Arquivado" ? "cancelled" : "waiting"}`}>
                            {localizedDemoValue(c.status)}
                          </span>
                        </td>
                        <td>
                          <button
                            className="secondary-button"
                            style={{ padding: "4px 8px", fontSize: "10px" }}
                            onClick={() => setCustomerDetail(c)}
                            title={t("Ver histórico do cliente", "View customer history")}
                          >
                            <Eye size={12} /> {t("Detalhes", "Details")}
                          </button>
                        </td>
                        <td>
                          <div style={{ display: "flex", gap: "6px", alignItems: "center" }}>
                            <button
                              className="row-action"
                              onClick={() => setEditingCustomer(c)}
                              title={t("Editar dados do cliente", "Edit customer details")}
                              aria-label={`Editar ${c.name}`}
                            >
                              <Edit3 size={15} />
                            </button>
                            {c.status === "Arquivado" ? (
                              <button
                                className="row-action"
                                onClick={() => restoreCustomer(c.id)}
                                title={t("Restaurar cliente arquivado", "Restore archived customer")}
                                aria-label={`Restaurar ${c.name}`}
                                style={{ color: "#2eaa81" }}
                              >
                                <RotateCcw size={15} />
                              </button>
                            ) : (
                              <button
                                className="row-action"
                                onClick={() => removeCustomer(c.id)}
                                aria-label={`Arquivar ${c.name}`}
                                title={t("Arquivar cliente", "Archive customer")}
                              >
                                <Archive size={15} />
                              </button>
                            )}
                          </div>
                        </td>
                      </tr>
                    ))}
                  </tbody>
                </table>
                {filteredCustomers.length === 0 && (
                  <p className="empty-state">{t("Nenhum cliente corresponde aos filtros atuais.", "No customers match the current filters.")}</p>
                )}
              </div>
            </section>
          )}

          {/* AGENDA & APPOINTMENTS */}
          {active === "Agenda" && (
            <>
              <section className="panel data-panel">
                <div className="panel-heading">
                  <div>
                    <h2>{t("Compromissos e horários", "Appointments and time slots")}</h2>
                    <p>{t("Agendamentos com detecção de conflitos e durações personalizadas", "Appointments with conflict detection and custom durations")}</p>
                  </div>
                  <div className="quick-actions">
                    <button onClick={() => exportCsv("kovian-agenda-demo.csv", [
                      ["Data", "Horário", "Cliente", "Serviço", "Status"],
                      ...filteredBookings.map(b => [b.date, b.time, b.customer, b.service, b.status])
                    ])}>
                      Exportar CSV
                    </button>
                    <button className="secondary-button" onClick={() => openModal("booking")}>
                      <Plus size={15} /> Novo agendamento
                    </button>
                  </div>
                </div>

                {/* Sub-toolbar with date navigation and filters */}
                <div style={{ display: "flex", flexWrap: "wrap", alignItems: "center", justifyContent: "space-between", gap: "12px", padding: "12px 14px", background: "#fbfbfc", border: "1px solid #f0f1f6", borderRadius: "10px", margin: "0 0 16px" }}>
                  <div style={{ display: "flex", alignItems: "center", gap: "8px" }}>
                    <button className="secondary-button" style={{ padding: "6px 8px" }} onClick={() => setAgendaDate(today())}>
                      Hoje
                    </button>
                    <button className="row-action" style={{ width: "28px", height: "28px" }} onClick={() => shiftDate(-1)} aria-label={t("Dia anterior", "Previous day")}>
                      <ChevronLeft size={16} />
                    </button>
                    <input
                      type="date"
                      value={agendaDate}
                      onChange={(e) => setAgendaDate(e.target.value)}
                      style={{ padding: "5px 8px", border: "1px solid #dfe2eb", borderRadius: "7px", fontSize: "11px", fontWeight: "600", color: "#374151" }}
                    />
                    <button className="row-action" style={{ width: "28px", height: "28px" }} onClick={() => shiftDate(1)} aria-label={t("Próximo dia", "Next day")}>
                      <ChevronRight size={16} />
                    </button>
                    <span style={{ fontSize: "11px", color: "#6b7280", marginLeft: "4px" }}>
                      {new Date(agendaDate + "T12:00:00").toLocaleDateString(locale, { weekday: "short", day: "2-digit", month: "long" })}
                    </span>
                  </div>

                  <div style={{ display: "flex", gap: "8px", flexWrap: "wrap", alignItems: "center" }}>
                    <div className="segmented-control" role="tablist">
                      {(["list", "day", "week"] as const).map(viewMode => (
                        <button
                          key={viewMode}
                          className={`segmented-tab ${agendaView === viewMode ? "active" : ""}`}
                          onClick={() => setAgendaView(viewMode)}
                        >
                          {viewMode === "list" ? "Lista" : viewMode === "day" ? "Dia" : "Semana"}
                        </button>
                      ))}
                    </div>

                    <select
                      value={agendaStatusFilter}
                      onChange={(e) => setAgendaStatusFilter(e.target.value)}
                      className="status-select"
                      aria-label="Filtrar por status"
                    >
                      <option value="Todos">Todos os status</option>
                      <option value="Confirmado">Confirmado</option>
                      <option value="Aguardando">Aguardando</option>
                      <option value="Concluído">Concluído</option>
                      <option value="Cancelado">Cancelado</option>
                      <option value="Ausente">Ausente / Falta</option>
                    </select>

                    <select
                      value={agendaServiceFilter}
                      onChange={(e) => setAgendaServiceFilter(e.target.value)}
                      className="status-select"
                      aria-label="Filtrar por serviço"
                    >
                      <option value="Todos">Todos os serviços</option>
                      {services.map(s => <option key={s.id} value={s.name}>{s.name}</option>)}
                    </select>
                  </div>
                </div>

                {/* VIEW: LIST */}
                {agendaView === "list" && (
                  <div className="table-wrap">
                    <table>
                      <thead>
                        <tr>
                          <th>{t("Data e hora", "Date and time")}</th>
                          <th>Cliente</th>
                          <th>{t("Serviço", "Service")}</th>
                          <th>Status</th>
                          <th>Ações</th>
                        </tr>
                      </thead>
                      <tbody>
                        {filteredBookings.slice().sort((a, b) => a.date.localeCompare(b.date) || a.time.localeCompare(b.time)).map(b => (
                          <tr key={b.id}>
                            <td>
                              <strong>{new Date(`${b.date}T12:00:00`).toLocaleDateString(locale)}</strong>
                              <small className="tabular-nums">{b.time}</small>
                            </td>
                            <td>{b.customer}</td>
                            <td>{b.service}</td>
                            <td>
                              <span className={`booking-status ${b.status === "Cancelado" ? "cancelled" : b.status === "Confirmado" ? "confirmed" : b.status === "Concluído" ? "in-progress" : "waiting"}`}>
                                {localizedDemoValue(b.status)}
                              </span>
                            </td>
                            <td>
                              <div style={{ display: "flex", gap: "6px", alignItems: "center" }}>
                                <select
                                  className="status-select"
                                  aria-label={t(`Status de ${b.customer}`, `Status for ${b.customer}`)}
                                  value={b.status}
                                  onChange={e => updateBookingStatus(b.id, e.target.value as Booking["status"])}
                                >
                                  <option value="Confirmado">{t("Confirmado", "Confirmed")}</option>
                                  <option value="Aguardando">{t("Aguardando", "Pending")}</option>
                                  <option value="Concluído">{t("Concluído", "Completed")}</option>
                                  <option value="Cancelado">{t("Cancelado", "Cancelled")}</option>
                                  <option value="Ausente">{t("Ausente", "No-show")}</option>
                                </select>
                                <button
                                  className="row-action"
                                  onClick={() => setEditingBooking(b)}
                                  title={t("Remarcar ou editar compromisso", "Reschedule or edit appointment")}
                                  aria-label={`Editar agendamento de ${b.customer}`}
                                >
                                  <Edit3 size={14} />
                                </button>
                              </div>
                            </td>
                          </tr>
                        ))}
                      </tbody>
                    </table>
                    {filteredBookings.length === 0 && (
                      <p className="empty-state">{t("Nenhum compromisso encontrado para os filtros selecionados.", "No appointments match the selected filters.")}</p>
                    )}
                  </div>
                )}

                {/* VIEW: DAY TIMELINE */}
                {agendaView === "day" && (
                  <div className="day-schedule-view">
                    <div style={{ display: "flex", justifyContent: "space-between", alignItems: "center", marginBottom: "14px", paddingBottom: "10px", borderBottom: "1px solid #eceef3" }}>
                      <strong>{t("Atendimentos em", "Appointments on")} {new Date(agendaDate + "T12:00:00").toLocaleDateString(locale, { dateStyle: "full" })}</strong>
                      <span className="tabular-nums" style={{ fontSize: "11px", color: "#6b7280" }}>
                        {bookings.filter(b => b.date === agendaDate).length} agendamentos no dia
                      </span>
                    </div>

                    <div className="timeline-grid">
                      {["08:00", "09:00", "10:00", "11:00", "12:00", "13:00", "14:00", "15:00", "16:00", "17:00", "18:00", "19:00"].map(slotTime => {
                        const slotBookings = bookings.filter(b => b.date === agendaDate && b.time.startsWith(slotTime.slice(0, 2)));
                        return (
                          <div key={slotTime} className="timeline-hour-row">
                            <span className="timeline-hour-label tabular-nums">{slotTime}</span>
                            <div className="timeline-hour-slot">
                              {slotBookings.map(b => (
                                <div key={b.id} className={`timeline-card ${b.status === "Cancelado" ? "cancelled" : b.status === "Confirmado" ? "confirmed" : "pending"}`}>
                                  <div style={{ display: "flex", justifyContent: "space-between", alignItems: "flex-start", gap: "8px" }}>
                                    <div>
                                      <strong style={{ fontSize: "12px", display: "block" }}>{b.customer}</strong>
                                      <span style={{ fontSize: "11px", color: "#6b7280" }}>{b.service}</span>
                                    </div>
                                    <span className="tabular-nums" style={{ fontSize: "11px", fontWeight: "700" }}>{b.time}</span>
                                  </div>
                                  <div style={{ display: "flex", justifyContent: "space-between", alignItems: "center", marginTop: "8px" }}>
                                    <span className={`booking-status ${b.status === "Cancelado" ? "cancelled" : b.status === "Confirmado" ? "confirmed" : "waiting"}`} style={{ fontSize: "9px" }}>
                                      {localizedDemoValue(b.status)}
                                    </span>
                                    <button
                                      className="secondary-button"
                                      style={{ padding: "2px 6px", fontSize: "10px" }}
                                      onClick={() => setEditingBooking(b)}
                                    >
                                      Remarcar
                                    </button>
                                  </div>
                                </div>
                              ))}
                              {slotBookings.length === 0 && (
                                <span className="timeline-free-slot">Livre</span>
                              )}
                            </div>
                          </div>
                        );
                      })}
                    </div>
                  </div>
                )}

                {/* VIEW: WEEK OVERVIEW */}
                {agendaView === "week" && (
                  <div className="week-schedule-view">
                    <div className="week-grid">
                      {Array.from({ length: 7 }, (_, i) => {
                        const baseDate = new Date(agendaDate + "T12:00:00");
                        const dayOfWeek = baseDate.getDay();
                        baseDate.setDate(baseDate.getDate() - dayOfWeek + i);
                        const dayStr = `${baseDate.getFullYear()}-${String(baseDate.getMonth() + 1).padStart(2, "0")}-${String(baseDate.getDate()).padStart(2, "0")}`;
                        const dayBookings = bookings.filter(b => b.date === dayStr);
                        const isCurrent = dayStr === today();

                        return (
                          <div key={dayStr} className={`week-day-column ${isCurrent ? "current-day" : ""}`}>
                            <div className="week-day-header">
                              <span style={{ textTransform: "uppercase", fontSize: "10px", fontWeight: "700", color: isCurrent ? "var(--purple)" : "#6b7280" }}>
                                {baseDate.toLocaleDateString(locale, { weekday: "short" })}
                              </span>
                              <strong className="tabular-nums" style={{ fontSize: "14px" }}>
                                {baseDate.getDate()}
                              </strong>
                            </div>
                            <div className="week-day-events">
                              {dayBookings.map(b => (
                                <div
                                  key={b.id}
                                  className={`week-event-chip ${b.status === "Cancelado" ? "cancelled" : "active"}`}
                                  onClick={() => setEditingBooking(b)}
                                  title={`${b.time} - ${b.customer} (${b.service})`}
                                >
                                  <span className="tabular-nums" style={{ fontWeight: "700" }}>{b.time}</span>
                                  <span>{b.customer}</span>
                                </div>
                              ))}
                              {dayBookings.length === 0 && (
                                <span style={{ fontSize: "10px", color: "#a0a5b1", textAlign: "center", display: "block", padding: "12px 0" }}>
                                  Sem agendamentos
                                </span>
                              )}
                            </div>
                          </div>
                        );
                      })}
                    </div>
                  </div>
                )}
              </section>

              {/* GROUP SESSIONS / TURMAS */}
              <section className="panel data-panel">
                <div className="panel-heading">
                  <div>
                    <h2>{t("Atendimentos e sessões em grupo", "Appointments and group sessions")}</h2>
                    <p>{t("Mesmo calendário da Agenda, com capacidade, lista de espera e presença", "Same schedule calendar, with capacity, waitlist and attendance")}</p>
                  </div>
                  <div className="quick-actions">
                    <button className="secondary-button" onClick={() => openModal("groupSession")}>
                      <Plus size={15} /> Nova turma
                    </button>
                    <span className="demo-tag">DEMO</span>
                  </div>
                </div>

                <div className="service-grid">
                  {groupSessions.filter(s => s.date === today() || query.length > 0 || agendaDate === s.date).map(session => (
                    <article className="service-card" key={session.id}>
                      <span className="service-category">{session.status}</span>
                      <h3>{session.title}</h3>
                      <p>
                        {new Date(`${session.date}T12:00:00`).toLocaleDateString(locale)} · <span className="tabular-nums">{session.time}</span>
                      </p>
                      <strong className="tabular-nums">{session.enrolledCustomers.length}/{session.capacity} vagas</strong>
                      <p>
                        <span className="tabular-nums">{session.waitlistCustomers.length}</span> na lista de espera · <span className="tabular-nums">{session.attendedCustomers.length}</span> presenças
                      </p>

                      {session.enrolledCustomers.length > 0 && (
                        <div style={{ margin: "10px 0", fontSize: "11px", background: "#f8f9fa", padding: "8px", borderRadius: "6px" }}>
                          <span style={{ fontWeight: "600", color: "#4b5563" }}>Inscritos:</span>
                          <div style={{ display: "flex", flexWrap: "wrap", gap: "4px", marginTop: "4px" }}>
                            {session.enrolledCustomers.map(name => (
                              <div key={name} style={{ display: "flex", gap: "4px", flexWrap: "wrap" }}>
                              <button
                                type="button"
                                onClick={() => checkInGroupSession(session.id, name)}
                                disabled={session.status !== "Agendada" || session.attendedCustomers.includes(name)}
                                aria-label={session.attendedCustomers.includes(name) ? `Presença registrada: ${name}` : `Registrar presença de ${name}`}
                                style={{ background: session.attendedCustomers.includes(name) ? "#dcfce7" : "#fff", border: "1px solid #e5e7eb", padding: "3px 7px", borderRadius: "4px", fontSize: "10px", cursor: "pointer" }}
                              >
                                {name} {session.attendedCustomers.includes(name) ? "✓ Presente" : "· Marcar presença"}
                              </button>
                              <button
                                type="button"
                                onClick={() => removeGroupEnrollment(session.id, name)}
                                disabled={session.status !== "Agendada" || session.attendedCustomers.includes(name)}
                                aria-label={`Remover ${name} da turma`}
                                style={{ background: "#fff", border: "1px solid #fecaca", color: "#b91c1c", padding: "3px 7px", borderRadius: "4px", fontSize: "10px", cursor: "pointer" }}
                              >
                                Remover
                              </button>
                              </div>
                            ))}
                          </div>
                        </div>
                      )}

                      <div className="quick-actions">
                        <button onClick={() => enrollInGroupSession(session.id)} disabled={session.status !== "Agendada"}>
                          <Plus size={15}/> Inscrever cliente
                        </button>
                        <button onClick={() => promoteWaitlistCustomer(session.id)} disabled={session.status !== "Agendada" || session.enrolledCustomers.length >= session.capacity || session.waitlistCustomers.length === 0}>
                          <Users size={15}/> Promover espera
                        </button>
                        <button onClick={() => updateGroupSessionStatus(session.id, "Concluída")} disabled={session.status !== "Agendada"}>
                          <Check size={15}/> Concluir turma
                        </button>
                        <button onClick={() => updateGroupSessionStatus(session.id, "Cancelada")} disabled={session.status !== "Agendada"}>
                          <X size={15}/> Cancelar turma
                        </button>
                      </div>
                    </article>
                  ))}
                  {groupSessions.length === 0 && (
                    <p className="empty-state">Nenhuma sessão em grupo cadastrada.</p>
                  )}
                </div>
                <p className="muted-note">Dados demonstrativos locais. No servidor, capacidade e lista de espera são protegidas por transação e isolamento por empresa.</p>
              </section>
            </>
          )}

          {/* FINANCIAL LEDGER */}
          {active === "Financeiro" && (
            <section className="panel data-panel">
              <div className="panel-heading">
                <div>
                  <h2>{t("Lançamentos financeiros", "Financial entries")}</h2>
                  <p>{t("Controle demonstrativo, sem integração bancária", "Demo tracking, without bank integration")}</p>
                </div>
                <div className="quick-actions">
                  <div className="segmented-control" role="tablist">
                    {(["Todos", "Hoje", "Semana", "Mês"] as const).map(p => (
                      <button
                        key={p}
                        className={`segmented-tab ${financePeriodFilter === p ? "active" : ""}`}
                        onClick={() => setFinancePeriodFilter(p)}
                      >
                        {p}
                      </button>
                    ))}
                  </div>

                  <select
                    value={financeTypeFilter}
                    onChange={(e) => setFinanceTypeFilter(e.target.value as "Todos" | "Receita" | "Despesa")}
                    className="status-select"
                    aria-label="Filtrar por tipo"
                  >
                    <option value="Todos">Todos os tipos</option>
                    <option value="Receita">Receitas</option>
                    <option value="Despesa">Despesas</option>
                  </select>

                  <button onClick={() => exportCsv("kovian-financeiro-demo.csv", [
                    ["Descrição", "Tipo", "Data", "Status", "Valor (R$)"],
                    ...filteredEntries.map(e => [e.description, e.type, e.date, e.status, e.amount])
                  ])}>
                    Exportar CSV
                  </button>
                  <button className="secondary-button" onClick={() => openModal("entry")}>
                    <Plus size={15} /> Novo lançamento
                  </button>
                </div>
              </div>

              <div className="finance-totals">
                <div>
                  <span>Receitas recebidas</span>
                  <strong className="positive tabular-nums">{money(revenue)}</strong>
                </div>
                <div>
                  <span>Despesas pagas</span>
                  <strong className="negative tabular-nums">{money(expenses)}</strong>
                </div>
                <div>
                  <span>Saldo local</span>
                  <strong className="tabular-nums">{money(revenue - expenses)}</strong>
                </div>
                <div>
                  <span>Receitas pendentes</span>
                  <strong className="tabular-nums">{money(receivable)}</strong>
                </div>
              </div>

              <div className="table-wrap">
                <table>
                  <thead>
                    <tr>
                      <th>{t("Descrição", "Description")}</th>
                      <th>{t("Tipo", "Type")}</th>
                      <th>{t("Data", "Date")}</th>
                      <th>Status</th>
                      <th>{t("Valor", "Amount")}</th>
                    </tr>
                  </thead>
                  <tbody>
                    {filteredEntries.map(e => (
                      <tr key={e.id}>
                        <td><strong>{e.description}</strong></td>
                        <td>
                          <span className={e.type === "Receita" ? "positive" : "negative"}>
                            {localizedDemoValue(e.type)}
                          </span>
                        </td>
                        <td>{new Date(`${e.date}T12:00:00`).toLocaleDateString(locale)}</td>
                        <td>
                          <span className={`booking-status ${e.status === "Recebido" ? "confirmed" : "waiting"}`}>
                            {localizedDemoValue(e.status)}
                          </span>
                        </td>
                        <td className={`${e.type === "Receita" ? "positive" : "negative"} tabular-nums`}>
                          {e.type === "Despesa" ? "− " : "+ "}{money(e.amount)}
                        </td>
                      </tr>
                    ))}
                  </tbody>
                </table>
                {filteredEntries.length === 0 && (
                  <p className="empty-state">Nenhum lançamento encontrado para os filtros selecionados.</p>
                )}
              </div>
            </section>
          )}

          {/* PAYMENT PROVIDER SETTINGS — LOCAL DEMO ONLY */}
          {active === "Pagamentos" && (
            <section className="panel data-panel">
              <div className="panel-heading">
                <div>
                  <h2>{t("Provedor de pagamentos", "Payment provider")}</h2>
                  <p>{t("Escolha demonstrativa para o workspace. Nenhuma conta é conectada nesta tela.", "Demo-only workspace preference. This screen does not connect an account.")}</p>
                </div>
                <span className="demo-tag">DEMO</span>
              </div>
              <div className="notice" role="note">
                <Activity size={16} />
                <span>{t("Esta configuração fica somente neste navegador. Não habilita cobranças reais e não substitui a conexão segura pelo servidor.", "This preference is stored only in this browser. It does not enable real charges or replace secure server-side onboarding.")}</span>
              </div>
              <div className="stats-grid" style={{ marginTop: 16 }}>
                {([
                  { id: "STRIPE_CONNECT", title: "Stripe Connect", desc: t("Conta conectada da empresa e pagamentos elegíveis.", "Connected business account and eligible payments.") },
                  { id: "MERCADO_PAGO", title: "Mercado Pago", desc: t("Opção a avaliar para o Brasil e meios locais.", "Option to evaluate for Brazil and local methods.") },
                  { id: "ASAAS", title: "Asaas", desc: t("Opção a avaliar para cobranças e recorrência no Brasil.", "Option to evaluate for Brazilian billing and recurring payments.") },
                  { id: "PAGARME", title: "Pagar.me", desc: t("Alternativa brasileira sujeita a análise técnica e comercial.", "Brazilian alternative pending technical and commercial review.") },
                ] as const).map(provider => (
                  <article className="stat-card" key={provider.id} style={{ cursor: "pointer", border: demoPaymentProvider === provider.id ? "2px solid #008F78" : undefined }}>
                    <div className="stat-top"><strong>{provider.title}</strong><span className="stat-icon"><CreditCard size={18} /></span></div>
                    <p style={{ minHeight: 42 }}>{provider.desc}</p>
                    <button className={demoPaymentProvider === provider.id ? "primary-button" : "secondary-button"} onClick={() => { setDemoPaymentProvider(provider.id); setNotice(t("Preferência salva apenas na demonstração local. O provedor continua desconectado.", "Preference saved only in the local demo. The provider remains disconnected.")); }}>
                      {demoPaymentProvider === provider.id ? t("Selecionado na demonstração", "Selected in demo") : t("Selecionar na demonstração", "Select in demo")}
                    </button>
                  </article>
                ))}
              </div>
              <div className="panel" style={{ marginTop: 16, padding: 16 }}>
                <h3>{t("Estado da conexão", "Connection status")}</h3>
                <p><strong>{t("Provedor escolhido:", "Selected provider:")}</strong> {demoPaymentProvider === "NONE" ? t("Nenhum", "None") : demoPaymentProvider.replace("_", " ")}</p>
                <p><strong>{t("Status:", "Status:")}</strong> {t("Não conectado", "Not connected")}</p>
                <p className="muted-note">{t("Próximas etapas reais: autenticação/onboarding no provedor, armazenamento seguro de credenciais no backend, validação de webhooks e testes em sandbox. Não insira chaves secretas nesta demonstração.", "Real next steps: provider onboarding, secure backend credential storage, webhook verification, and sandbox tests. Do not enter secret keys in this demo.")}</p>
              </div>
            </section>
          )}

          {/* SERVICES CATALOG */}
          {active === "Serviços" && (
            <section className="panel data-panel">
              <div className="panel-heading">
                <div>
                  <h2>{t("Catálogo de serviços", "Service catalog")}</h2>
                  <p>{services.filter(s => s.active !== false).length} ativos · {services.length} no catálogo local</p>
                </div>
                <div className="quick-actions">
                  <div className="segmented-control">
                    {serviceCategories.map(cat => (
                      <button
                        key={cat}
                        className={`segmented-tab ${serviceCategoryFilter === cat ? "active" : ""}`}
                        onClick={() => setServiceCategoryFilter(cat)}
                      >
                        {cat}
                      </button>
                    ))}
                  </div>

                  <button className="secondary-button" onClick={() => exportCsv("kovian-servicos-demo.csv", [
                    ["Nome", "Categoria", "Duração (min)", "Preço (R$)", "Status"],
                    ...filteredServices.map(s => [s.name, s.category, s.duration, s.price, s.active === false ? "Inativo" : "Ativo"])
                  ])}>
                    Exportar CSV
                  </button>
                  <button className="primary-button" onClick={() => openModal("service")}>
                    <Plus size={15} /> Novo serviço
                  </button>
                </div>
              </div>

              <div className="service-grid">
                {filteredServices.map(s => (
                  <article className={`service-card ${s.active === false ? "service-inactive" : ""}`} key={s.id}>
                    <span className="service-symbol"><Activity size={18} /></span>
                    <span className="service-category">{s.category}</span>
                    <h3>{s.name}</h3>
                    <p className="tabular-nums">{s.duration} minutos de duração</p>
                    <strong className="tabular-nums">{money(s.price)}</strong>
                    <div className="quick-actions">
                      <span className={`booking-status ${s.active === false ? "waiting" : "confirmed"}`}>
                        {s.active === false ? "Inativo" : "Ativo"}
                      </span>
                      <div style={{ display: "flex", gap: "6px" }}>
                        <button onClick={() => setEditingService(s)} title="Editar serviço">
                          <Edit3 size={13} /> Editar
                        </button>
                        <button onClick={() => toggleServiceStatus(s.id)}>
                          {s.active === false ? "Reativar" : "Inativar"}
                        </button>
                      </div>
                    </div>
                  </article>
                ))}
              </div>
              {filteredServices.length === 0 && (
                <p className="empty-state">Nenhum serviço corresponde à busca.</p>
              )}
              <p className="muted-note">O catálogo pode ser testado localmente nesta demonstração. Os dados ainda não são enviados ao servidor; a API real exige token OIDC e workspace autorizado.</p>
            </section>
          )}

          {/* PLANS & CONTRACTS */}
          {active === "Planos e contratos" && (
            <section className="panel data-panel">
              <div className="panel-heading">
                <div>
                  <h2>{t("Planos e contratos", "Plans and contracts")}</h2>
                  <p>{filteredMemberships.length} contratos demonstrativos · cobranças pertencem ao Financeiro</p>
                </div>
                <div className="quick-actions">
                  <div className="segmented-control">
                    {(["Todos", "Ativo", "Congelado", "Cancelado"] as const).map(statusTab => (
                      <button
                        key={statusTab}
                        className={`segmented-tab ${membershipStatusFilter === statusTab ? "active" : ""}`}
                        onClick={() => setMembershipStatusFilter(statusTab)}
                      >
                        {statusTab}
                      </button>
                    ))}
                  </div>

                  <button onClick={() => exportCsv("kovian-contratos-demo.csv", [
                    ["Cliente", "Plano", "Periodicidade", "Valor (R$)", "Início", "Fim", "Status"],
                    ...filteredMemberships.map(m => [m.customer, m.plan, m.interval, m.price, m.startDate, m.endDate, m.status])
                  ])}>
                    Exportar CSV
                  </button>
                  <button className="secondary-button" onClick={() => openModal("membership")}>
                    <Plus size={15} /> Novo contrato
                  </button>
                </div>
              </div>

              <div style={{ background: "#f8faff", border: "1px solid #dbeafe", borderRadius: 12, padding: "16px 20px", marginBottom: 20 }}>
                <div style={{ display: "flex", alignItems: "center", justifyContent: "space-between", flexWrap: "wrap", gap: 10, marginBottom: 8 }}>
                  <div>
                    <span style={{ fontSize: 11, fontWeight: 800, textTransform: "uppercase", letterSpacing: "0.5px", color: "#008F78" }}>
                      Plano da Empresa
                    </span>
                    <h3 style={{ margin: "2px 0 0", fontSize: 16, color: "#0f172a" }}>
                      KOVIAN Business — Operação Empresarial Completa
                    </h3>
                  </div>
                  <span className="status-pill ok">Ativo · Recursos Ilimitados</span>
                </div>
                <p style={{ margin: "0 0 12px", fontSize: 12, color: "#475569" }}>
                  Seu estabelecimento possui o plano empresarial ativo para operação diária, sem limitações artificiais para agendamentos, clientes ou equipe.
                </p>
                <div style={{ display: "grid", gridTemplateColumns: "repeat(auto-fit, minmax(160px, 1fr))", gap: 10 }}>
                  <div style={{ background: "#fff", padding: "10px 12px", borderRadius: 8, border: "1px solid #e2e8f0" }}>
                    <small style={{ fontSize: 10, color: "#64748b", textTransform: "uppercase", fontWeight: 700 }}>Membros da Equipe</small>
                    <strong style={{ display: "block", fontSize: 13, color: "#0f172a" }}>Até 15 assentos</strong>
                  </div>
                  <div style={{ background: "#fff", padding: "10px 12px", borderRadius: 8, border: "1px solid #e2e8f0" }}>
                    <small style={{ fontSize: 10, color: "#64748b", textTransform: "uppercase", fontWeight: 700 }}>Unidades de Negócio</small>
                    <strong style={{ display: "block", fontSize: 13, color: "#0f172a" }}>Até 5 unidades</strong>
                  </div>
                  <div style={{ background: "#fff", padding: "10px 12px", borderRadius: 8, border: "1px solid #e2e8f0" }}>
                    <small style={{ fontSize: 10, color: "#64748b", textTransform: "uppercase", fontWeight: 700 }}>Relatórios &amp; Balancete</small>
                    <strong style={{ display: "block", fontSize: 13, color: "#0f172a" }}>Nível Avançado</strong>
                  </div>
                  <div style={{ background: "#fff", padding: "10px 12px", borderRadius: 8, border: "1px solid #e2e8f0" }}>
                    <small style={{ fontSize: 10, color: "#64748b", textTransform: "uppercase", fontWeight: 700 }}>Portal do Cliente</small>
                    <strong style={{ display: "block", fontSize: 13, color: "#0f172a" }}>Autenticado (/cliente)</strong>
                  </div>
                </div>
              </div>

              <div className="table-wrap">
                <table>
                  <thead>
                    <tr>
                      <th>{t("Cliente e plano", "Customer and plan")}</th>
                      <th>{t("Periodicidade", "Billing interval")}</th>
                      <th>{t("Valor contratado", "Contract value")}</th>
                      <th>{t("Vigência", "Term")}</th>
                      <th>Status</th>
                      <th>{t("Ação", "Action")}</th>
                    </tr>
                  </thead>
                  <tbody>
                    {filteredMemberships.map(m => (
                      <tr key={m.id}>
                        <td>
                          <strong>{m.customer}</strong>
                          <small>{m.plan}</small>
                        </td>
                        <td>{localizedDemoValue(m.interval)}</td>
                        <td className="tabular-nums">{money(m.price)}</td>
                        <td>
                          <strong>{new Date(`${m.startDate}T12:00:00`).toLocaleDateString(locale)}</strong>
                          <small>{m.endDate ? `${t("Até", "Until")} ${new Date(`${m.endDate}T12:00:00`).toLocaleDateString(locale)}` : t("Sem data final", "No end date")}</small>
                        </td>
                        <td>
                          <span className={`booking-status ${m.status === "Ativo" ? "confirmed" : m.status === "Cancelado" ? "cancelled" : "waiting"}`}>
                            {localizedDemoValue(m.status)}
                          </span>
                        </td>
                        <td>
                          <select
                            className="status-select"
                            aria-label={`Status do contrato de ${m.customer}`}
                            value={m.status}
                            onChange={e => updateMembershipStatus(m.id, e.target.value as Membership["status"])}
                          >
                            <option>Ativo</option>
                            <option>Congelado</option>
                            <option>Cancelado</option>
                          </select>
                        </td>
                      </tr>
                    ))}
                  </tbody>
                </table>
                {filteredMemberships.length === 0 && (
                  <p className="empty-state">{t("Nenhum contrato encontrado.", "No contracts found.")}</p>
                )}
              </div>
              <p className="muted-note">Demonstração: contratos não geram cobranças reais.</p>
            </section>
          )}

          {/* SETTINGS */}
          {active === "Configurações" && (
            <section className="panel data-panel">
              <div className="panel-heading">
                <div>
                  <h2>{t("Configurações do workspace", "Workspace settings")}</h2>
                  <p>{t("Personalize a aparência da sua empresa.", "Customize your company appearance.")}</p>
                </div>
                <span className="demo-tag">DEMONSTRAÇÃO</span>
              </div>

              <div className="branding-editor">
                <label>
                  Nome da empresa
                  <input
                    maxLength={80}
                    value={branding.businessName}
                    onChange={e => setBranding(old => ({ ...old, businessName: e.target.value }))}
                    placeholder="Nome exibido no sistema"
                  />
                </label>
                <label>
                  Sigla da empresa
                  <input
                    maxLength={3}
                    value={branding.shortName}
                    onChange={e => setBranding(old => ({ ...old, shortName: e.target.value.toUpperCase().replace(/[^A-Z0-9]/g, "") }))}
                    placeholder="ME"
                  />
                </label>
                <label>
                  Cor principal
                  <div className="color-field">
                    <input
                      aria-label="Cor principal da marca"
                      type="color"
                      value={branding.accentColor}
                      onChange={e => setBranding(old => ({ ...old, accentColor: e.target.value }))}
                    />
                    <code>{branding.accentColor}</code>
                  </div>
                </label>
                <div className="branding-preview">
                  <span className="workspace-avatar" style={{ background: branding.accentColor }}>{branding.shortName || "ME"}</span>
                  <div>
                    <strong>{branding.businessName || "Minha empresa"}</strong>
                    <p>Prévia da identidade visual</p>
                  </div>
                </div>
                <p className="muted-note">Esta prévia valida a experiência de personalização. Em produção, a identidade deve vir da configuração do tenant autenticado no servidor, nunca de dados locais controlados pelo navegador.</p>
              </div>

              <section className="backup-tools" aria-labelledby="backup-title">
                <div>
                  <h3 id="backup-title">Backup e restauração</h3>
                  <p>Exporte os registros demonstrativos para um arquivo JSON ou restaure um backup anterior neste navegador.</p>
                  <p className="muted-note">Importar substitui os dados locais atuais após confirmação. Isto não é backup do servidor e não envia dados para a nuvem.</p>
                </div>
                <div className="quick-actions">
                  <button className="secondary-button" onClick={exportWorkspaceBackup}>
                    <Archive size={15} /> Exportar backup completo
                  </button>
                  <label className="secondary-button backup-import-button">
                    Restaurar backup JSON
                    <input
                      type="file"
                      accept="application/json,.json"
                      aria-label="Selecionar backup JSON para restaurar"
                      onChange={event => {
                        const file = event.currentTarget.files?.[0];
                        event.currentTarget.value = "";
                        if (file) void importWorkspaceBackup(file);
                      }}
                    />
                  </label>
                </div>
              </section>

              <div className="settings-list">
                <div>
                  <div>
                    <strong>Módulos habilitados</strong>
                    <p>Configuração por plano e permissões do tenant</p>
                  </div>
                  <span className="booking-status waiting">Planejado</span>
                </div>
                <div>
                  <div>
                    <strong>Usuários e permissões</strong>
                    <p>Perfis e acesso por função, validados no servidor</p>
                  </div>
                  <span className="booking-status waiting">Necessário</span>
                </div>
                <div>
                  <div>
                    <strong>Domínio personalizado</strong>
                    <p>Resolução segura de domínio por tenant e validação de propriedade</p>
                  </div>
                  <span className="booking-status waiting">Planejado</span>
                </div>
              </div>
            </section>
          )}

          <footer className="footer">
            <span>© 2026 Kovian</span>
            <span><span className="footer-dot" /> Demo local · dados fictícios</span>
            <span>Feito para simplificar negócios <span className="footer-heart">♥</span></span>
          </footer>
        </div>
      </main>

      {/* CREATE MODAL */}
      {modal && (
        <div className="modal-backdrop" role="presentation" onMouseDown={e => { if (e.target === e.currentTarget) setModal(null); }}>
          <section className="modal-card" role="dialog" aria-modal="true" aria-labelledby="modal-title">
            <div className="modal-heading">
              <div>
                <h2 id="modal-title">
                  {modal === "customer" ? "Novo cliente" :
                   modal === "booking" ? "Novo agendamento" :
                   modal === "membership" ? "Novo contrato" :
                   modal === "service" ? "Novo serviço" :
                   modal === "groupSession" ? "Nova turma ou sessão em grupo" : "Novo lançamento"}
                </h2>
                <p>{t("As alterações desta demonstração ficam neste navegador.", "Demo changes stay in this browser.")}</p>
              </div>
              <button className="icon-button" aria-label="Fechar" onClick={() => setModal(null)}><X size={18} /></button>
            </div>

            <form onSubmit={saveForm}>
              {modal === "customer" && (
                <>
                  <label>
                    Nome completo
                    <input required autoFocus maxLength={120} value={form.name} onChange={e => setForm({ ...form, name: e.target.value })} placeholder="Nome do cliente" />
                  </label>
                  <label>
                    E-mail
                    <input type="email" maxLength={180} value={form.email} onChange={e => setForm({ ...form, email: e.target.value })} placeholder="cliente@email.com" />
                  </label>
                  <label>
                    Observações
                    <textarea rows={3} maxLength={1000} value={form.notes} onChange={e => setForm({ ...form, notes: e.target.value })} placeholder="Informações administrativas não sensíveis" />
                  </label>
                  <label>
                    País do cliente
                    <select value={form.countryCode} onChange={e => setForm({ ...form, countryCode: e.target.value })}>
                      <option value="BR">{t("Brasil (+55)", "Brazil (+55)")}</option>
                      <option value="PT">{t("Portugal (+351)", "Portugal (+351)")}</option>
                      <option value="US">{t("Estados Unidos (+1)", "United States (+1)")}</option>
                      <option value="CA">{t("Canadá (+1)", "Canada (+1)")}</option>
                      <option value="GB">{t("Reino Unido (+44)", "United Kingdom (+44)")}</option>
                      <option value="IE">{t("Irlanda (+353)", "Ireland (+353)")}</option>
                      <option value="ES">{t("Espanha (+34)", "Spain (+34)")}</option>
                      <option value="FR">{t("França (+33)", "France (+33)")}</option>
                      <option value="DE">{t("Alemanha (+49)", "Germany (+49)")}</option>
                      <option value="IT">{t("Itália (+39)", "Italy (+39)")}</option>
                      <option value="AR">{t("Argentina (+54)", "Argentina (+54)")}</option>
                      <option value="CL">{t("Chile (+56)", "Chile (+56)")}</option>
                      <option value="MX">{t("México (+52)", "Mexico (+52)")}</option>
                      <option value="AU">{t("Austrália (+61)", "Australia (+61)")}</option>
                      <option value="OTHER">{t("Outro país", "Other country")}</option>
                    </select>
                  </label>
                  <label>
                    Telefone
                    <input type="tel" autoComplete="tel" maxLength={40} value={form.phone} onChange={e => setForm({ ...form, phone: e.target.value })} placeholder={form.countryCode === "BR" ? "(00) 00000-0000" : "Código do país + número"} />
                  </label>
                </>
              )}

              {modal === "booking" && (
                <>
                  {customers.every(c => c.status === "Arquivado") ? (
                    <p className="empty-state">Cadastre um cliente ativo antes de criar um agendamento.</p>
                  ) : (
                    <label>
                      Cliente
                      <select required value={form.customer} onChange={e => setForm({ ...form, customer: e.target.value })}>
                        {customers.filter(c => c.status !== "Arquivado").map(c => <option key={c.id}>{c.name}</option>)}
                      </select>
                    </label>
                  )}
                  <label>
                    Serviço
                    <select required value={form.service} onChange={e => setForm({ ...form, service: e.target.value })}>
                      {services.filter(s => s.active !== false).map(s => <option key={s.id}>{s.name}</option>)}
                    </select>
                  </label>
                  <div className="form-row">
                    <label>
                      Data
                      <input required type="date" min={today()} value={form.date} onChange={e => setForm({ ...form, date: e.target.value })} />
                    </label>
                    <label>
                      Horário
                      <input required type="time" value={form.time} onChange={e => setForm({ ...form, time: e.target.value })} />
                    </label>
                  </div>
                </>
              )}

              {modal === "membership" && (
                <>
                  <label>
                    Cliente
                    <select required value={form.customer} onChange={e => setForm({ ...form, customer: e.target.value })}>
                      {customers.filter(c => c.status !== "Arquivado").map(c => <option key={c.id}>{c.name}</option>)}
                    </select>
                  </label>
                  <label>
                    Nome do plano
                    <input required autoFocus maxLength={120} value={form.planName} onChange={e => setForm({ ...form, planName: e.target.value })} placeholder="Ex.: Plano mensal" />
                  </label>
                  <div className="form-row">
                    <label>
                      Periodicidade
                      <select value={form.billingInterval} onChange={e => setForm({ ...form, billingInterval: e.target.value })}>
                        <option>Semanal</option>
                        <option>Mensal</option>
                        <option>Trimestral</option>
                        <option>Anual</option>
                      </select>
                    </label>
                    <label>
                      Valor contratado (R$)
                      <input required type="number" min="0" step="0.01" value={form.amount} onChange={e => setForm({ ...form, amount: e.target.value })} placeholder="0,00" />
                    </label>
                  </div>
                  <div className="form-row">
                    <label>
                      Início
                      <input required type="date" value={form.date} onChange={e => setForm({ ...form, date: e.target.value })} />
                    </label>
                    <label>
                      Fim (opcional)
                      <input type="date" min={form.date} value={form.endsOn} onChange={e => setForm({ ...form, endsOn: e.target.value })} />
                    </label>
                  </div>
                </>
              )}

              {modal === "service" && (
                <>
                  <label>
                    Nome do serviço
                    <input required autoFocus maxLength={180} value={form.serviceName} onChange={e => setForm({ ...form, serviceName: e.target.value })} placeholder="Ex.: Atendimento individual" />
                  </label>
                  <label>
                    Categoria
                    <input maxLength={80} value={form.serviceCategory} onChange={e => setForm({ ...form, serviceCategory: e.target.value })} placeholder="Ex.: Consultoria" />
                  </label>
                  <div className="form-row">
                    <label>
                      Duração (minutos)
                      <input required type="number" min="5" max="1440" step="5" value={form.serviceDuration} onChange={e => setForm({ ...form, serviceDuration: e.target.value })} />
                    </label>
                    <label>
                      Preço (R$)
                      <input required type="number" min="0" step="0.01" value={form.servicePrice} onChange={e => setForm({ ...form, servicePrice: e.target.value })} placeholder="0,00" />
                    </label>
                  </div>
                </>
              )}

              {modal === "entry" && (
                <>
                  <label>
                    Descrição
                    <input required autoFocus maxLength={140} value={form.description} onChange={e => setForm({ ...form, description: e.target.value })} placeholder="Ex.: pagamento de serviço" />
                  </label>
                  <div className="form-row">
                    <label>
                      Tipo
                      <select value={form.type} onChange={e => setForm({ ...form, type: e.target.value })}>
                        <option value="Receita">{t("Receita", "Income")}</option>
                        <option value="Despesa">{t("Despesa", "Expense")}</option>
                      </select>
                    </label>
                    <label>
                      Valor (R$)
                      <input required type="number" min="0.01" step="0.01" value={form.amount} onChange={e => setForm({ ...form, amount: e.target.value })} placeholder="0,00" />
                    </label>
                  </div>
                  <div className="form-row">
                    <label>
                      Data
                      <input required type="date" value={form.date} onChange={e => setForm({ ...form, date: e.target.value })} />
                    </label>
                    <label>
                      Status
                      <select value={form.status} onChange={e => setForm({ ...form, status: e.target.value })}>
                        <option value="Recebido">{t("Recebido", "Received")}</option>
                        <option value="Pendente">{t("Pendente", "Pending")}</option>
                      </select>
                    </label>
                  </div>
                </>
              )}

              {modal === "groupSession" && (
                <>
                  <label>
                    Título da turma ou sessão
                    <input required autoFocus maxLength={140} value={form.groupTitle} onChange={e => setForm({ ...form, groupTitle: e.target.value })} placeholder="Ex.: Turma Matinal de Treinamento" />
                  </label>
                  <label>
                    Capacidade máxima de vagas
                    <input required type="number" min="1" max="500" value={form.groupCapacity} onChange={e => setForm({ ...form, groupCapacity: e.target.value })} />
                  </label>
                  <div className="form-row">
                    <label>
                      Data da turma
                      <input required type="date" min={today()} value={form.groupDate} onChange={e => setForm({ ...form, groupDate: e.target.value })} />
                    </label>
                    <label>
                      Horário
                      <input required type="time" value={form.groupTime} onChange={e => setForm({ ...form, groupTime: e.target.value })} />
                    </label>
                  </div>
                </>
              )}

              <div className="modal-actions">
                <button type="button" className="secondary-button" onClick={() => setModal(null)}>Cancelar</button>
                <button type="submit" className="primary-button">
                  <Check size={16} /> {modal === "service" ? "Salvar serviço local" : "Salvar demonstração"}
                </button>
              </div>
            </form>
          </section>
        </div>
      )}

      {/* EDIT CUSTOMER MODAL */}
      {editingCustomer && (
        <div className="modal-backdrop" role="presentation" onMouseDown={e => { if (e.target === e.currentTarget) setEditingCustomer(null); }}>
          <section className="modal-card" role="dialog" aria-modal="true" aria-labelledby="edit-customer-title">
            <div className="modal-heading">
              <div>
                <h2 id="edit-customer-title">Editar dados do cliente</h2>
                <p>Modificação local para teste de formulário</p>
              </div>
              <button className="icon-button" aria-label="Fechar" onClick={() => setEditingCustomer(null)}><X size={18} /></button>
            </div>
            <form onSubmit={saveEditedCustomer}>
              <label>
                Nome do cliente
                <input
                  required
                  value={editingCustomer.name}
                  onChange={e => setEditingCustomer({ ...editingCustomer, name: e.target.value })}
                />
              </label>
              <label>
                E-mail
                <input
                  type="email"
                  value={editingCustomer.email}
                  onChange={e => setEditingCustomer({ ...editingCustomer, email: e.target.value })}
                />
              </label>
              <div className="form-row">
                <label>
                  País
                  <select
                    value={editingCustomer.countryCode}
                    onChange={e => setEditingCustomer({ ...editingCustomer, countryCode: e.target.value })}
                  >
                    <option value="BR">{t("Brasil (+55)", "Brazil (+55)")}</option>
                    <option value="PT">{t("Portugal (+351)", "Portugal (+351)")}</option>
                    <option value="US">{t("Estados Unidos (+1)", "United States (+1)")}</option>
                    <option value="OTHER">{t("Outro país", "Other country")}</option>
                  </select>
                </label>
                <label>
                  Telefone
                  <input
                    value={editingCustomer.phone}
                    onChange={e => setEditingCustomer({ ...editingCustomer, phone: e.target.value })}
                  />
                </label>
              </div>
              <label>
                Observações
                <textarea
                  rows={3}
                  maxLength={1000}
                  value={editingCustomer.notes ?? ""}
                  onChange={e => setEditingCustomer({ ...editingCustomer, notes: e.target.value })}
                  placeholder="Informações administrativas não sensíveis"
                />
              </label>
              <label>
                Status do cliente
                <select
                  value={editingCustomer.status}
                  onChange={e => setEditingCustomer({ ...editingCustomer, status: e.target.value as Customer["status"] })}
                >
                  <option value="Ativo">Ativo</option>
                  <option value="Lead">Lead</option>
                  <option value="Arquivado">Arquivado</option>
                </select>
              </label>
              <div className="modal-actions">
                <button type="button" className="secondary-button" onClick={() => setEditingCustomer(null)}>Cancelar</button>
                <button type="submit" className="primary-button"><Check size={16} /> Salvar alterações</button>
              </div>
            </form>
          </section>
        </div>
      )}

      {/* EDIT SERVICE MODAL */}
      {editingService && (
        <div className="modal-backdrop" role="presentation" onMouseDown={e => { if (e.target === e.currentTarget) setEditingService(null); }}>
          <section className="modal-card" role="dialog" aria-modal="true" aria-labelledby="edit-service-title">
            <div className="modal-heading">
              <div>
                <h2 id="edit-service-title">Editar serviço</h2>
                <p>Atualize preço, duração ou categoria</p>
              </div>
              <button className="icon-button" aria-label="Fechar" onClick={() => setEditingService(null)}><X size={18} /></button>
            </div>
            <form onSubmit={saveEditedService}>
              <label>
                Nome do serviço
                <input
                  required
                  value={editingService.name}
                  onChange={e => setEditingService({ ...editingService, name: e.target.value })}
                />
              </label>
              <label>
                Categoria
                <input
                  value={editingService.category}
                  onChange={e => setEditingService({ ...editingService, category: e.target.value })}
                />
              </label>
              <div className="form-row">
                <label>
                  Duração (minutos)
                  <input
                    required
                    type="number"
                    min="5"
                    max="1440"
                    step="5"
                    value={editingService.duration}
                    onChange={e => setEditingService({ ...editingService, duration: Number(e.target.value) })}
                  />
                </label>
                <label>
                  Preço (R$)
                  <input
                    required
                    type="number"
                    min="0"
                    step="0.01"
                    value={editingService.price}
                    onChange={e => setEditingService({ ...editingService, price: Number(e.target.value) })}
                  />
                </label>
              </div>
              <div className="modal-actions">
                <button type="button" className="secondary-button" onClick={() => setEditingService(null)}>Cancelar</button>
                <button type="submit" className="primary-button"><Check size={16} /> Salvar serviço</button>
              </div>
            </form>
          </section>
        </div>
      )}

      {/* EDIT / RESCHEDULE BOOKING MODAL */}
      {editingBooking && (
        <div className="modal-backdrop" role="presentation" onMouseDown={e => { if (e.target === e.currentTarget) setEditingBooking(null); }}>
          <section className="modal-card" role="dialog" aria-modal="true" aria-labelledby="edit-booking-title">
            <div className="modal-heading">
              <div>
                <h2 id="edit-booking-title">Remarcar / Editar agendamento</h2>
                <p>Alteração com validação imediata de conflitos</p>
              </div>
              <button className="icon-button" aria-label="Fechar" onClick={() => setEditingBooking(null)}><X size={18} /></button>
            </div>
            <form onSubmit={saveEditedBooking}>
              <label>
                Cliente
                <input disabled value={editingBooking.customer} style={{ background: "#f3f4f6" }} />
              </label>
              <label>
                Serviço
                <select
                  value={editingBooking.service}
                  onChange={e => setEditingBooking({ ...editingBooking, service: e.target.value })}
                >
                  {services.filter(s => s.active !== false).map(s => <option key={s.id}>{s.name}</option>)}
                </select>
              </label>
              <div className="form-row">
                <label>
                  Data
                  <input
                    required
                    type="date"
                    value={editingBooking.date}
                    onChange={e => setEditingBooking({ ...editingBooking, date: e.target.value })}
                  />
                </label>
                <label>
                  Horário
                  <input
                    required
                    type="time"
                    value={editingBooking.time}
                    onChange={e => setEditingBooking({ ...editingBooking, time: e.target.value })}
                  />
                </label>
              </div>
              <label>
                Status
                <select
                  value={editingBooking.status}
                  onChange={e => setEditingBooking({ ...editingBooking, status: e.target.value as Booking["status"] })}
                >
                  <option value="Confirmado">Confirmado</option>
                  <option value="Aguardando">Aguardando</option>
                  <option value="Concluído">Concluído</option>
                  <option value="Cancelado">Cancelado</option>
                  <option value="Ausente">Ausente / Falta</option>
                </select>
              </label>
              <div className="modal-actions">
                <button type="button" className="secondary-button" onClick={() => setEditingBooking(null)}>Cancelar</button>
                <button type="submit" className="primary-button"><Check size={16} /> Salvar agendamento</button>
              </div>
            </form>
          </section>
        </div>
      )}

      {/* CUSTOMER DETAIL DRAWER */}
      {customerDetail && (
        <div className="modal-backdrop" role="presentation" onMouseDown={e => { if (e.target === e.currentTarget) setCustomerDetail(null); }}>
          <section className="modal-card customer-detail-card" role="dialog" aria-modal="true" aria-labelledby="customer-detail-title">
            <div className="modal-heading">
              <div>
                <h2 id="customer-detail-title">{customerDetail.name}</h2>
                <p>Perfil e histórico integrado</p>
              </div>
              <button className="icon-button" aria-label="Fechar" onClick={() => setCustomerDetail(null)}><X size={18} /></button>
            </div>

            <div style={{ display: "grid", gap: "14px" }}>
              <div style={{ display: "grid", gridTemplateColumns: "repeat(2, 1fr)", gap: "10px", background: "#f8f9fc", padding: "12px", borderRadius: "10px" }}>
                <div>
                  <small style={{ color: "#6b7280", fontSize: "10px", display: "block" }}>E-mail</small>
                  <strong style={{ fontSize: "12px" }}>{customerDetail.email || "Não informado"}</strong>
                </div>
                <div>
                  <small style={{ color: "#6b7280", fontSize: "10px", display: "block" }}>Telefone</small>
                  <strong style={{ fontSize: "12px" }}>{customerDetail.countryCode} {customerDetail.phone || "Não informado"}</strong>
                </div>
                <div>
                  <small style={{ color: "#6b7280", fontSize: "10px", display: "block" }}>Status do relacionamento</small>
                  <span className={`booking-status ${customerDetail.status === "Ativo" ? "confirmed" : "waiting"}`} style={{ display: "inline-block", marginTop: "4px" }}>
                    {customerDetail.status}
                  </span>
                </div>
                <div>
                  <small style={{ color: "#6b7280", fontSize: "10px", display: "block" }}>Identificador local</small>
                  <strong style={{ fontSize: "12px" }}>#{customerDetail.id}</strong>
                </div>
              </div>

              {customerDetail.notes?.trim() && (
                <div style={{ background: "#f8f9fc", padding: "12px", borderRadius: "10px" }}>
                  <strong style={{ fontSize: "12px", display: "block", marginBottom: "6px" }}>Observações</strong>
                  <p style={{ fontSize: "12px", whiteSpace: "pre-wrap", margin: 0 }}>{customerDetail.notes}</p>
                </div>
              )}

              <div>
                <strong style={{ fontSize: "12px", display: "block", marginBottom: "8px" }}>Histórico de agendamentos</strong>
                <div style={{ maxHeight: "140px", overflowY: "auto", border: "1px solid #eceef3", borderRadius: "8px" }}>
                  {bookings.filter(b => b.customer === customerDetail.name).map(b => (
                    <div key={b.id} style={{ display: "flex", justifyContent: "space-between", alignItems: "center", padding: "8px 10px", borderBottom: "1px solid #f0f1f5", fontSize: "11px" }}>
                      <div>
                        <strong>{b.service}</strong>
                        <small style={{ display: "block", color: "#858b9b" }}>{new Date(b.date + "T12:00:00").toLocaleDateString(locale)} {t("às", "at")} {b.time}</small>
                      </div>
                      <span className={`booking-status ${b.status === "Confirmado" ? "confirmed" : "waiting"}`}>{localizedDemoValue(b.status)}</span>
                    </div>
                  ))}
                  {bookings.filter(b => b.customer === customerDetail.name).length === 0 && (
                    <p style={{ padding: "12px", textAlign: "center", fontSize: "11px", color: "#9ca3af", margin: 0 }}>Nenhum agendamento registrado para este cliente.</p>
                  )}
                </div>
              </div>

              <div>
                <strong style={{ fontSize: "12px", display: "block", marginBottom: "8px" }}>Contratos e planos ativos</strong>
                <div style={{ maxHeight: "120px", overflowY: "auto", border: "1px solid #eceef3", borderRadius: "8px" }}>
                  {memberships.filter(m => m.customer === customerDetail.name).map(m => (
                    <div key={m.id} style={{ display: "flex", justifyContent: "space-between", alignItems: "center", padding: "8px 10px", borderBottom: "1px solid #f0f1f5", fontSize: "11px" }}>
                      <div>
                        <strong>{m.plan}</strong>
                        <small style={{ display: "block", color: "#858b9b" }}>{m.interval} · {money(m.price)}</small>
                      </div>
                      <span className={`booking-status ${m.status === "Ativo" ? "confirmed" : "waiting"}`}>{localizedDemoValue(m.status)}</span>
                    </div>
                  ))}
                  {memberships.filter(m => m.customer === customerDetail.name).length === 0 && (
                    <p style={{ padding: "12px", textAlign: "center", fontSize: "11px", color: "#9ca3af", margin: 0 }}>Nenhum contrato associado a este cliente.</p>
                  )}
                </div>
              </div>

              <div className="modal-actions">
                <button type="button" className="secondary-button" onClick={() => { setEditingCustomer(customerDetail); setCustomerDetail(null); }}>
                  <Edit3 size={14} /> Editar dados
                </button>
                <button type="button" className="primary-button" onClick={() => setCustomerDetail(null)}>
                  Fechar
                </button>
              </div>
            </div>
          </section>
        </div>
      )}

      {csvImportOpen && (
        <CsvImportModal
          isOpen={csvImportOpen}
          onClose={() => setCsvImportOpen(false)}
          isDemo={true}
          existingCustomers={customers.filter(c => c.status !== "Arquivado").map(c => ({ fullName: c.name, email: c.email, phone: c.phone }))}
          onSuccess={(count, newItems) => {
            if (newItems && newItems.length > 0) {
              setCustomers(prev => {
                const nextId = prev.reduce((maxId, customer) => Math.max(maxId, customer.id), 0) + 1;
                const formatted: Customer[] = newItems.map((item, idx) => ({
                  id: nextId + idx,
                  name: item.fullName.trim(),
                  email: item.email?.trim() || "",
                  phone: item.phone?.trim() || "",
                  countryCode: "BR",
                  notes: item.notes?.trim() || "",
                  status: (item.status === "LEAD" ? "Lead" : item.status === "ARCHIVED" ? "Arquivado" : "Ativo") as Customer["status"],
                }));
                return [...prev, ...formatted];
              });
            }
            setNotice(language === "en" ? `${count} customers successfully imported!` : `${count} clientes importados com sucesso!`);
            setCsvImportOpen(false);
          }}
        />
      )}
    </div>
  );
}
