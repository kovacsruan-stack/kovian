import React from "react";
import {
  LayoutDashboard,
  Users,
  CalendarDays,
  Dumbbell,
  ClipboardCheck,
  UtensilsCrossed,
  Wallet,
  BarChart3,
  MessageSquare,
  Settings,
  LogOut,
  X,
  Shield,
} from "lucide-react";

export type StudioNavArea =
  | "overview"
  | "customers"
  | "agenda"
  | "trainer"
  | "assessments"
  | "nutrition"
  | "finance"
  | "reports"
  | "messages"
  | "management";

export interface StudioRkSidebarProps {
  activeArea: StudioNavArea;
  onSelectArea: (area: StudioNavArea) => void;
  userName?: string;
  userRole?: string;
  onSignOut: () => void;
  unreadMessagesCount?: number;
  isMobileOpen?: boolean;
  onCloseMobile?: () => void;
}

export const StudioRkSidebar: React.FC<StudioRkSidebarProps> = ({
  activeArea,
  onSelectArea,
  userName = "Ruan Kruger",
  userRole = "Treinador",
  onSignOut,
  unreadMessagesCount = 3,
  isMobileOpen = false,
  onCloseMobile,
}) => {
  const navItems: Array<{
    area: StudioNavArea;
    label: string;
    icon: React.ReactNode;
    badge?: number;
  }> = [
    { area: "overview", label: "Início", icon: <LayoutDashboard size={19} /> },
    { area: "customers", label: "Alunos", icon: <Users size={19} /> },
    { area: "agenda", label: "Agenda", icon: <CalendarDays size={19} /> },
    { area: "trainer", label: "Treinos", icon: <Dumbbell size={19} /> },
    { area: "assessments", label: "Avaliações", icon: <ClipboardCheck size={19} /> },
    { area: "nutrition", label: "Nutrição", icon: <UtensilsCrossed size={19} /> },
    { area: "finance", label: "Financeiro", icon: <Wallet size={19} /> },
    { area: "reports", label: "Relatórios", icon: <BarChart3 size={19} /> },
    {
      area: "messages",
      label: "Mensagens",
      icon: <MessageSquare size={19} />,
      badge: unreadMessagesCount > 0 ? unreadMessagesCount : undefined,
    },
    { area: "management", label: "Configurações", icon: <Settings size={19} /> },
  ];

  const handleSelect = (area: StudioNavArea) => {
    onSelectArea(area);
    if (onCloseMobile) {
      onCloseMobile();
    }
  };

  return (
    <>
      {isMobileOpen && (
        <div
          className="studio-sidebar-backdrop"
          onClick={onCloseMobile}
          aria-hidden="true"
        />
      )}
      <aside
        className={`studio-sidebar ${isMobileOpen ? "is-mobile-open" : ""}`}
        aria-label="Menu principal do Studio RK"
      >
        <div className="studio-sidebar-header">
          <div className="studio-brand">
            <div className="studio-brand-mark" aria-hidden="true">
              <span className="studio-brand-k">K</span>
            </div>
            <div className="studio-brand-text">
              <strong className="studio-brand-name">KOVIAN</strong>
              <small className="studio-brand-sub">Studio RK</small>
            </div>
          </div>
          {isMobileOpen && (
            <button
              type="button"
              className="studio-sidebar-close"
              onClick={onCloseMobile}
              aria-label="Fechar menu"
            >
              <X size={20} />
            </button>
          )}
        </div>

        <nav className="studio-nav" aria-label="Navegação principal">
          <ul className="studio-nav-list">
            {navItems.map((item) => {
              const isActive = activeArea === item.area;
              return (
                <li key={item.area} className="studio-nav-item">
                  <button
                    type="button"
                    className={`studio-nav-link ${isActive ? "is-active" : ""}`}
                    data-nav-area={item.area}
                    aria-current={isActive ? "page" : undefined}
                    aria-pressed={item.area === "management" ? isActive : undefined}
                    onClick={() => handleSelect(item.area)}
                  >
                    <span className="studio-nav-icon">{item.icon}</span>
                    <span className="studio-nav-label">{item.label}</span>
                    {item.badge !== undefined && (
                      <span className="studio-nav-badge" aria-label={`${item.badge} não lidas`}>
                        {item.badge}
                      </span>
                    )}
                  </button>
                </li>
              );
            })}
          </ul>
        </nav>

        <div className="studio-sidebar-footer">
          <div className="studio-user-card">
            <div className="studio-user-avatar" aria-hidden="true">
              <span>{userName.slice(0, 2).toUpperCase()}</span>
            </div>
            <div className="studio-user-info">
              <strong className="studio-user-name">{userName}</strong>
              <small className="studio-user-role">{userRole}</small>
            </div>
          </div>

          <button
            type="button"
            className="studio-logout-button"
            onClick={onSignOut}
            aria-label="Sair do sistema"
          >
            <LogOut size={18} />
            <span>Sair</span>
          </button>
        </div>
      </aside>
    </>
  );
};
