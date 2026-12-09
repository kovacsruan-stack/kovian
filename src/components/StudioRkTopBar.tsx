import React, { useEffect, useId, useRef, useState } from "react";
import {
  Search,
  Bell,
  Menu,
  CheckCircle2,
  AlertTriangle,
  Clock3,
  Calendar,
  X,
  Plus,
  ChevronDown,
  Sparkles,
  Command,
  LayoutDashboard,
  Users,
  Wallet,
  BrainCircuit,
  MessageSquare,
  ClipboardCheck,
  Apple,
  BarChart3,
  Settings,
  Activity,
} from "lucide-react";

export interface StudioNotification {
  id: string;
  title: string;
  desc: string;
  time: string;
}

export interface StudioRkTopBarProps {
  searchQuery: string;
  onSearchChange: (query: string) => void;
  onToggleMobileMenu?: () => void;
  isMobileMenuOpen?: boolean;
  canManage?: boolean;
  onSelectAction?: (actionKey: string) => void;
  pendingActionsCount?: number;
  notifications?: StudioNotification[];
  connectionStatus?: "online" | "offline" | "checking";
}

export const StudioRkTopBar: React.FC<StudioRkTopBarProps> = ({
  searchQuery,
  onSearchChange,
  onToggleMobileMenu,
  isMobileMenuOpen = false,
  canManage = false,
  onSelectAction,
  pendingActionsCount,
  notifications = [],
  connectionStatus = "online",
}) => {
  const [showNotifications, setShowNotifications] = useState(false);
  const [showActionMenu, setShowActionMenu] = useState(false);
  const notificationsId = useId();
  const actionMenuId = useId();
  const notificationsRef = useRef<HTMLDivElement>(null);
  const actionMenuRef = useRef<HTMLDivElement>(null);
  const notificationsTriggerRef = useRef<HTMLButtonElement>(null);
  const actionTriggerRef = useRef<HTMLButtonElement>(null);
  const searchInputRef = useRef<HTMLInputElement>(null);
  const [commandOpen, setCommandOpen] = useState(false);
  const [commandQuery, setCommandQuery] = useState("");
  const commandItems = [
    { key: "overview", label: "Visão geral", detail: "Central de operações", icon: LayoutDashboard, keywords: "início dashboard home" },
    { key: "student360", label: "Aluno 360°", detail: "Histórico e acompanhamento individual", icon: Users, keywords: "perfil evolução prontuário" },
    { key: "tracking", label: "Acompanhamento", detail: "Treinos, avaliações e evolução", icon: Activity, keywords: "progresso evolução físico" },
    { key: "customers", label: "Alunos", detail: "Cadastro e relacionamento", icon: Users, keywords: "clientes estudantes" },
    { key: "agenda", label: "Agenda", detail: "Atendimentos e horários", icon: Calendar, keywords: "calendário sessões" },
    { key: "finance", label: "Financeiro", detail: "Receitas e movimentações", icon: Wallet, keywords: "dinheiro pagamentos" },
    { key: "trainer", label: "KOVIAN AI", detail: "Treinador Ruan e inteligência", icon: BrainCircuit, keywords: "ia assistente treino" },
    { key: "messages", label: "Mensagens", detail: "Comunicação com alunos", icon: MessageSquare, keywords: "whatsapp comunicação" },
    { key: "assessments", label: "Avaliações", detail: "Avaliação física e evolução", icon: ClipboardCheck, keywords: "medidas avaliação" },
    { key: "nutrition", label: "Nutrição", detail: "Planejamento nutricional", icon: Apple, keywords: "alimentação dieta" },
    { key: "reports", label: "Relatórios", detail: "Indicadores e análises", icon: BarChart3, keywords: "dados métricas" },
    { key: "management", label: "Configurações", detail: "Equipe e administração", icon: Settings, keywords: "preferências gestão" },
  ];
  const filteredCommands = commandItems.filter((item) =>
    (canManage || item.key !== "management") &&
    `${item.label} ${item.detail} ${item.keywords}`.toLocaleLowerCase("pt-BR").includes(commandQuery.trim().toLocaleLowerCase("pt-BR")),
  );

  const openCommandPalette = () => {
    setCommandOpen(true);
    setCommandQuery("");
    setShowActionMenu(false);
    setShowNotifications(false);
  };

  useEffect(() => {
    if (!commandOpen) return;
    searchInputRef.current?.focus();
  }, [commandOpen]);

  useEffect(() => {
    const handleGlobalShortcut = (event: KeyboardEvent) => {
      if ((event.ctrlKey || event.metaKey) && event.key.toLowerCase() === "k") {
        event.preventDefault();
        setCommandOpen((open) => !open);
      }
      if (event.key === "Escape") setCommandOpen(false);
    };
    document.addEventListener("keydown", handleGlobalShortcut);
    return () => document.removeEventListener("keydown", handleGlobalShortcut);
  }, []);

  useEffect(() => {
    const handlePointerDown = (event: PointerEvent) => {
      const target = event.target;
      if (!(target instanceof Node)) return;

      if (!notificationsRef.current?.contains(target)) {
        setShowNotifications(false);
      }

      if (!actionMenuRef.current?.contains(target)) {
        setShowActionMenu(false);
      }
    };

    const handleKeyDown = (event: KeyboardEvent) => {
      if (event.key !== "Escape") return;

      if (showActionMenu) {
        setShowActionMenu(false);
        actionTriggerRef.current?.focus();
      }

      if (showNotifications) {
        setShowNotifications(false);
        notificationsTriggerRef.current?.focus();
      }
    };

    document.addEventListener("pointerdown", handlePointerDown);
    document.addEventListener("keydown", handleKeyDown);

    return () => {
      document.removeEventListener("pointerdown", handlePointerDown);
      document.removeEventListener("keydown", handleKeyDown);
    };
  }, [showActionMenu, showNotifications]);

  const effectiveCount = pendingActionsCount ?? notifications.length;

  const quickActions = [
    { key: "presencial", label: "Novo atendimento presencial", icon: "🏋️" },
    { key: "online", label: "Nova consultoria online", icon: "📹" },
    { key: "funcional_adulto", label: "Nova sessão de funcional adulto", icon: "💪" },
    { key: "funcional_kids", label: "Nova sessão de funcional infantil", icon: "👶" },
    { key: "avaliacao", label: "Nova avaliação física", icon: "📋" },
    { key: "retorno", label: "Retorno de consultoria", icon: "🔄" },
  ];

  const handleAction = (key: string) => {
    setShowActionMenu(false);
    if (onSelectAction) onSelectAction(key);
  };

  return (
    <header className="studio-topbar" role="banner">
      <div className="studio-topbar-left">
        {onToggleMobileMenu && (
          <button
            type="button"
            className="studio-mobile-toggle"
            onClick={onToggleMobileMenu}
            aria-label={isMobileMenuOpen ? "Fechar menu lateral" : "Abrir menu lateral"}
            aria-expanded={isMobileMenuOpen}
            aria-controls="studio-rk-sidebar"
          >
            <Menu size={20} />
          </button>
        )}

        <div className="studio-search-bar" role="search">
          <Search size={17} className="studio-search-icon" aria-hidden="true" />
          <input
            type="search"
            className="studio-search-input"
            placeholder="Buscar aluno, treino ou funcionalidade…"
            value={searchQuery}
            onChange={(e) => onSearchChange(e.target.value)}
            aria-label="Buscar aluno, treino ou funcionalidade"
          />
          <button type="button" className="studio-command-trigger" onClick={openCommandPalette} aria-label="Abrir comandos do KOVIAN">
            <Command size={13} aria-hidden="true" /><span>Comandos</span><kbd>Ctrl K</kbd>
          </button>
          {searchQuery && (
            <button
              type="button"
              className="studio-search-clear"
              onClick={() => onSearchChange("")}
              aria-label="Limpar busca"
            >
              <X size={14} />
            </button>
          )}
        </div>
      </div>

      <div className="studio-topbar-right">
        {/* Status Online / Offline */}
        <div
          className={`studio-status-pill ${connectionStatus === "offline" ? "is-offline" : ""} ${connectionStatus === "checking" ? "is-checking" : ""}`}
          title={
            connectionStatus === "offline"
              ? "Backend indisponível. Verifique a conexão com o servidor."
              : connectionStatus === "checking"
                ? "Verificando a disponibilidade do backend."
                : "Backend respondeu à última verificação de saúde."
          }
          role="status"
          aria-live="polite"
          aria-label={`Status do backend: ${connectionStatus === "online" ? "online" : connectionStatus === "offline" ? "offline" : "verificando"}`}
        >
          <span className="studio-status-dot" aria-hidden="true" />
          <span className="studio-status-text">
            {connectionStatus === "offline" ? "Offline" : connectionStatus === "checking" ? "Verificando…" : "Online"}
          </span>
        </div>

        {/* Central de Notificações */}
        <div className="studio-notifications-wrap" ref={notificationsRef}>
          <button
            type="button"
            className="studio-icon-button"
            ref={notificationsTriggerRef}
            onClick={() => {
              setShowNotifications((value) => !value);
              setShowActionMenu(false);
            }}
            aria-label={`Notificações: ${effectiveCount} pendentes`}
            aria-controls={notificationsId}
            aria-haspopup="true"
            aria-expanded={showNotifications}
          >
            <Bell size={18} />
            {effectiveCount > 0 && (
              <span className="studio-notification-badge" aria-hidden="true">{effectiveCount > 99 ? "99+" : effectiveCount}</span>
            )}
          </button>

          {showNotifications && (
            <div id={notificationsId} className="studio-notifications-dropdown" role="region" aria-label="Notificações operacionais">
              <div className="studio-dropdown-header">
                <strong>Notificações do Studio RK</strong>
                <span>{notifications.length} avisos</span>
              </div>
              {notifications.length === 0 ? (
                <div style={{ padding: "1rem", textAlign: "center", color: "var(--text-muted, #888)", fontSize: "0.85rem" }}>
                  Nenhuma notificação pendente no momento.
                </div>
              ) : (
                <ul className="studio-notification-list">
                  {notifications.map((n) => (
                    <li key={n.id} className="studio-notification-item">
                      <div className="studio-notification-title">{n.title}</div>
                      <p className="studio-notification-desc">{n.desc}</p>
                      <small className="studio-notification-time">{n.time}</small>
                    </li>
                  ))}
                </ul>
              )}
            </div>
          )}
        </div>

        {/* Botão Novo Atendimento */}
        <div className="studio-action-wrap" ref={actionMenuRef}>
          <button
            type="button"
            className="studio-primary-action-btn"
            ref={actionTriggerRef}
            onClick={() => {
              setShowActionMenu((value) => !value);
              setShowNotifications(false);
            }}
            aria-controls={actionMenuId}
            aria-haspopup="menu"
            aria-expanded={showActionMenu}
          >
            <Plus size={16} />
            <span>Novo Atendimento</span>
            <ChevronDown size={14} />
          </button>

          {showActionMenu && (
            <div id={actionMenuId} className="studio-action-dropdown" role="menu" aria-label="Ações rápidas">
              {quickActions.map((action) => (
                <button
                  key={action.key}
                  type="button"
                  className="studio-action-item"
                  role="menuitem"
                  onClick={() => handleAction(action.key)}
                >
                  <span className="studio-action-emoji">{action.icon}</span>
                  <span>{action.label}</span>
                </button>
              ))}
            </div>
          )}
        </div>
      </div>
      {commandOpen && (
        <div className="kovian-command-backdrop" onMouseDown={(event) => { if (event.target === event.currentTarget) setCommandOpen(false); }}>
          <section className="kovian-command-dialog" role="dialog" aria-modal="true" aria-labelledby="kovian-command-title">
            <div className="kovian-command-heading"><div><span className="kovian-command-eyebrow">KOVIAN 2.0</span><h2 id="kovian-command-title">O que você deseja fazer?</h2></div><button type="button" className="studio-icon-button" onClick={() => setCommandOpen(false)} aria-label="Fechar comandos"><X size={18} /></button></div>
            <label className="kovian-command-search"><Search size={18} aria-hidden="true" /><input ref={searchInputRef} value={commandQuery} onChange={(event) => setCommandQuery(event.target.value)} placeholder="Buscar módulos e ações..." aria-label="Buscar comandos" /></label>
            <div className="kovian-command-results" role="listbox" aria-label="Módulos disponíveis">
              {filteredCommands.length ? filteredCommands.map((item) => {
                const Icon = item.icon;
                return <button type="button" role="option" aria-selected="false" className="kovian-command-item" key={item.key} onClick={() => { setCommandOpen(false); onSelectAction?.(item.key); }}><span className="kovian-command-icon"><Icon size={18} /></span><span className="kovian-command-copy"><strong>{item.label}</strong><small>{item.detail}</small></span><ChevronDown className="kovian-command-arrow" size={15} /></button>;
              }) : <p className="kovian-command-empty">Nenhum módulo encontrado. Tente outro termo.</p>}
            </div>
            <footer className="kovian-command-footer"><span>Navegue pelos módulos sem perder o contexto.</span><kbd>ESC</kbd><span>para fechar</span></footer>
          </section>
        </div>
      )}
    </header>
  );
};
