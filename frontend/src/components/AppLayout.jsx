import { useState } from "react";
import { NavLink, Outlet } from "react-router-dom";
import {
  LuCalendarDays, LuChartColumn, LuCheck, LuChevronDown, LuClipboardList, LuClock, LuInbox, LuLayoutDashboard, LuLogOut, LuUsers,
} from "react-icons/lu";
import AuthService from "../auth/authService";
import PendingCount from "./PendingCount";

const ADMIN_LINKS = [
  { to: "/admin", end: true, icon: <LuLayoutDashboard aria-hidden="true" />, label: "Overview" },
  { to: "/admin/attendance", icon: <LuClipboardList aria-hidden="true" />, label: "Attendance" },
  { to: "/admin/requests", icon: <LuInbox aria-hidden="true" />, label: "Requests", extra: <PendingCount /> },
  { to: "/admin/report", icon: <LuChartColumn aria-hidden="true" />, label: "Monthly report" },
  { to: "/admin/employees", icon: <LuUsers aria-hidden="true" />, label: "Employees" },
];
const EMPLOYEE_LINKS = [
  { to: "/dashboard", icon: <LuClock aria-hidden="true" />, label: "Today" },
  { to: "/history", icon: <LuCalendarDays aria-hidden="true" />, label: "My attendance" },
  { to: "/requests", icon: <LuInbox aria-hidden="true" />, label: "My requests" },
];

const AppLayout = ({ keycloak }) => {
  const [menuOpen, setMenuOpen] = useState(false);
  const links = [
    ...(AuthService.isAdmin(keycloak) ? ADMIN_LINKS : []),
    ...(AuthService.isUser(keycloak) ? EMPLOYEE_LINKS : []),
  ];
  const { name, email } = keycloak.tokenParsed;
  const displayName = name || email;

  return (
    <div className="app">
      <aside className="sidebar">
        <div className="logo">
          <span className="logo-mark"><LuCheck aria-hidden="true" /></span>
          Attendance
        </div>
        <nav aria-label="Main">
          {links.map(({ to, end, icon, label, extra }) => (
            <NavLink key={to} to={to} end={end}>
              {icon}
              {label}
              {extra}
            </NavLink>
          ))}
        </nav>
      </aside>

      <div className="content">
        <header className="topbar">
          <div
            className="profile"
            onBlur={(e) => !e.currentTarget.contains(e.relatedTarget) && setMenuOpen(false)}
            onKeyDown={(e) => e.key === "Escape" && setMenuOpen(false)}
          >
            <button
              type="button"
              className="profile-button"
              aria-expanded={menuOpen}
              onClick={() => setMenuOpen(!menuOpen)}
            >
              <span className="avatar" aria-hidden="true">{displayName?.charAt(0).toUpperCase()}</span>
              <span className="profile-name">{displayName}</span>
              <LuChevronDown aria-hidden="true" />
            </button>
            {menuOpen && (
              <div className="profile-menu" tabIndex={-1}>
                <p>{email}</p>
                <button type="button" onClick={() => AuthService.logout(keycloak)}>
                  <LuLogOut aria-hidden="true" />
                  Log out
                </button>
              </div>
            )}
          </div>
        </header>
        <main>
          <Outlet />
        </main>
      </div>
    </div>
  );
};

export default AppLayout;
