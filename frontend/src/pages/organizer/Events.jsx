import { useEffect, useMemo, useState } from "react";
import { Link } from "react-router-dom";
import { eventService } from "../../services/eventService";
import Sidebar from "../../components/layout/Sidebar";
import { isCancelledEvent, sortOrganizerEvents } from "../../utils/sortOrganizerData";
import { resolveEventImageUrl } from "../../utils/imageUrl";

const filters = [
    { label: "All", value: "ALL" },
    { label: "Published", value: "PUBLISHED" },
    { label: "Draft", value: "DRAFT" },
    { label: "Cancelled", value: "CANCELLED" },
];

const Events = () => {
    const [events, setEvents] = useState([]);
    const [stats, setStats] = useState({});
    const [loading, setLoading] = useState(true);
    const [error, setError] = useState("");
    const [search, setSearch] = useState("");
    const [activeFilter, setActiveFilter] = useState("ALL");
    const [viewMode, setViewMode] = useState("list");
    const [copiedSlug, setCopiedSlug] = useState("");

    const loadEvents = () => eventService.list()
        .then(async (response) => {
            setEvents(Array.isArray(response) ? response : response?.data || []);
            const statsResponse = await eventService.stats().catch(() => ({}));
            setStats(statsResponse?.data || statsResponse || {});
        })
        .catch(() => setError("Events could not be loaded."))
        .finally(() => setLoading(false));

    useEffect(() => { loadEvents(); }, []);

    const orderedEvents = useMemo(() => sortOrganizerEvents(events), [events]);
    const filteredEvents = useMemo(() => {
        const query = search.trim().toLowerCase();

        return orderedEvents.filter((event) => {
            const status = String(event.status || "").toUpperCase();
            const matchesFilter = activeFilter === "ALL"
                ? true
                : activeFilter === "CANCELLED"
                    ? isCancelledEvent(event)
                    : status === activeFilter;
            const matchesSearch = !query || [
                event.name,
                event.location,
                event.genre,
                event.language,
            ].some((value) => String(value || "").toLowerCase().includes(query));

            return matchesFilter && matchesSearch;
        });
    }, [activeFilter, orderedEvents, search]);

    const publishedCount = events.filter((event) => event.status === "PUBLISHED").length;
    const draftCount = events.filter((event) => event.status === "DRAFT").length;

    const publish = async (eventId) => {
        try {
            await eventService.publish(eventId);
            await loadEvents();
        } catch (requestError) {
            setError(requestError.response?.data?.message || "This event could not be published.");
        }
    };

    const copyLink = async (slug) => {
        try {
            await navigator.clipboard.writeText(`${window.location.origin}/events/${slug}`);
            setCopiedSlug(slug);
            window.setTimeout(() => setCopiedSlug(""), 1800);
        } catch {
            setError("The event link could not be copied.");
        }
    };

    const deleteEvent = async (eventId, eventName) => {
        const confirmed = window.confirm(`Cancel "${eventName}"? Attendees who booked tickets will be notified.`);
        if (!confirmed) return;

        try {
            await eventService.delete(eventId);
            await loadEvents();
        } catch (requestError) {
            setError(requestError.response?.data?.message || "This event could not be deleted.");
        }
    };

    return (
        <main className="organizer-dashboard standalone-dashboard-page">
            <Sidebar />
            <section className="dashboard-content event-management-content">
                <header className="dashboard-top event-management-heading">
                    <div><p className="dashboard-kicker">Organizer workspace</p><h1>Your Events</h1><p>Manage your drafts, published events, and public links.</p></div>
                    <Link className="dashboard-create-button" to="/dashboard/events/new">+ Create Event</Link>
                </header>

                <div className="event-overview-stats">
                    <StatCard label="Total Events" value={stats.totalEvents ?? events.length} tone="red" icon="calendar" />
                    <StatCard label="Published" value={publishedCount} tone="green" icon="published" />
                    <StatCard label="Drafts" value={draftCount} tone="coral" icon="draft" />
                    <StatCard label="Total Attendees" value={stats.totalAttendees ?? 0} tone="blue" icon="attendees" />
                </div>

                {error && <div className="error-message">{error}</div>}
                <section className="event-management-panel" aria-label="Organizer events">
                    <div className="event-management-tools">
                        <label className="event-management-search">
                            <SearchIcon />
                            <input
                                value={search}
                                onChange={(event) => setSearch(event.target.value)}
                                placeholder="Search events..."
                                aria-label="Search events"
                            />
                        </label>
                        <div className="event-view-toggle" role="group" aria-label="Event layout">
                            <button type="button" className={viewMode === "grid" ? "active" : ""} onClick={() => setViewMode("grid")} aria-label="Grid view" title="Grid view"><GridIcon /></button>
                            <button type="button" className={viewMode === "list" ? "active" : ""} onClick={() => setViewMode("list")} aria-label="List view" title="List view"><ListIcon /></button>
                        </div>
                    </div>

                    <div className="event-management-filters" role="tablist" aria-label="Filter events by status">
                        {filters.map((filter) => (
                            <button
                                key={filter.value}
                                type="button"
                                role="tab"
                                aria-selected={activeFilter === filter.value}
                                className={activeFilter === filter.value ? "active" : ""}
                                onClick={() => setActiveFilter(filter.value)}
                            >
                                {filter.label}
                                <span>{filter.value === "ALL" ? events.length : events.filter((event) => filter.value === "CANCELLED" ? isCancelledEvent(event) : event.status === filter.value).length}</span>
                            </button>
                        ))}
                    </div>

                    {loading ? <div className="dashboard-loading">Loading events...</div> : filteredEvents.length === 0 ? (
                        <div className="dashboard-empty event-list-empty">
                            <h3>{events.length ? "No matching events" : "No events yet"}</h3>
                            <p>{events.length ? "Try a different search or status filter." : "Create your first event to get started."}</p>
                            {!events.length && <Link className="dashboard-inline-button" to="/dashboard/events/new">Create Event</Link>}
                        </div>
                    ) : (
                        <>
                            <p className="event-result-count">Showing {filteredEvents.length} of {events.length} events</p>
                            <div className={`organizer-event-cards ${viewMode === "grid" ? "organizer-event-cards-grid" : ""}`}>
                                {filteredEvents.map((event) => (
                                    <EventCard
                                        key={event.id}
                                        event={event}
                                        copied={copiedSlug === event.slug}
                                        onPublish={publish}
                                        onCopy={copyLink}
                                        onCancel={deleteEvent}
                                    />
                                ))}
                            </div>
                        </>
                    )}
                </section>
            </section>
        </main>
    );
};

const StatCard = ({ label, value, tone, icon }) => (
    <article className={`event-overview-stat event-stat-${tone}`}>
        <span className="event-stat-icon" aria-hidden="true"><StatIcon name={icon} /></span>
        <div><strong>{value}</strong><p>{label}</p></div>
    </article>
);

const EventCard = ({ event, copied, onPublish, onCopy, onCancel }) => {
    const posterUrl = resolveEventImageUrl(event);
    const available = Number(event.availableSeats ?? 0);
    const capacity = Number(event.totalSeats ?? 0);
    const soldPercent = capacity > 0 ? Math.max(0, Math.min(100, ((capacity - available) / capacity) * 100)) : 0;
    const cancelled = isCancelledEvent(event);

    return (
        <article className={`organizer-event-card${cancelled ? " organizer-event-cancelled" : ""}`}>
            <div className="organizer-event-poster">
                {posterUrl ? <img src={posterUrl} alt={`${event.name} poster`} /> : <span>{event.name?.slice(0, 1) || "E"}</span>}
                <time>
                    <strong>{event.date ? new Date(`${event.date}T00:00:00`).getDate() : "--"}</strong>
                    <span>{event.date ? new Intl.DateTimeFormat("en-IN", { month: "short" }).format(new Date(`${event.date}T00:00:00`)) : "TBD"}</span>
                </time>
            </div>
            <div className="organizer-event-body">
                <div className="organizer-event-title-row">
                    <div>
                        <h2>{event.name || "Untitled event"}</h2>
                        <p>{[event.location, formatTime(event.time), event.eventType === "PAID" ? "Paid" : "Event"].filter(Boolean).join(" · ")}</p>
                    </div>
                    <span className={`dashboard-status status-${String(event.status || "").toLowerCase()}`}>{event.status}</span>
                </div>
                <div className="organizer-event-tags">
                    {[event.genre, event.language].filter(Boolean).map((tag) => <span key={tag}>{tag}</span>)}
                </div>
                <div className="organizer-event-capacity">
                    <span>{available} / {capacity} seats available</span>
                    <div role="meter" aria-label="Seats booked" aria-valuemin="0" aria-valuemax="100" aria-valuenow={Math.round(soldPercent)}><span style={{ width: `${soldPercent}%` }} /></div>
                </div>
                <div className="organizer-event-actions">
                    {event.status === "PUBLISHED" && <Link className="event-action-primary" to={`/events/${event.slug}`}>Open Event</Link>}
                    {event.status === "DRAFT" && <button className="event-action-primary" type="button" onClick={() => onPublish(event.id)}>Publish Event</button>}
                    {event.status !== "CANCELLED" && <Link className="event-action-secondary" to={`/dashboard/events/${event.id}/edit`}>Edit</Link>}
                    {event.status === "PUBLISHED" && <button className="event-action-secondary" type="button" onClick={() => onCopy(event.slug)}>{copied ? "Copied" : "Copy link"}</button>}
                    {event.status !== "CANCELLED" && <button className="event-action-danger" type="button" onClick={() => onCancel(event.id, event.name)}>Cancel</button>}
                </div>
            </div>
        </article>
    );
};

const SearchIcon = () => <svg viewBox="0 0 24 24" aria-hidden="true"><circle cx="10.5" cy="10.5" r="6.5" /><path d="m15.5 15.5 5 5" /></svg>;
const GridIcon = () => <svg viewBox="0 0 24 24" aria-hidden="true"><rect x="4" y="4" width="6" height="6" rx="1" /><rect x="14" y="4" width="6" height="6" rx="1" /><rect x="4" y="14" width="6" height="6" rx="1" /><rect x="14" y="14" width="6" height="6" rx="1" /></svg>;
const ListIcon = () => <svg viewBox="0 0 24 24" aria-hidden="true"><path d="M9 6h11M9 12h11M9 18h11" /><circle cx="4.5" cy="6" r=".7" /><circle cx="4.5" cy="12" r=".7" /><circle cx="4.5" cy="18" r=".7" /></svg>;
const StatIcon = ({ name }) => {
    const paths = {
        calendar: <><rect x="4" y="6" width="16" height="14" rx="2" /><path d="M8 3v6M16 3v6M4 11h16" /></>,
        published: <><path d="m5 12 4 4L19 6" /><circle cx="12" cy="12" r="9" /></>,
        draft: <><path d="M5 19h4l10-10a2.1 2.1 0 0 0-4-4L5 15v4Z" /><path d="m13.5 6.5 4 4" /></>,
        attendees: <><circle cx="9" cy="8" r="3" /><path d="M3 20v-1a6 6 0 0 1 12 0v1M17 5a3 3 0 0 1 0 6M18 14a5 5 0 0 1 3 5v1" /></>,
    };

    return <svg viewBox="0 0 24 24" aria-hidden="true"><g fill="none" stroke="currentColor" strokeLinecap="round" strokeLinejoin="round" strokeWidth="1.8">{paths[name]}</g></svg>;
};

const formatTime = (value) => {
    if (!value) return "";
    const [hour = "0", minute = "0"] = String(value).split(":");
    return new Intl.DateTimeFormat("en-IN", { hour: "numeric", minute: "2-digit", hour12: true })
        .format(new Date(2026, 0, 1, Number(hour), Number(minute)));
};

export default Events;
