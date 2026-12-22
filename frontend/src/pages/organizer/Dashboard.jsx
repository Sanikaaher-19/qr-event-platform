import { useEffect, useState } from "react";
import { Link } from "react-router-dom";
import { useAuth } from "../../context/AuthContext";
import { eventService } from "../../services/eventService";
import Sidebar from "../../components/layout/Sidebar";
import { isCancelledEvent, isUpcomingEvent, sortOrganizerEvents } from "../../utils/sortOrganizerData";

const Dashboard = () => {
    const { user } = useAuth();
    const [events, setEvents] = useState([]);
    const [stats, setStats] = useState({});
    const [loading, setLoading] = useState(true);
    const [error, setError] = useState("");

    useEffect(() => {
        Promise.all([eventService.list(), eventService.stats()])
            .then(([eventResponse, statsResponse]) => {
                setEvents(Array.isArray(eventResponse) ? eventResponse : eventResponse?.data || []);
                setStats(statsResponse || {});
            })
            .catch(() => setError("Dashboard data could not be loaded."))
            .finally(() => setLoading(false));
    }, []);

    const orderedEvents = sortOrganizerEvents(events);
    const upcomingEvents = orderedEvents
        .filter((event) => !isCancelledEvent(event) && isUpcomingEvent(event))
        .slice(0, 5);
    const cancelledEvents = orderedEvents
        .filter(isCancelledEvent)
        .slice(0, 5);

    const cards = [
        ["Total Events", stats.totalEvents ?? "-", "calendar"],
        ["Attendees", stats.totalAttendees ?? "-", "users"],
        ["Available Seats", stats.availableSeats ?? "-", "seats"],
        ["Revenue", stats.totalRevenue == null ? "-" : `Rs. ${stats.totalRevenue}`, "revenue"],
    ];

    return (
        <main className="organizer-dashboard">
            <Sidebar />

            <section className="dashboard-content">
                <header className="dashboard-top">
                    <div>
                        <p className="dashboard-kicker">Organizer workspace</p>
                        <h1>Good morning, {user?.name || "Organizer"}</h1>
                        <p>Here is what is happening with your events.</p>
                    </div>
                    <Link className="dashboard-create-button" to="/dashboard/events/new">+ Create Event</Link>
                </header>

                {error && <div className="error-message">{error}</div>}
                {loading && <div className="dashboard-loading">Loading your organizer data...</div>}

                {!loading && (
                    <>
                        <div className="dashboard-stat-grid">
                            {cards.map(([label, value, icon]) => (
                                <article className="dashboard-stat" key={label}>
                                    <span className={`dashboard-stat-icon dashboard-stat-icon-${icon}`} aria-hidden="true" />
                                    <p>{label}</p>
                                    <strong>{value}</strong>
                                </article>
                            ))}
                        </div>

                        <section className="dashboard-panel">
                            <div className="dashboard-panel-heading">
                                <div>
                                    <p className="dashboard-kicker">Your calendar</p>
                                    <h2>Upcoming events</h2>
                                </div>
                                <Link to="/dashboard/events">View all</Link>
                            </div>
                            {upcomingEvents.length === 0 ? (
                                <div className="dashboard-empty">
                                    <h3>No upcoming events yet</h3>
                                    <p>Create your first event and start sharing tickets.</p>
                                    <Link className="dashboard-inline-button" to="/dashboard/events/new">Create Event</Link>
                                </div>
                            ) : (
                                    <div className="dashboard-event-list">
                                        <DashboardEventRows events={upcomingEvents} />
                                    </div>
                            )}
                            {cancelledEvents.length > 0 && (
                                <div className="dashboard-cancelled-section">
                                    <div className="dashboard-cancelled-heading">
                                        <h3>Cancelled events</h3>
                                        <span>{cancelledEvents.length}</span>
                                    </div>
                                    <div className="dashboard-event-list">
                                        <DashboardEventRows events={cancelledEvents} />
                                    </div>
                                </div>
                            )}
                        </section>

                        <section className="dashboard-quick-actions">
                            <h2>Quick actions</h2>
                            <div>
                                <Link to="/dashboard/events/new">+ <span>Create Event</span><small>Publish a new experience</small></Link>
                                <Link to="/dashboard/scanner">QR <span>Scan QR</span><small>Check in attendees</small></Link>
                                <Link to="/dashboard/attendees">ID <span>View Attendees</span><small>Manage registrations</small></Link>
                            </div>
                        </section>
                    </>
                )}
            </section>
        </main>
    );
};

const DashboardEventRows = ({ events }) => events.map((event) => {
    const date = event.date ? new Date(event.date) : null;

    return (
        <article className="dashboard-event-row" key={event.id}>
            <div className="dashboard-event-date">
                <strong>{date && !Number.isNaN(date.getTime()) ? date.getDate() : "-"}</strong>
                <span>{date && !Number.isNaN(date.getTime()) ? new Intl.DateTimeFormat("en-IN", { month: "short" }).format(date) : ""}</span>
            </div>
            <div className="dashboard-event-info">
                <h3>{event.name}</h3>
                <p>{[event.location, formatTime(event.time), event.genre, event.language].filter(Boolean).join(" - ")}</p>
            </div>
            <span className={`dashboard-status status-${String(event.status || "").toLowerCase()}`}>{event.status}</span>
            <span className="dashboard-seats">{event.availableSeats ?? 0}/{event.totalSeats ?? 0} seats left</span>
            {event.slug && event.status === "PUBLISHED" && (
                <Link to={`/events/${event.slug}`} className="dashboard-link">Open link</Link>
            )}
        </article>
    );
});

const formatTime = (value) => {
    if (!value) return "";
    const [hour = "0", minute = "0"] = String(value).split(":");
    return new Intl.DateTimeFormat("en-IN", { hour: "numeric", minute: "2-digit", hour12: true })
        .format(new Date(2026, 0, 1, Number(hour), Number(minute)));
};

export default Dashboard;
