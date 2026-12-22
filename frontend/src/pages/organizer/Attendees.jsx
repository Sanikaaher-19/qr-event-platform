import { useEffect, useMemo, useState } from "react";
import { Link } from "react-router-dom";
import Sidebar from "../../components/layout/Sidebar";
import { eventService } from "../../services/eventService";
import { analyticsService } from "../../services/analyticsService";
import { sortRecentAttendees } from "../../utils/sortOrganizerData";

const PAGE_SIZE = 8;
const statusFilters = [
    { label: "All", value: "ALL" },
    { label: "Confirmed", value: "CONFIRMED" },
    { label: "Checked in", value: "CHECKED_IN" },
    { label: "Pending", value: "PENDING" },
    { label: "Cancelled", value: "CANCELLED" },
];

const unwrapList = (response) =>
    Array.isArray(response) ? response : Array.isArray(response?.data) ? response.data : [];

const registrationStatus = (attendee) => String(attendee.status || "").toUpperCase();

const attendeeStatus = (attendee) => {
    const status = registrationStatus(attendee);
    if (status === "CANCELLED") return "CANCELLED";
    if (status === "PENDING") return "PENDING";
    if (attendee.checkedInCount > 0) return "CHECKED_IN";
    return status || "CONFIRMED";
};

const formatDate = (value, options = { day: "2-digit", month: "short", year: "numeric" }) => {
    if (!value) return "-";
    const date = new Date(value);
    return Number.isNaN(date.getTime()) ? "-" : new Intl.DateTimeFormat("en-IN", options).format(date);
};

const safeCsvCell = (value) => {
    const text = String(value ?? "");
    const safeText = /^[\s]*[=+@-]/.test(text) ? `'${text}` : text;
    return `"${safeText.replaceAll('"', '""')}"`;
};

const Attendees = () => {
    const [attendees, setAttendees] = useState([]);
    const [search, setSearch] = useState("");
    const [eventFilter, setEventFilter] = useState("ALL");
    const [statusFilter, setStatusFilter] = useState("ALL");
    const [registeredFrom, setRegisteredFrom] = useState("");
    const [registeredTo, setRegisteredTo] = useState("");
    const [page, setPage] = useState(1);
    const [loading, setLoading] = useState(true);
    const [error, setError] = useState("");
    const [copiedEmail, setCopiedEmail] = useState("");
    const [checkInDataAvailable, setCheckInDataAvailable] = useState(true);

    useEffect(() => {
        const loadAttendees = async () => {
            try {
                const [registrationResponse, ticketResult] = await Promise.all([
                    eventService.registrations(),
                    analyticsService.tickets()
                        .then((response) => ({ available: true, tickets: unwrapList(response) }))
                        .catch(() => ({ available: false, tickets: [] })),
                ]);
                const registrations = unwrapList(registrationResponse);
                const ticketsByRegistration = new Map();

                ticketResult.tickets.forEach((ticket) => {
                    if (!ticket.registrationId) return;
                    const relatedTickets = ticketsByRegistration.get(ticket.registrationId) || [];
                    relatedTickets.push(ticket);
                    ticketsByRegistration.set(ticket.registrationId, relatedTickets);
                });

                setAttendees(registrations.map((registration) => {
                    const tickets = ticketsByRegistration.get(registration.id) || [];
                    return {
                        ...registration,
                        tickets,
                        checkedInCount: tickets.filter((ticket) => ticket.checkedIn || ticket.status === "USED").length,
                        ticketCount: Math.max(Number(registration.ticketQuantity || 0), tickets.length),
                    };
                }));
                setCheckInDataAvailable(ticketResult.available);
            } catch {
                setError("Attendees could not be loaded.");
            } finally {
                setLoading(false);
            }
        };

        loadAttendees();
    }, []);

    const events = useMemo(() => {
        const eventsById = new Map();
        attendees.forEach((attendee) => {
            if (attendee.eventId && !eventsById.has(attendee.eventId)) {
                eventsById.set(attendee.eventId, attendee.eventName || "Event");
            }
        });
        return [...eventsById.entries()].map(([id, name]) => ({ id, name }));
    }, [attendees]);

    const matchingAttendees = useMemo(() => {
        const query = search.trim().toLowerCase();
        const filtered = attendees.filter((attendee) => {
            const status = attendeeStatus(attendee);
            const registeredDate = String(attendee.registeredAt || "").slice(0, 10);
            const matchesSearch = !query || [
                attendee.name,
                attendee.email,
                attendee.phone,
                attendee.eventName,
                ...attendee.tickets.map((ticket) => ticket.ticketNumber),
            ].some((value) => String(value || "").toLowerCase().includes(query));

            return matchesSearch &&
                (eventFilter === "ALL" || attendee.eventId === eventFilter) &&
                (statusFilter === "ALL" || status === statusFilter || (statusFilter === "CONFIRMED" && registrationStatus(attendee) === "CONFIRMED")) &&
                (!registeredFrom || (registeredDate && registeredDate >= registeredFrom)) &&
                (!registeredTo || (registeredDate && registeredDate <= registeredTo));
        });

        return sortRecentAttendees(filtered);
    }, [attendees, eventFilter, registeredFrom, registeredTo, search, statusFilter]);

    const totalPages = Math.max(1, Math.ceil(matchingAttendees.length / PAGE_SIZE));
    const visibleAttendees = matchingAttendees.slice((page - 1) * PAGE_SIZE, page * PAGE_SIZE);
    const statusCounts = useMemo(() => ({
        ALL: attendees.length,
        CONFIRMED: attendees.filter((attendee) => registrationStatus(attendee) === "CONFIRMED").length,
        CHECKED_IN: checkInDataAvailable ? attendees.filter((attendee) => attendee.checkedInCount > 0).length : null,
        PENDING: attendees.filter((attendee) => registrationStatus(attendee) === "PENDING").length,
        CANCELLED: attendees.filter((attendee) => registrationStatus(attendee) === "CANCELLED").length,
    }), [attendees, checkInDataAvailable]);

    const resetPage = () => setPage(1);

    const exportCsv = () => {
        const headers = ["Attendee", "Email", "Phone", "Event", "Tickets", "Registered", "Status", "Checked in"];
        const rows = matchingAttendees.slice(0, 5000).map((attendee) => [
            attendee.name,
            attendee.email,
            attendee.phone,
            attendee.eventName,
            attendee.ticketCount || "",
            attendee.registeredAt,
            attendeeStatus(attendee),
            `${attendee.checkedInCount}/${attendee.ticketCount}`,
        ]);
        const csv = [headers, ...rows].map((row) => row.map(safeCsvCell).join(",")).join("\r\n");
        const url = URL.createObjectURL(new Blob(["\uFEFF", csv], { type: "text/csv;charset=utf-8" }));
        const link = document.createElement("a");
        link.href = url;
        link.download = "eventflow-attendees.csv";
        link.click();
        window.setTimeout(() => URL.revokeObjectURL(url), 1000);
    };

    const copyEmail = async (email) => {
        try {
            await navigator.clipboard.writeText(email);
            setCopiedEmail(email);
            window.setTimeout(() => setCopiedEmail(""), 1600);
        } catch {
            setError("Email address could not be copied.");
        }
    };

    const setFilterStatus = (value) => {
        setStatusFilter(value);
        resetPage();
    };

    return (
        <main className="organizer-dashboard standalone-dashboard-page">
            <Sidebar />
            <section className="dashboard-content attendee-management-content">
                <header className="attendee-page-heading">
                    <div>
                        <p className="dashboard-kicker">Organizer workspace</p>
                        <h1>Attendees</h1>
                        <p>View and manage registrations for your events.</p>
                    </div>
                    <Link className="dashboard-create-button" to="/dashboard/events/new">+ Create Event</Link>
                </header>

                {error && <div className="error-message" role="alert">{error}</div>}

                <section className="attendee-management-panel" aria-label="Attendee registrations">
                    <div className="attendee-filter-toolbar">
                        <label className="attendee-search-box">
                            <SearchIcon />
                            <input
                                value={search}
                                onChange={(event) => { setSearch(event.target.value); resetPage(); }}
                                placeholder="Search by name, email or ticket..."
                                aria-label="Search attendees by name, email or ticket"
                            />
                        </label>
                        <label className="attendee-select-wrap">
                            <span className="sr-only">Filter by event</span>
                            <select value={eventFilter} onChange={(event) => { setEventFilter(event.target.value); resetPage(); }}>
                                <option value="ALL">All events</option>
                                {events.map((item) => <option value={item.id} key={item.id}>{item.name}</option>)}
                            </select>
                        </label>
                        <label className="attendee-select-wrap attendee-status-select">
                            <span className="sr-only">Filter by status</span>
                            <select value={statusFilter} onChange={(event) => setFilterStatus(event.target.value)}>
                                {statusFilters.map((filter) => <option value={filter.value} key={filter.value}>{filter.label}</option>)}
                            </select>
                        </label>
                        <div className="attendee-date-filter">
                            <label><span className="sr-only">Registered from</span><input type="date" value={registeredFrom} max={registeredTo || undefined} onChange={(event) => { setRegisteredFrom(event.target.value); resetPage(); }} /></label>
                            <span aria-hidden="true">to</span>
                            <label><span className="sr-only">Registered to</span><input type="date" value={registeredTo} min={registeredFrom || undefined} onChange={(event) => { setRegisteredTo(event.target.value); resetPage(); }} /></label>
                        </div>
                        <button className="attendee-export-button" type="button" onClick={exportCsv} disabled={loading || matchingAttendees.length === 0}>
                            <ExportIcon /> <span>Export CSV</span>
                        </button>
                    </div>

                    <div className="attendee-status-tabs" role="tablist" aria-label="Filter attendees by registration status">
                        {statusFilters.map((filter) => (
                            <button
                                key={filter.value}
                                type="button"
                                role="tab"
                                aria-selected={statusFilter === filter.value}
                                disabled={filter.value === "CHECKED_IN" && !checkInDataAvailable}
                                className={statusFilter === filter.value ? "active" : ""}
                                onClick={() => setFilterStatus(filter.value)}
                            >
                                {filter.label}<span>{statusCounts[filter.value] ?? "-"}</span>
                            </button>
                        ))}
                    </div>

                    {!checkInDataAvailable && !loading && <p className="attendee-data-note">Ticket check-in details are temporarily unavailable.</p>}

                    {loading ? <div className="dashboard-loading">Loading attendees...</div> : matchingAttendees.length === 0 ? (
                        <div className="dashboard-empty attendee-empty">
                            <h3>{attendees.length ? "No matching attendees" : "No registrations yet"}</h3>
                            <p>{attendees.length ? "Try changing the search or filters." : "Attendee registrations will appear here when people register for your events."}</p>
                        </div>
                    ) : (
                        <>
                            <div className="attendee-results-label">Showing {((page - 1) * PAGE_SIZE) + 1}–{Math.min(page * PAGE_SIZE, matchingAttendees.length)} of {matchingAttendees.length} registrations</div>
                            <div className="attendee-desktop-table-wrap">
                                <table className="attendee-management-table">
                                    <thead><tr><th>Attendee</th><th>Event</th><th>Tickets</th><th>Registered on</th><th>Status</th><th><span className="sr-only">Actions</span></th></tr></thead>
                                    <tbody>
                                        {visibleAttendees.map((attendee) => (
                                            <tr key={attendee.id}>
                                                <td><AttendeeIdentity attendee={attendee} /></td>
                                                <td>{attendee.eventName || "Event"}</td>
                                                <td>{attendee.ticketCount || "-"}</td>
                                                <td>{formatDate(attendee.registeredAt, { day: "2-digit", month: "short", year: "numeric", hour: "2-digit", minute: "2-digit" })}</td>
                                                <td><StatusBadge attendee={attendee} /></td>
                                                <td><button className="attendee-copy-button" type="button" aria-label={`Copy ${attendee.name || "attendee"} email`} title={copiedEmail === attendee.email ? "Copied" : "Copy email"} onClick={() => copyEmail(attendee.email)}><CopyIcon /></button></td>
                                            </tr>
                                        ))}
                                    </tbody>
                                </table>
                            </div>

                            <div className="attendee-mobile-list">
                                {visibleAttendees.map((attendee) => (
                                    <article className="attendee-mobile-card" key={attendee.id}>
                                        <div className="attendee-mobile-card-top">
                                            <AttendeeIdentity attendee={attendee} />
                                            <StatusBadge attendee={attendee} />
                                        </div>
                                        <div className="attendee-mobile-event"><strong>{attendee.eventName || "Event"}</strong><span>{attendee.ticketCount || 0} ticket{attendee.ticketCount === 1 ? "" : "s"}</span></div>
                                        <div className="attendee-mobile-card-bottom">
                                            <span>{formatDate(attendee.registeredAt, { day: "2-digit", month: "short", year: "numeric", hour: "2-digit", minute: "2-digit" })}</span>
                                            <button type="button" onClick={() => copyEmail(attendee.email)}><CopyIcon />{copiedEmail === attendee.email ? "Copied" : "Copy email"}</button>
                                        </div>
                                    </article>
                                ))}
                            </div>

                            {totalPages > 1 && (
                                <nav className="attendee-pagination" aria-label="Attendee pages">
                                    <span>Page {page} of {totalPages}</span>
                                    <div>
                                        <button type="button" aria-label="Previous page" disabled={page === 1} onClick={() => setPage((current) => current - 1)}><ChevronIcon direction="left" /></button>
                                        {Array.from({ length: totalPages }, (_, index) => index + 1).slice(Math.max(0, page - 2), page + 1).map((pageNumber) => (
                                            <button type="button" key={pageNumber} className={page === pageNumber ? "active" : ""} aria-current={page === pageNumber ? "page" : undefined} onClick={() => setPage(pageNumber)}>{pageNumber}</button>
                                        ))}
                                        <button type="button" aria-label="Next page" disabled={page === totalPages} onClick={() => setPage((current) => current + 1)}><ChevronIcon direction="right" /></button>
                                    </div>
                                </nav>
                            )}
                        </>
                    )}
                </section>
            </section>
        </main>
    );
};

const AttendeeIdentity = ({ attendee }) => {
    const initials = String(attendee.name || "A").trim().split(/\s+/).slice(0, 2).map((part) => part[0]).join("").toUpperCase();
    return (
        <div className="attendee-identity">
            <span className="attendee-avatar" aria-hidden="true">{initials}</span>
            <span><strong>{attendee.name || "Attendee"}</strong><small>{attendee.email}</small></span>
        </div>
    );
};

const StatusBadge = ({ attendee }) => {
    const status = attendeeStatus(attendee);
    const label = status === "CHECKED_IN"
        ? attendee.checkedInCount < attendee.ticketCount ? `Checked in ${attendee.checkedInCount}/${attendee.ticketCount}` : "Checked in"
        : status.charAt(0) + status.slice(1).toLowerCase();
    return <span className={`attendee-status-badge attendee-status-${status.toLowerCase()}`}>{label}</span>;
};

const SearchIcon = () => <svg viewBox="0 0 24 24" aria-hidden="true"><circle cx="10.5" cy="10.5" r="6.5" /><path d="m15.5 15.5 5 5" /></svg>;
const ExportIcon = () => <svg viewBox="0 0 24 24" aria-hidden="true"><path d="M12 15V3m0 0L8 7m4-4 4 4M5 13v6a2 2 0 0 0 2 2h10a2 2 0 0 0 2-2v-6" /></svg>;
const CopyIcon = () => <svg viewBox="0 0 24 24" aria-hidden="true"><rect x="8" y="8" width="12" height="12" rx="2" /><path d="M16 8V6a2 2 0 0 0-2-2H6a2 2 0 0 0-2 2v8a2 2 0 0 0 2 2h2" /></svg>;
const ChevronIcon = ({ direction }) => <svg viewBox="0 0 24 24" aria-hidden="true"><path d={direction === "left" ? "m14 6-6 6 6 6" : "m10 6 6 6-6 6"} /></svg>;

export default Attendees;