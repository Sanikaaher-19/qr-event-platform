import { useEffect, useMemo, useState } from "react";
import { Link, useSearchParams } from "react-router-dom";
import { eventService } from "../services/eventService";
import { resolveEventImageUrl } from "../utils/imageUrl";

const categories = ["All", "Music", "Plays", "Comedy", "Workshops"];

const unwrapEvents = (response) => {
    if (Array.isArray(response)) return response;
    if (Array.isArray(response?.data)) return response.data;
    return [];
};

const eventDate = (event) =>
    event.date || event.startDate || event.startAt || event.startsAt;

const formatDate = (value) => {
    if (!value) return "Date to be announced";

    const date = new Date(value);
    if (Number.isNaN(date.getTime())) return String(value);

    return new Intl.DateTimeFormat("en-IN", {
        day: "2-digit",
        month: "short",
    }).format(date);
};

const formatTime = (value) => {
    if (!value) return "";

    const raw = String(value);
    const date = new Date(raw);

    if (!Number.isNaN(date.getTime()) && raw.includes("T")) {
        return new Intl.DateTimeFormat("en-IN", {
            hour: "2-digit",
            minute: "2-digit",
        }).format(date);
    }

    return raw.slice(0, 5);
};

const categoryFor = (event) => {
    const haystack = [
        event.category,
        event.eventType,
        event.name,
        event.description,
    ]
        .filter(Boolean)
        .join(" ")
        .toLowerCase();

    if (
        haystack.includes("music") ||
        haystack.includes("concert") ||
        haystack.includes("folk")
    ) {
        return "Music";
    }

    if (
        haystack.includes("play") ||
        haystack.includes("theatre") ||
        haystack.includes("drama")
    ) {
        return "Plays";
    }

    if (
        haystack.includes("comedy") ||
        haystack.includes("standup")
    ) {
        return "Comedy";
    }

    if (
        haystack.includes("workshop") ||
        haystack.includes("walk")
    ) {
        return "Workshops";
    }

    return "Events";
};

const venueFor = (event) =>
    event.venueName ||
    event.location ||
    "Venue to be announced";

const priceFor = (event) => {
    const amount = Number(
        event.tickitPrice ??
        event.ticketPrice ??
        event.price ??
        0
    );

    if (!Number.isFinite(amount) || amount <= 0) {
        return "Free";
    }

    return `INR ${amount}`;
};

const eventKey = (event, index) =>
    event.id ||
    event.slug ||
    `${event.name}-${index}`;

const Landing = () => {
    const [events, setEvents] = useState([]);
    const [search, setSearch] = useState("");
    const [loading, setLoading] = useState(true);
    const [error, setError] = useState("");

    const [searchParams, setSearchParams] = useSearchParams();

    const queryCategory = searchParams.get("category");

    const activeCategory = categories.includes(queryCategory)
        ? queryCategory
        : "All";

    useEffect(() => {
        let mounted = true;

        eventService
            .listPublic()
            .then((response) => {
                if (mounted) {
                    setEvents(unwrapEvents(response));
                }
            })
            .catch(() => {
                if (mounted) {
                    setError("Events are temporarily unavailable.");
                }
            })
            .finally(() => {
                if (mounted) {
                    setLoading(false);
                }
            });

        return () => {
            mounted = false;
        };
    }, []);

    const filteredEvents = useMemo(
        () =>
            events.filter((event) => {
                const category = categoryFor(event);

                const matchesCategory =
                    activeCategory === "All" ||
                    category === activeCategory;

                const query = search.trim().toLowerCase();

                const matchesSearch =
                    !query ||
                    [
                        event.name,
                        event.location,
                        event.venueName,
                        event.description,
                        category,
                    ]
                        .filter(Boolean)
                        .some((value) =>
                            String(value)
                                .toLowerCase()
                                .includes(query)
                        );

                return matchesCategory && matchesSearch;
            }),
        [activeCategory, events, search]
    );

    const heroEvents = filteredEvents.slice(0, 3);

    return (
        <main className="discovery-page">

            <section
                className="market-hero"
                aria-label="Trending events"
            >
                {loading && (
                    <div className="event-state hero-state">
                        Loading trending events...
                    </div>
                )}

                {!loading && error && (
                    <div className="event-state event-error hero-state">
                        {error}
                    </div>
                )}

                {!loading &&
                    !error &&
                    heroEvents.length === 0 && (
                        <div className="event-state hero-state">
                            <h3>No published events found</h3>
                            <p>
                                Published events will appear here
                                automatically.
                            </p>
                        </div>
                    )}

                {!loading &&
                    !error &&
                    heroEvents.length > 0 && (
                        <div className="hero-ticket-row">
                            {heroEvents.map((event, index) => (
                                <Link
                                    className={`hero-ticket hero-ticket-${(index % 3) + 1}${resolveEventImageUrl(event) ? " has-poster" : ""}`}
                                    to={`/events/${event.slug}`}
                                    key={`hero-${eventKey(event, index)}`}
                                >
                                    {resolveEventImageUrl(event) ? (
                                        <img
                                            src={resolveEventImageUrl(event)}
                                            alt={event.name || "Event poster"}
                                        />
                                    ) : (
                                        <div className="generated-poster">
                                            <span>
                                                {categoryFor(event)}
                                            </span>

                                            <strong>
                                                {event.name}
                                            </strong>

                                            <small>
                                                {venueFor(event)}
                                            </small>
                                        </div>
                                    )}
                                </Link>
                            ))}
                        </div>
                    )}
            </section>

            <section
                className="event-discovery"
                aria-labelledby="events-heading"
            >
                <div className="discovery-heading-line">
                    <h1 id="events-heading">Promoted</h1>
                    <span aria-hidden="true" />
                </div>

                <div className="discovery-toolbar">

                    <div
                        className="category-bar"
                        role="tablist"
                        aria-label="Event categories"
                    >
                        {categories.map((category) => (
                            <button
                                key={category}
                                className={
                                    activeCategory === category
                                        ? "category-active"
                                        : ""
                                }
                                onClick={() =>
                                    setSearchParams(
                                        category === "All"
                                            ? {}
                                            : { category }
                                    )
                                }
                                type="button"
                                role="tab"
                                aria-selected={
                                    activeCategory === category
                                }
                            >
                                {category}
                            </button>
                        ))}
                    </div>

                    <label className="event-search">
                        <span aria-hidden="true">
                            Search
                        </span>

                        <input
                            value={search}
                            onChange={(event) =>
                                setSearch(event.target.value)
                            }
                            placeholder="Search events or places"
                        />
                    </label>
                </div>

                {!loading &&
                    !error &&
                    filteredEvents.length === 0 && (
                        <div className="event-state">
                            <h3>No matching events</h3>
                            <p>
                                Try another category or search term.
                            </p>
                        </div>
                    )}

                {!loading &&
                    !error &&
                    filteredEvents.length > 0 && (
                        <div className="event-grid">

                            {filteredEvents.map((event, index) => (
                                <Link
                                    className="event-tile"
                                    to={`/events/${event.slug}`}
                                    key={eventKey(event, index)}
                                >

                                    <div
                                        className={`event-poster poster-${categoryFor(
                                            event
                                        ).toLowerCase()}${resolveEventImageUrl(event) ? " has-poster" : ""}`}
                                    >

                                        {resolveEventImageUrl(event) ? (
                                            <img
                                                src={resolveEventImageUrl(event)}
                                                alt={
                                                    event.name ||
                                                    "Event poster"
                                                }
                                            />
                                        ) : (
                                            <>
                                                <span>
                                                    {categoryFor(event)}
                                                </span>

                                                <strong>
                                                    {event.name}
                                                </strong>
                                            </>
                                        )}

                                        <em>
                                            Promoted
                                        </em>
                                    </div>

                                    <div className="event-tile-info">

                                        <p className="event-date">
                                            {formatDate(
                                                eventDate(event)
                                            )}

                                            {formatTime(event.time)
                                                ? `, ${formatTime(
                                                      event.time
                                                  )}`
                                                : ""}
                                        </p>

                                        <h2>
                                            {event.name}
                                        </h2>

                                        <p>
                                            {venueFor(event)}
                                        </p>

                                        <small>
                                            {priceFor(event)}
                                        </small>

                                    </div>
                                </Link>
                            ))}

                        </div>
                    )}
            </section>
        </main>
    );
};

export default Landing;