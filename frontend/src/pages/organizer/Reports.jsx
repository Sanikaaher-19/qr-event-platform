import { useEffect, useMemo, useState } from "react";
import Sidebar from "../../components/layout/Sidebar";
import { analyticsService } from "../../services/analyticsService";
import { eventService } from "../../services/eventService";
import { resolveEventImageUrl } from "../../utils/imageUrl";

const PAGE_SIZE = 8;
const unwrapList = (response) => Array.isArray(response) ? response : Array.isArray(response?.data) ? response.data : [];
const getDateCutoff = (range) => range === "ALL" ? null : new Date(Date.now() - Number(range) * 86400000);
const safeCsvCell = (value) => {
    const text = String(value ?? "");
    const safeText = /^[\s]*[=+@-]/.test(text) ? `'${text}` : text;
    return `"${safeText.replaceAll('"', '""')}"`;
};

const Reports = () => {
    const [report, setReport] = useState(null);
    const [registrations, setRegistrations] = useState([]);
    const [tickets, setTickets] = useState([]);
    const [loading, setLoading] = useState(true);
    const [error, setError] = useState("");
    const [dateRange, setDateRange] = useState("30");
    const [eventFilter, setEventFilter] = useState("ALL");
    const [statusFilter, setStatusFilter] = useState("ALL");
    const [search, setSearch] = useState("");
    const [page, setPage] = useState(1);

    useEffect(() => {
        Promise.all([
            analyticsService.reports(),
            eventService.registrations(),
            analyticsService.tickets(),
        ])
            .then(([reportResponse, registrationResponse, ticketResponse]) => {
                setReport(reportResponse?.data || reportResponse || {});
                setRegistrations(unwrapList(registrationResponse));
                setTickets(unwrapList(ticketResponse));
            })
            .catch(() => setError("Reports could not be loaded."))
            .finally(() => setLoading(false));
    }, []);

    const filteredData = useMemo(() => {
        const cutoff = getDateCutoff(dateRange);
        const matchingRegistrations = registrations.filter((registration) => {
            const registrationDate = registration.registeredAt ? new Date(registration.registeredAt) : null;
            return (eventFilter === "ALL" || registration.eventId === eventFilter) &&
                (!cutoff || (registrationDate && registrationDate >= cutoff));
        });
        const matchingTickets = tickets.filter((ticket) => {
            const issuedDate = ticket.issuedAt ? new Date(ticket.issuedAt) : null;
            return (eventFilter === "ALL" || ticket.eventId === eventFilter) &&
                (!cutoff || (issuedDate && issuedDate >= cutoff));
        });
        const registrationsByEvent = new Map();
        matchingRegistrations.forEach((registration) => {
            registrationsByEvent.set(registration.eventId, (registrationsByEvent.get(registration.eventId) || 0) + 1);
        });
        const ticketsByEvent = new Map();
        matchingTickets.forEach((ticket) => {
            const current = ticketsByEvent.get(ticket.eventId) || { tickets: 0, checkedIn: 0 };
            current.tickets += 1;
            if (ticket.checkedIn || ticket.status === "USED") current.checkedIn += 1;
            ticketsByEvent.set(ticket.eventId, current);
        });

        const eventRows = (report?.events || [])
            .filter((event) => eventFilter === "ALL" || event.eventId === eventFilter)
            .map((event) => {
                const eventRegistrations = registrationsByEvent.get(event.eventId) ?? (dateRange === "ALL" ? event.registrations : 0);
                const ticketData = ticketsByEvent.get(event.eventId);
                const eventTickets = ticketData?.tickets ?? (dateRange === "ALL" ? event.tickets : 0);
                const checkedIn = ticketData?.checkedIn ?? (dateRange === "ALL" ? event.checkedIn : 0);
                const capacity = Number(event.capacity || 0);
                return {
                    ...event,
                    registrations: eventRegistrations,
                    tickets: eventTickets,
                    checkedIn,
                    checkInRate: eventTickets ? Math.round((checkedIn / eventTickets) * 100) : 0,
                    occupancyPercent: capacity ? Math.round((eventRegistrations / capacity) * 100) : 0,
                };
            });
        const normalizedQuery = search.trim().toLowerCase();
        const visibleRows = eventRows.filter((event) => {
            const matchesSearch = !normalizedQuery || String(event.eventName || "").toLowerCase().includes(normalizedQuery);
            return matchesSearch && (statusFilter === "ALL" || String(event.status || "").toUpperCase() === statusFilter);
        });

        return {
            registrations: matchingRegistrations,
            tickets: matchingTickets,
            rows: visibleRows.sort((first, second) => String(second.date || "").localeCompare(String(first.date || ""))),
        };
    }, [dateRange, eventFilter, registrations, report, search, statusFilter, tickets]);

    const cards = [
        { label: "Registrations", value: filteredData.registrations.length, tone: "red", icon: "people" },
        { label: "Tickets sold", value: filteredData.tickets.length, tone: "coral", icon: "ticket" },
        { label: "Checked in", value: filteredData.tickets.filter((ticket) => ticket.checkedIn || ticket.status === "USED").length, tone: "green", icon: "check" },
    ];

    const activitySeries = useMemo(() => buildActivitySeries(filteredData.registrations, dateRange), [dateRange, filteredData.registrations]);
    const attendanceEvents = [...filteredData.rows]
        .sort((first, second) => second.checkedIn - first.checkedIn)
        .slice(0, 5);
    const totalPages = Math.max(1, Math.ceil(filteredData.rows.length / PAGE_SIZE));
    const visibleRows = filteredData.rows.slice((page - 1) * PAGE_SIZE, page * PAGE_SIZE);

    const exportReport = () => {
        const headers = ["Event", "Date", "Registrations", "Tickets sold", "Checked in", "Check-in rate", "Status"];
        const rows = filteredData.rows.slice(0, 5000).map((event) => [
            event.eventName,
            event.date,
            event.registrations,
            event.tickets,
            event.checkedIn,
            `${event.checkInRate}%`,
            event.status,
        ]);
        const csv = [headers, ...rows].map((row) => row.map(safeCsvCell).join(",")).join("\r\n");
        const url = URL.createObjectURL(new Blob(["\uFEFF", csv], { type: "text/csv;charset=utf-8" }));
        const link = document.createElement("a");
        link.href = url;
        link.download = "eventflow-report.csv";
        link.click();
        window.setTimeout(() => URL.revokeObjectURL(url), 1000);
    };

    const resetPage = () => setPage(1);

    return (
        <main className="organizer-dashboard standalone-dashboard-page">
            <Sidebar />
            <section className="dashboard-content reports-content">
                <header className="reports-heading">
                    <div>
                        <p className="dashboard-kicker">Organizer workspace / Reports</p>
                        <h1>Reports &amp; Analytics</h1>
                        <p>Track event performance, registrations and check-ins.</p>
                    </div>
                    <div className="reports-heading-controls">
                        <label className="reports-select"><CalendarIcon /><span className="sr-only">Date range</span><select value={dateRange} onChange={(event) => { setDateRange(event.target.value); resetPage(); }}><option value="30">Last 30 days</option><option value="90">Last 90 days</option><option value="ALL">All time</option></select></label>
                        <label className="reports-select"><span className="sr-only">Filter by event</span><select value={eventFilter} onChange={(event) => { setEventFilter(event.target.value); resetPage(); }}><option value="ALL">All events</option>{(report?.events || []).map((event) => <option key={event.eventId} value={event.eventId}>{event.eventName}</option>)}</select></label>
                        <button className="reports-export-button" type="button" onClick={exportReport} disabled={loading || filteredData.rows.length === 0}><ExportIcon /> <span>Export report</span></button>
                    </div>
                </header>

                {error && <div className="error-message" role="alert">{error}</div>}
                {loading ? <div className="dashboard-loading">Loading reports...</div> : (
                    <>
                        <section className="reports-stat-grid" aria-label="Report summary">
                            {cards.map((card) => <article className={`reports-stat-card reports-stat-${card.tone}`} key={card.label}>
                                <span className="reports-stat-icon" aria-hidden="true"><ReportIcon name={card.icon} /></span>
                                <div><p>{card.label}</p><strong>{card.value.toLocaleString("en-IN")}</strong></div>
                            </article>)}
                        </section>

                        <section className="reports-visual-grid">
                            <article className="reports-panel reports-activity-panel">
                                <div className="reports-panel-heading"><h2>Registration activity</h2><span>{dateRange === "ALL" ? "All time" : `Last ${dateRange} days`}</span></div>
                                <RegistrationChart series={activitySeries} />
                            </article>
                            <article className="reports-panel reports-attendance-panel">
                                <div className="reports-panel-heading"><h2>Attendance by event</h2></div>
                                {attendanceEvents.length === 0 ? <p className="reports-empty-note">No attendance data for this period.</p> : (
                                    <div className="reports-attendance-list">
                                        {attendanceEvents.map((event) => {
                                            const max = Math.max(1, ...attendanceEvents.map((item) => item.checkedIn));
                                            return <div className="reports-attendance-row" key={event.eventId}>
                                                <span title={event.eventName}>{event.eventName}</span>
                                                <div role="meter" aria-label={`${event.eventName} checked in`} aria-valuemin="0" aria-valuemax={max} aria-valuenow={event.checkedIn}><i style={{ width: `${(event.checkedIn / max) * 100}%` }} /></div>
                                                <strong>{event.checkedIn}</strong>
                                            </div>;
                                        })}
                                    </div>
                                )}
                            </article>
                        </section>

                        <section className="reports-panel reports-performance-panel">
                            <div className="reports-performance-heading">
                                <div><h2>Event performance</h2><p>{filteredData.rows.length} events</p></div>
                                <div className="reports-table-filters">
                                    <label className="reports-search"><SearchIcon /><input value={search} onChange={(event) => { setSearch(event.target.value); resetPage(); }} placeholder="Search event..." aria-label="Search events" /></label>
                                    <label className="reports-select"><span className="sr-only">Filter by status</span><select value={statusFilter} onChange={(event) => { setStatusFilter(event.target.value); resetPage(); }}><option value="ALL">All statuses</option>{[...new Set((report?.events || []).map((event) => event.status).filter(Boolean))].map((status) => <option key={status} value={status}>{status.charAt(0) + status.slice(1).toLowerCase()}</option>)}</select></label>
                                    <label className="reports-select"><span className="sr-only">Filter by event</span><select value={eventFilter} onChange={(event) => { setEventFilter(event.target.value); resetPage(); }}><option value="ALL">All events</option>{(report?.events || []).map((event) => <option key={event.eventId} value={event.eventId}>{event.eventName}</option>)}</select></label>
                                </div>
                            </div>

                            {filteredData.rows.length === 0 ? <div className="reports-empty-state">No report data matches these filters.</div> : (
                                <>
                                    <div className="reports-table-wrap">
                                        <table className="reports-table">
                                            <thead><tr><th>Event</th><th>Date</th><th>Registrations</th><th>Tickets sold</th><th>Checked in</th><th>Check-in rate</th><th>Status</th></tr></thead>
                                            <tbody>{visibleRows.map((event) => <tr key={event.eventId}>
                                                <td><div className="reports-event-cell">{event.posterUrl && <img src={resolveEventImageUrl({ posterUrl: event.posterUrl })} alt="" />}<span><strong>{event.eventName}</strong><small>{event.remainingSeats} seats remaining</small></span></div></td>
                                                <td>{formatEventDate(event.date)}</td>
                                                <td>{event.registrations}</td>
                                                <td>{event.tickets}</td>
                                                <td>{event.checkedIn}</td>
                                                <td>{event.checkInRate}%</td>
                                                <td><span className={`dashboard-status status-${String(event.status || "").toLowerCase()}`}>{event.status}</span></td>
                                            </tr>)}</tbody>
                                        </table>
                                    </div>
                                    <div className="reports-mobile-list">
                                        {visibleRows.map((event) => <article className="reports-mobile-card" key={event.eventId}>
                                            <div className="reports-mobile-card-heading">
                                                <div className="reports-mobile-event-title">{event.posterUrl && <img src={resolveEventImageUrl({ posterUrl: event.posterUrl })} alt="" />}<span><strong>{event.eventName}</strong><small>{formatEventDate(event.date)}</small></span></div>
                                                <span className={`dashboard-status status-${String(event.status || "").toLowerCase()}`}>{event.status}</span>
                                            </div>
                                            <div className="reports-mobile-metrics">
                                                <span><small>Registrations</small><strong>{event.registrations}</strong></span>
                                                <span><small>Tickets sold</small><strong>{event.tickets}</strong></span>
                                                <span><small>Checked in</small><strong>{event.checkedIn}</strong></span>
                                                <span><small>Check-in rate</small><strong>{event.checkInRate}%</strong></span>
                                            </div>
                                            <p>{event.remainingSeats} seats remaining</p>
                                        </article>)}
                                    </div>
                                    <div className="reports-table-footer"><span>Showing {((page - 1) * PAGE_SIZE) + 1}–{Math.min(page * PAGE_SIZE, filteredData.rows.length)} of {filteredData.rows.length} events</span>
                                        {totalPages > 1 && <div className="reports-pagination"><button type="button" disabled={page === 1} aria-label="Previous page" onClick={() => setPage((current) => current - 1)}><ChevronIcon left /></button><span>{page}</span><button type="button" disabled={page === totalPages} aria-label="Next page" onClick={() => setPage((current) => current + 1)}><ChevronIcon /></button></div>}
                                    </div>
                                </>
                            )}
                        </section>
                    </>
                )}
            </section>
        </main>
    );
};

const buildActivitySeries = (registrations, range) => {
    const now = Date.now();
    const timestamps = registrations
        .map((registration) => new Date(registration.registeredAt || "").getTime())
        .filter((timestamp) => Number.isFinite(timestamp) && timestamp <= now);
    const earliestRegistration = timestamps.length ? Math.min(...timestamps) : now - 30 * 86400000;
    const days = range === "ALL" ? Math.max(1, Math.ceil((now - earliestRegistration) / 86400000)) : Number(range);
    const bucketCount = 15;
    const bucketSize = (days * 86400000) / bucketCount;
    const start = now - days * 86400000;
    const counts = Array(bucketCount).fill(0);
    registrations.forEach((registration) => {
        const registeredAt = registration.registeredAt ? new Date(registration.registeredAt).getTime() : NaN;
        if (registeredAt < start || registeredAt > now || Number.isNaN(registeredAt)) return;
        const index = Math.min(bucketCount - 1, Math.floor((registeredAt - start) / bucketSize));
        counts[index] += 1;
    });
    return counts;
};

const RegistrationChart = ({ series }) => {
    const width = 600;
    const height = 140;
    const max = Math.max(1, ...series);
    const points = series.map((value, index) => ({
        x: (index / Math.max(1, series.length - 1)) * width,
        y: height - 12 - (value / max) * (height - 24),
        value,
    }));
    const line = points.map((point, index) => `${index ? "L" : "M"}${point.x},${point.y}`).join(" ");
    const area = `${line} L${width},${height} L0,${height} Z`;

    return (
        <div className="registration-chart-wrap">
            <svg className="registration-chart" viewBox={`0 0 ${width} ${height}`} role="img" aria-label={`Registrations over the selected period: ${series.reduce((total, value) => total + value, 0)} total`} preserveAspectRatio="none">
                {[0, 1, 2, 3].map((lineIndex) => <g key={lineIndex}><line x1="0" x2={width} y1={lineIndex * (height / 3)} y2={lineIndex * (height / 3)} /><text x="2" y={lineIndex * (height / 3) + 10}>{Math.round(max * (1 - lineIndex / 3))}</text></g>)}
                <path className="registration-chart-area" d={area} />
                <path className="registration-chart-line" d={line} />
                {points.map((point, index) => <circle key={index} cx={point.x} cy={point.y} r="2.5"><title>{point.value} registrations</title></circle>)}
            </svg>
            <div className="registration-chart-axis"><span>{series.length ? "Period start" : ""}</span><span>{series.length ? "Today" : ""}</span></div>
        </div>
    );
};

const formatEventDate = (value) => {
    if (!value) return "-";
    const date = new Date(`${value}T00:00:00`);
    return Number.isNaN(date.getTime()) ? "-" : new Intl.DateTimeFormat("en-IN", { day: "2-digit", month: "short", year: "numeric" }).format(date);
};

const CalendarIcon = () => <svg viewBox="0 0 24 24" aria-hidden="true"><rect x="4" y="5" width="16" height="15" rx="2" /><path d="M8 3v4M16 3v4M4 10h16" /></svg>;
const ExportIcon = () => <svg viewBox="0 0 24 24" aria-hidden="true"><path d="M12 15V3m0 0L8 7m4-4 4 4M5 13v6a2 2 0 0 0 2 2h10a2 2 0 0 0 2-2v-6" /></svg>;
const SearchIcon = () => <svg viewBox="0 0 24 24" aria-hidden="true"><circle cx="10.5" cy="10.5" r="6.5" /><path d="m15.5 15.5 5 5" /></svg>;
const ChevronIcon = ({ left = false }) => <svg viewBox="0 0 24 24" aria-hidden="true"><path d={left ? "m14 6-6 6 6 6" : "m10 6 6 6-6 6"} /></svg>;
const ReportIcon = ({ name }) => {
    const paths = {
        people: <><circle cx="9" cy="8" r="3" /><path d="M3 20v-1a6 6 0 0 1 12 0v1M17 5a3 3 0 0 1 0 6M18 14a5 5 0 0 1 3 5v1" /></>,
        ticket: <><path d="M3 9a3 3 0 0 0 0 6v3a1 1 0 0 0 1 1h16a1 1 0 0 0 1-1v-3a3 3 0 0 0 0-6V6a1 1 0 0 0-1-1H4a1 1 0 0 0-1 1v3ZM13 5v14" /></>,
        check: <><circle cx="12" cy="12" r="9" /><path d="m8 12 3 3 5-6" /></>,
    };
    return <svg viewBox="0 0 24 24" aria-hidden="true"><g fill="none" stroke="currentColor" strokeLinecap="round" strokeLinejoin="round" strokeWidth="1.8">{paths[name]}</g></svg>;
};

export default Reports;