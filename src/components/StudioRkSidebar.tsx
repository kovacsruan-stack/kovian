import React from "react";
import {
  LayoutDashboard,
  Users,
  CalendarDays,
  Dumbbell,
  Wallet,
  BarChart3,
  MessageSquare,
  Settings,
  LogOut,
  X,
} from "lucide-react";

export type StudioNavArea =
  | "overview"
  | "customers"
  | "agenda"
  | "tracking"
  | "finance"
  | "messages"
  | "reports"
  | "management"
  | "student360"
  | "trainer"
  | "assessments"
  | "nutrition"
  | "services"
  | "plans";

export interface StudioRkSidebarProps {
  activeArea: StudioNavArea;
  onSelectArea: (area: StudioNavArea) => void;
  userName?: string;
  userRole?: string;
  canManage?: boolean;
  onSignOut: () => void;
  unreadMessagesCount?: number;
  isMobileOpen?: boolean;
  onCloseMobile?: () => void;
}

export const StudioRkSidebar: React.FC<StudioRkSidebarProps> = ({
  activeArea,
  onSelectArea,
  userName = "Studio RK",
  userRole = "Equipe",
  canManage = false,
  onSignOut,
  unreadMessagesCount = 0,
  isMobileOpen = false,
  onCloseMobile,
}) => {
  React.useEffect(() => {
    if (!isMobileOpen || !onCloseMobile) return;

    const handleKeyDown = (event: KeyboardEvent) => {
      if (event.key === "Escape") {
        event.preventDefault();
        onCloseMobile();
      }
    };

    document.addEventListener("keydown", handleKeyDown);
    return () => document.removeEventListener("keydown", handleKeyDown);
  }, [isMobileOpen, onCloseMobile]);

  const navItems: Array<{
    area: StudioNavArea;
    label: string;
    icon: React.ReactNode;
    badge?: number;
    matchAreas?: StudioNavArea[];
  }> = [
    { area: "overview", label: "Início", icon: <LayoutDashboard size={19} /> },
    { area: "customers", label: "Alunos", icon: <Users size={19} />, matchAreas: ["customers", "student360"] },
    { area: "agenda", label: "Agenda & Presença", icon: <CalendarDays size={19} /> },
    {
      area: "tracking",
      label: "Acompanhamento",
      icon: <Dumbbell size={19} />,
      matchAreas: ["tracking", "trainer", "nutrition", "assessments"],
    },
    { area: "finance", label: "Financeiro", icon: <Wallet size={19} /> },
    {
      area: "messages",
      label: "Comunicação",
      icon: <MessageSquare size={19} />,
      badge: unreadMessagesCount > 0 ? unreadMessagesCount : undefined,
    },
    { area: "reports", label: "Relatórios", icon: <BarChart3 size={19} /> },
    {
      area: "management",
      label: "Administração",
      icon: <Settings size={19} />,
      matchAreas: ["management", "services", "plans"],
    },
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
        id="studio-rk-sidebar"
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
            {navItems.filter((item) => canManage || item.area !== "management").map((item) => {
              const isActive =
                activeArea === item.area ||
                (item.matchAreas ? item.matchAreas.includes(activeArea) : false);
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
                      <span className="studio-nav-badge" aria-label={`${item.badge} mensagens não lidas`} title={`${item.badge} mensagens não lidas`}>
                        {item.badge > 99 ? "99+" : item.badge}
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

