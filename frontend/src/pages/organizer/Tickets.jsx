import { useEffect, useMemo, useState } from "react";
import { Link } from "react-router-dom";
import Sidebar from "../../components/layout/Sidebar";
import { analyticsService } from "../../services/analyticsService";
import { sortRecentTickets } from "../../utils/sortOrganizerData";

const Tickets = () => {
    const [tickets, setTickets] = useState([]);
    const [search, setSearch] = useState("");
    const [loading, setLoading] = useState(true);
    const [error, setError] = useState("");

    useEffect(() => {
        analyticsService.tickets()
            .then((response) => setTickets(Array.isArray(response) ? response : response?.data || []))
            .catch(() => setError("Tickets could not be loaded."))
            .finally(() => setLoading(false));
    }, []);

    const filteredTickets = useMemo(() => {
        const query = search.trim().toLowerCase();
        const matchingTickets = !query ? tickets : tickets.filter((ticket) => [
            ticket.ticketNumber,
            ticket.eventName,
            ticket.attendeeName,
            ticket.status,
        ].some((value) => String(value || "").toLowerCase().includes(query)));

        return sortRecentTickets(matchingTickets);
    }, [tickets, search]);

    return (
        <main className="organizer-dashboard standalone-dashboard-page">
            <Sidebar />
            <section className="dashboard-content">
                <header className="dashboard-top">
                    <div>
                        <p className="dashboard-kicker">Organizer workspace</p>
                        <h1>Tickets</h1>
                        <p>Track issued, active, checked-in, and cancelled tickets.</p>
                    </div>
                    <Link className="dashboard-create-button" to="/dashboard/scanner">Open Scanner</Link>
                </header>

                {error && <div className="error-message">{error}</div>}
                <section className="dashboard-panel attendee-panel">
                    <div className="dashboard-panel-heading">
                        <div>
                            <p className="dashboard-kicker">Ticket inventory</p>
                            <h2>{tickets.length} ticket{tickets.length === 1 ? "" : "s"}</h2>
                        </div>
                        <input className="attendee-search" value={search} onChange={(event) => setSearch(event.target.value)} placeholder="Search tickets" aria-label="Search tickets" />
                    </div>

                    {loading ? <div className="dashboard-loading">Loading tickets...</div> : filteredTickets.length === 0 ? (
                        <div className="dashboard-empty"><h3>No tickets found</h3><p>Issued tickets will appear here after attendees register.</p></div>
                    ) : (
                        <div className="attendee-table-wrap">
                            <table className="attendee-table">
                                <thead><tr><th>Ticket</th><th>Attendee</th><th>Event</th><th>Issued</th><th>Price</th><th>Status</th></tr></thead>
                                <tbody>
                                    {filteredTickets.map((ticket) => (
                                        <tr key={ticket.id}>
                                            <td><strong>{ticket.ticketNumber}</strong><small>{ticket.checkedIn ? "Checked in" : "Not checked in"}</small></td>
                                            <td>{ticket.attendeeName || "Attendee"}</td>
                                            <td>{ticket.eventName}</td>
                                            <td>{ticket.issuedAt ? new Intl.DateTimeFormat("en-IN", { day: "2-digit", month: "short", year: "numeric" }).format(new Date(ticket.issuedAt)) : "-"}</td>
                                            <td>{Number(ticket.price || 0) === 0 ? "Free" : `Rs. ${ticket.price}`}</td>
                                            <td><span className={`dashboard-status status-${String(ticket.status || "").toLowerCase()}`}>{ticket.status}</span></td>
                                        </tr>
                                    ))}
                                </tbody>
                            </table>
                        </div>
                    )}
                </section>
            </section>
        </main>
    );
};

export default Tickets;
