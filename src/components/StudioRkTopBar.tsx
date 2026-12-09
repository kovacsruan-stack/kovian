import React, { useState } from "react";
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
  onSelectAction?: (actionKey: string) => void;
  pendingActionsCount?: number;
  notifications?: StudioNotification[];
  connectionStatus?: "online" | "offline" | "checking";
}

export const StudioRkTopBar: React.FC<StudioRkTopBarProps> = ({
  searchQuery,
  onSearchChange,
  onToggleMobileMenu,
  onSelectAction,
  pendingActionsCount,
  notifications = [],
  connectionStatus = "online",
}) => {
  const [showNotifications, setShowNotifications] = useState(false);
  const [showActionMenu, setShowActionMenu] = useState(false);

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
            aria-label="Abrir menu lateral"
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
          className={`studio-status-pill ${connectionStatus === "offline" ? "is-offline" : ""}`}
          title={
            connectionStatus === "offline"
              ? "Backend local desconectado ou indisponível"
              : "Conexão ativa com o banco local e proteção offline-first"
          }
        >
          <span className="studio-status-dot" aria-hidden="true" />
          <span className="studio-status-text">
            {connectionStatus === "offline" ? "Offline" : "Online"}
          </span>
        </div>

        {/* Central de Notificações */}
        <div className="studio-notifications-wrap">
          <button
            type="button"
            className="studio-icon-button"
            onClick={() => setShowNotifications((v) => !v)}
            aria-label={`Notificações: ${effectiveCount} pendentes`}
            aria-expanded={showNotifications}
          >
            <Bell size={18} />
            {effectiveCount > 0 && (
              <span className="studio-notification-badge">{effectiveCount}</span>
            )}
          </button>

          {showNotifications && (
            <div className="studio-notifications-dropdown" role="region" aria-label="Notificações operacionais">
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
        <div className="studio-action-wrap">
          <button
            type="button"
            className="studio-primary-action-btn"
            onClick={() => setShowActionMenu((v) => !v)}
            aria-expanded={showActionMenu}
          >
            <Plus size={16} />
            <span>Novo Atendimento</span>
            <ChevronDown size={14} />
          </button>

          {showActionMenu && (
            <div className="studio-action-dropdown" role="menu">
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
    </header>
  );
};
