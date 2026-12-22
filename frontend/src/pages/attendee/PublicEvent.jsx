import { useEffect, useMemo, useState } from "react";
import { Link, useParams } from "react-router-dom";
import { eventService } from "../../services/eventService";
import { resolveEventImageUrl } from "../../utils/imageUrl";

const PublicEvent = () => {
    const { slug } = useParams();
    const [event, setEvent] = useState(null);
    const [suggestions, setSuggestions] = useState([]);
    const [loading, setLoading] = useState(true);
    const [expanded, setExpanded] = useState(false);
    const [shareStatus, setShareStatus] = useState("");

    useEffect(() => {
        setLoading(true);
        Promise.all([eventService.get(slug), eventService.listPublic()])
            .then(([eventResponse, publicEvents]) => {
                setEvent(eventResponse);
                const list = Array.isArray(publicEvents) ? publicEvents : publicEvents?.data || [];
                setSuggestions(list.filter((item) => item.slug !== slug).slice(0, 3));
            })
            .finally(() => setLoading(false));
    }, [slug]);

    const details = useMemo(() => buildEventDetails(event), [event]);
    const terms = useMemo(() => buildTerms(event), [event]);
    const posterUrl = resolveEventImageUrl(event);

    const shareEvent = async () => {
        const shareUrl = window.location.href;

        try {
            if (navigator.share) {
                await navigator.share({
                    title: event.name,
                    text: `Book tickets for ${event.name}`,
                    url: shareUrl,
                });
                setShareStatus("Shared");
            } else {
                await navigator.clipboard.writeText(shareUrl);
                setShareStatus("Link copied");
            }
        } catch (error) {
            if (error.name !== "AbortError") {
                setShareStatus("Share failed");
            }
        }

        window.setTimeout(() => setShareStatus(""), 1800);
    };

    if (loading) {
        return <main className="event-state">Loading event...</main>;
    }

    if (!event) {
        return <main className="event-state"><h2>Event unavailable</h2><p>This event is not published or no longer exists.</p></main>;
    }

    return (
        <main className="public-event-detail event-detail-refresh">
            <div className="event-detail-shell">
                <section className="event-detail-main">
                    <div className="event-detail-poster">
                        {posterUrl ? (
                            <img src={posterUrl} alt={`${event.name} poster`} />
                        ) : (
                            <GeneratedPoster event={event} />
                        )}
                    </div>

                    <section className="event-detail-section event-about-section">
                        <div className="event-section-title-row">
                            <h1>About This Event</h1>
                            <div className="event-share-actions">
                                {shareStatus && <span>{shareStatus}</span>}
                                <button type="button" onClick={shareEvent}>Share</button>
                            </div>
                        </div>
                        <h2>{event.name}</h2>
                        <p className={expanded ? "" : "event-description-collapsed"}>
                            {event.description || "Join us for an unforgettable experience."}
                        </p>
                        {event.description?.length > 160 && (
                            <button className="event-show-toggle" type="button" onClick={() => setExpanded((value) => !value)}>
                                {expanded ? "Show Less" : "Show More"}
                            </button>
                        )}
                    </section>

                    <section className="event-detail-section">
                        <h2>Terms & Conditions</h2>
                        <ul className="event-terms-list">
                            {terms.map((term) => <li key={term}>{term}</li>)}
                        </ul>
                    </section>

                </section>

                <aside className="event-detail-sidebar">
                    <section className="event-book-card">
                        <h2>{event.name}</h2>
                        <div className="event-meta-list">
                            {details.map((item) => (
                                <p key={item.label}><span>{item.icon}</span>{item.label}</p>
                            ))}
                        </div>
                        {event.status === "COMPLETED" ? (
                            <p className="event-book-closed" role="status">
                                Registration is closed because the event date has passed.
                            </p>
                        ) : (
                            <Link className="event-book-button" to={`/events/${event.slug}/register`}>
                                Book Tickets
                            </Link>
                        )}
                    </section>

                    <section className="event-venue-card">
                        <h2>Venue</h2>
                        <p>{event.location || "Venue to be announced"}</p>
                        <a href={`https://www.google.com/maps/search/?api=1&query=${encodeURIComponent(event.location || event.name)}`} target="_blank" rel="noreferrer">
                            Get Direction
                        </a>
                    </section>
                </aside>

                {suggestions.length > 0 && (
                    <section className="event-detail-section event-detail-recommendations">
                        <h2>You May Also Like</h2>
                        <div className="event-suggestion-grid">
                            {suggestions.map((item) => (
                                <Link className="event-suggestion-card" to={`/events/${item.slug}`} key={item.id}>
                                    <div>
                                        {resolveEventImageUrl(item) ? <img src={resolveEventImageUrl(item)} alt="" /> : <GeneratedPoster event={item} compact />}
                                    </div>
                                    <strong>{item.name}</strong>
                                    <span>{formatDate(item.date)} {item.time ? `, ${formatTime(item.time)}` : ""}</span>
                                    <small>{item.location || "Venue to be announced"}</small>
                                </Link>
                            ))}
                        </div>
                    </section>
                )}
            </div>
        </main>
    );
};

const GeneratedPoster = ({ event, compact = false }) => (
    <div className={`generated-event-detail-poster ${compact ? "generated-event-detail-poster-compact" : ""}`}>
        <span>{event.eventType || "Event"}</span>
        <strong>{event.name}</strong>
        <small>{event.location || "EventFlow"}</small>
    </div>
);

const buildEventDetails = (event) => {
    if (!event) {
        return [];
    }

    return [
        { icon: "Date", label: formatDate(event.date) },
        { icon: "Time", label: event.time ? formatTime(event.time) : "Time to be announced" },
        { icon: "Seat", label: `${event.availableSeats ?? 0} seats available` },
        { icon: "Age", label: event.minimumAge == null ? "All age groups" : `${event.minimumAge}+ age only` },
        { icon: "Type", label: event.eventType === "PAID" ? "Paid event" : "Free event" },
        { icon: "Genre", label: event.genre || "Entertainment" },
        { icon: "Lang", label: event.language || "Language to be announced" },
    ];
};

const buildTerms = (event) => {
    const organizerTerms = event?.termsAndConditions
        ?.split(/\r?\n/)
        .map((term) => term.trim())
        .filter(Boolean);

    if (organizerTerms?.length) {
        return organizerTerms;
    }

    return [
        "All sales are final. Tickets are non-refundable and non-transferable unless the organizer cancels the event.",
        "Participants must follow venue safety, security, and operational guidelines.",
        "Late entry is at the discretion of the venue team.",
        "Please arrive at least 25 minutes before the scheduled time.",
        "You must present the issued ticket QR code at check-in.",
        "Carry a valid photo ID when attending the event.",
    ];
};

const formatDate = (value) => {
    if (!value) {
        return "Date to be announced";
    }

    return new Intl.DateTimeFormat("en-IN", {
        day: "2-digit",
        month: "short",
        year: "numeric",
    }).format(new Date(value));
};

const formatTime = (value) => {
    const [hour = "00", minute = "00"] = String(value).split(":");
    return new Intl.DateTimeFormat("en-IN", {
        hour: "2-digit",
        minute: "2-digit",
    }).format(new Date(2026, 0, 1, Number(hour), Number(minute)));
};

export default PublicEvent;
