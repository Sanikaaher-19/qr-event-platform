import { useState } from "react";
import { NavLink } from "react-router-dom";
import BrandLogo from "./BrandLogo";

const navItems = [
  { to: "/dashboard", label: "Dashboard", icon: "dashboard", end: true },
  { to: "/dashboard/events", label: "Events", icon: "calendar" },
  { to: "/dashboard/attendees", label: "Attendees", icon: "users" },
  { to: "/dashboard/scanner", label: "Scanner", icon: "scan" },
  { to: "/dashboard/tickets", label: "Tickets", icon: "ticket" },
  { to: "/dashboard/reports", label: "Reports", icon: "chart" },
];

function Sidebar() {
  const [menuOpen, setMenuOpen] = useState(false);

  return (
    <aside className={`organizer-sidebar${menuOpen ? " organizer-sidebar-open" : ""}`} aria-label="Organizer navigation">
      <div className="organizer-mobile-header">
        <BrandLogo className="dashboard-brand-logo" />
        <button
          className="organizer-menu-toggle"
          type="button"
          aria-expanded={menuOpen}
          aria-controls="organizer-navigation"
          onClick={() => setMenuOpen((isOpen) => !isOpen)}
        >
          <span>{menuOpen ? "Close menu" : "Menu"}</span>
          <svg viewBox="0 0 24 24" aria-hidden="true">
            {menuOpen ? <path d="m6 6 12 12M18 6 6 18" /> : <path d="M4 7h16M4 12h16M4 17h16" />}
          </svg>
        </button>
      </div>
      <BrandLogo className="dashboard-brand-logo dashboard-desktop-brand" />
      <nav id="organizer-navigation">
        {navItems.map((item) => (
          <NavLink
            key={item.to}
            to={item.to}
            end={item.end}
            className={({ isActive }) => (isActive ? "dashboard-nav-active" : "")}
            onClick={() => setMenuOpen(false)}
          >
            <Icon name={item.icon} />
            <span>{item.label}</span>
          </NavLink>
        ))}
      </nav>
      <nav className="organizer-mobile-nav" aria-label="Mobile organizer navigation">
        {navItems.slice(0, 4).map((item) => (
          <NavLink
            key={item.to}
            to={item.to}
            end={item.end}
            className={({ isActive }) => (isActive ? "dashboard-nav-active" : "")}
            onClick={() => setMenuOpen(false)}
          >
            <Icon name={item.icon} />
            <span>{item.label === "Dashboard" ? "Home" : item.label}</span>
          </NavLink>
        ))}
        <button
          className={menuOpen ? "mobile-more-active" : ""}
          type="button"
          aria-expanded={menuOpen}
          aria-controls="organizer-more-menu"
          onClick={() => setMenuOpen((isOpen) => !isOpen)}
        >
          <MoreIcon />
          <span>More</span>
        </button>
        {menuOpen && (
          <div className="organizer-mobile-more-menu" id="organizer-more-menu">
            {navItems.slice(4).map((item) => (
              <NavLink key={item.to} to={item.to} onClick={() => setMenuOpen(false)}>
                <Icon name={item.icon} />
                <span>{item.label}</span>
              </NavLink>
            ))}
          </div>
        )}
      </nav>
    </aside>
  );
}

const Icon = ({ name }) => {
  const paths = {
    dashboard: <path d="M4 13h7V4H4v9Zm9 7h7V4h-7v16ZM4 20h7v-5H4v5Z" />,
    calendar: <path d="M7 2v3M17 2v3M4 9h16M6 5h12a2 2 0 0 1 2 2v11a2 2 0 0 1-2 2H6a2 2 0 0 1-2-2V7a2 2 0 0 1 2-2Z" />,
    users: <path d="M16 20v-2a4 4 0 0 0-4-4H7a4 4 0 0 0-4 4v2M9.5 10a4 4 0 1 0 0-8 4 4 0 0 0 0 8ZM21 20v-2a4 4 0 0 0-3-3.87M16 3.13a4 4 0 0 1 0 7.75" />,
    scan: <path d="M4 7V5a1 1 0 0 1 1-1h2M17 4h2a1 1 0 0 1 1 1v2M20 17v2a1 1 0 0 1-1 1h-2M7 20H5a1 1 0 0 1-1-1v-2M7 12h10" />,
    ticket: <path d="M3 9a3 3 0 0 0 0 6v3a1 1 0 0 0 1 1h16a1 1 0 0 0 1-1v-3a3 3 0 0 0 0-6V6a1 1 0 0 0-1-1H4a1 1 0 0 0-1 1v3ZM13 5v14" />,
    chart: <path d="M4 19V5M4 19h16M8 16V9M12 16V6M16 16v-4" />,
  };

  return (
    <svg className="dashboard-nav-icon" viewBox="0 0 24 24" aria-hidden="true">
      <g fill="none" stroke="currentColor" strokeLinecap="round" strokeLinejoin="round" strokeWidth="2">
        {paths[name]}
      </g>
    </svg>
  );
};

const MoreIcon = () => (
  <svg className="dashboard-nav-icon" viewBox="0 0 24 24" aria-hidden="true">
    <g fill="currentColor"><circle cx="5" cy="12" r="1.5" /><circle cx="12" cy="12" r="1.5" /><circle cx="19" cy="12" r="1.5" /></g>
  </svg>
);

export default Sidebar
