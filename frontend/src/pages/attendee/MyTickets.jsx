import { useEffect, useState } from "react";
import { Link } from "react-router-dom";
import { ticketService } from "../../services/ticketService";
import { notificationService } from "../../services/notificationService";

const MyTickets = () => {
    const [tickets, setTickets] = useState([]);
    const [loading, setLoading] = useState(true);
    const [error, setError] = useState("");
    const [qrUrl, setQrUrl] = useState("");
    const [notifications, setNotifications] = useState([]);

    useEffect(() => {
        Promise.all([ticketService.listMine(), notificationService.listMine()])
            .then(([ticketResponse, notificationResponse]) => {
                setTickets(Array.isArray(ticketResponse) ? ticketResponse : ticketResponse?.data || []);
                setNotifications(Array.isArray(notificationResponse) ? notificationResponse : notificationResponse?.data || []);
            })
            .catch(() => setError("Your tickets could not be loaded."))
            .finally(() => setLoading(false));
    }, []);

    const showQr = async (ticketId) => {
        try {
            const blob = await ticketService.getQr(ticketId);
            setQrUrl(URL.createObjectURL(blob));
        } catch {
            setError("QR code could not be loaded.");
        }
    };

    const downloadPdf = async (ticketId) => {
        try {
            const blob = await ticketService.downloadPdf(ticketId);
            const url = URL.createObjectURL(blob);
            const link = document.createElement("a");
            link.href = url;
            link.download = "eventflow-ticket.pdf";
            link.click();
            URL.revokeObjectURL(url);
        } catch {
            setError("Ticket PDF could not be downloaded.");
        }
    };

    return (
        <main className="my-tickets-page">
            <Link to="/" className="detail-back">← Back to events</Link>
            <header className="my-tickets-header">
                <div><p className="section-kicker">Your EventFlow account</p><h1>My tickets</h1><p>Keep your event tickets ready for check-in.</p></div>
                <Link className="btn btn-primary" to="/events">Discover events</Link>
            </header>
            {error && <div className="error-message">{error}</div>}
            {notifications.length > 0 && (
                <section className="account-notification-panel">
                    <h2>Notifications</h2>
                    <div>
                        {notifications.slice(0, 5).map((notification) => (
                            <article key={notification.id}>
                                <strong>{notification.title}</strong>
                                <p>{notification.message}</p>
                                <span>{notification.createdAt ? new Intl.DateTimeFormat("en-IN", { dateStyle: "medium", timeStyle: "short" }).format(new Date(notification.createdAt)) : ""}</span>
                            </article>
                        ))}
                    </div>
                </section>
            )}
            {loading ? <div className="event-state">Loading your tickets...</div> : tickets.length === 0 ? (
                <div className="event-state"><h3>No tickets yet</h3><p>Register for a published event and your QR ticket will appear here.</p><Link className="btn btn-primary" to="/events">Find an event</Link></div>
            ) : (
                <div className="ticket-list">
                    {tickets.map((ticket) => {
                        const verified = ticket.status === "USED" || Boolean(ticket.checkedInAt);
                        const checkedInTime = ticket.checkedInAt
                            ? new Intl.DateTimeFormat("en-IN", {
                                dateStyle: "medium",
                                timeStyle: "short",
                            }).format(new Date(ticket.checkedInAt))
                            : "";

                        return (
                            <article className={`account-ticket-card ${verified ? "account-ticket-verified" : ""}`} key={ticket.id}>
                                <div className="account-ticket-main">
                                    <div className="account-ticket-heading">
                                        <p className="section-kicker">Event ticket</p>
                                        <span className={`ticket-verify-badge ${verified ? "ticket-verify-badge-done" : ""}`}>
                                            {verified ? "Verified" : "Ready to scan"}
                                        </span>
                                    </div>
                                    <h2>{ticket.eventName}</h2>
                                    <p className="account-ticket-number">Ticket ID: <strong>{ticket.ticketNumber}</strong></p>
                                    <p className="account-ticket-email">Delivered to {ticket.attendeeEmail}</p>
                                    {verified && (
                                        <p className="account-ticket-verified-note">
                                            Check-in completed{checkedInTime ? ` on ${checkedInTime}` : ""}.
                                        </p>
                                    )}
                                </div>
                                <div className="account-ticket-actions">
                                    <button className="btn btn-primary" onClick={() => showQr(ticket.id)} disabled={verified}>
                                        {verified ? "QR Used" : "Show QR"}
                                    </button>
                                    <button className="btn btn-secondary" onClick={() => downloadPdf(ticket.id)}>Download PDF</button>
                                </div>
                            </article>
                        );
                    })}
                </div>
            )}
            {qrUrl && <div className="qr-modal" role="dialog" aria-label="Ticket QR code" onClick={() => { URL.revokeObjectURL(qrUrl); setQrUrl(""); }}><div className="qr-modal-card" onClick={(event) => event.stopPropagation()}><h2>Scan this QR at entry</h2><img src={qrUrl} alt="Ticket QR code" /><button className="btn btn-secondary" onClick={() => { URL.revokeObjectURL(qrUrl); setQrUrl(""); }}>Close</button></div></div>}
        </main>
    );
};

export default MyTickets;
