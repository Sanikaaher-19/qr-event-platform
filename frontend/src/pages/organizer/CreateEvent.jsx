import { useEffect, useState } from "react";
import { Link, useNavigate, useParams } from "react-router-dom";
import { eventService } from "../../services/eventService";
import Sidebar from "../../components/layout/Sidebar";

const CreateEvent = () => {
    const navigate = useNavigate();
    const { eventId } = useParams();

    const isEditing = Boolean(eventId);

    // =========================================================
    // FORM STATE
    // =========================================================

    const [form, setForm] = useState({
        name: "",
        description: "",
        posterUrl: "",
        minimumAge: "",
        termsAndConditions: "",
        genre: "",
        language: "",
        date: "",
        time: "",
        timePeriod: "PM",
        timeZone: "Asia/Kolkata",
        location: "",
        totalSeats: "",
        eventType: "FREE",
        ticketPrice: "0",
    });

    // =========================================================
    // POSTER STATE
    // =========================================================

    const [posterFile, setPosterFile] = useState(null);
    const [posterPreview, setPosterPreview] = useState("");

    // =========================================================
    // PAGE STATE
    // =========================================================

    const [error, setError] = useState("");
    const [saving, setSaving] = useState(false);
    const [loading, setLoading] = useState(isEditing);

    // =========================================================
    // LOAD EVENT FOR EDIT
    // =========================================================

    useEffect(() => {
        if (!isEditing) {
            setLoading(false);
            return;
        }

        console.log("Loading event:", eventId);

        eventService
            .getOrganizerEvent(eventId)
            .then((eventData) => {
                console.log(
                    "Existing event:",
                    eventData
                );

                const clock = toClock12(
                    eventData.time
                );

                setForm({
                    name: eventData.name || "",

                    description:
                        eventData.description || "",

                    posterUrl:
                        eventData.posterUrl || "",

                    minimumAge:
                        eventData.minimumAge ?? "",

                    termsAndConditions:
                        eventData.termsAndConditions || "",

                    genre:
                        eventData.genre || "",

                    language:
                        eventData.language || "",

                    date:
                        eventData.date || "",

                    time:
                        clock.time,

                    timePeriod:
                        clock.period,

                    timeZone:
                        eventData.timeZone || "Asia/Kolkata",

                    location:
                        eventData.location || "",

                    totalSeats:
                        eventData.totalSeats ?? "",

                    eventType:
                        eventData.eventType || "FREE",

                    ticketPrice:
                        eventData.tickitPrice ?? "0",
                });

                // Existing poster
                setPosterPreview(
                    resolvePosterUrl(
                        eventData.posterUrl
                    )
                );

                setPosterFile(null);
            })
            .catch((requestError) => {
                console.error(
                    "Could not load event:",
                    requestError
                );

                const message =
                    requestError.response?.data
                        ?.message ||
                    requestError.message ||
                    "Event could not be loaded.";

                setError(message);
            })
            .finally(() => {
                setLoading(false);
            });
    }, [eventId, isEditing]);

    // =========================================================
    // CLEANUP BLOB URL
    // =========================================================

    useEffect(() => {
        return () => {
            if (
                posterPreview &&
                posterPreview.startsWith("blob:")
            ) {
                URL.revokeObjectURL(
                    posterPreview
                );
            }
        };
    }, [posterPreview]);

    // =========================================================
    // NORMAL INPUT UPDATE
    // =========================================================

    const update = (event) => {
        const {
            name,
            value,
        } = event.target;

        setForm((current) => ({
            ...current,
            [name]: value,
        }));
    };

    // =========================================================
    // POSTER FILE SELECT
    // =========================================================

    const updatePosterFile = (event) => {
        const file =
            event.target.files?.[0];

        if (!file) {
            return;
        }

        console.log(
            "Selected poster:",
            file.name,
            file.type,
            file.size
        );

        // Check image
        if (!file.type.startsWith("image/")) {
            setError(
                "Please select a valid image file for the poster."
            );

            event.target.value = "";

            return;
        }

        // Maximum 2 MB
        if (
            file.size >
            2 * 1024 * 1024
        ) {
            setError(
                "Poster image must be 2 MB or smaller."
            );

            event.target.value = "";

            return;
        }

        setError("");

        // Save actual file
        setPosterFile(file);

        // Local preview
        const previewUrl =
            URL.createObjectURL(file);

        setPosterPreview(previewUrl);

        console.log(
            "Poster ready for upload:",
            file.name
        );
    };

    // =========================================================
    // SUBMIT
    // =========================================================

    const submit = async (event) => {
        event.preventDefault();

        console.log(
            "===================================="
        );

        console.log(
            "1️⃣ EVENT SUBMIT STARTED"
        );

        setError("");
        setSaving(true);

        try {
            // =================================================
            // BUILD EVENT PAYLOAD
            // =================================================

            const payload = {
                ...form,

                time: toClock24(
                    form.time,
                    form.timePeriod
                ),

                minimumAge:
                    form.minimumAge === ""
                        ? null
                        : Number(
                              form.minimumAge
                          ),

                totalSeats:
                    Number(form.totalSeats),

                ticketPrice:
                    form.eventType === "FREE"
                        ? 0
                        : Number(
                              form.ticketPrice
                          ),
            };

            // Frontend-only field
            delete payload.timePeriod;

            /*
             * If a new poster is selected,
             * don't send Base64.
             *
             * The actual File will be sent
             * separately through multipart/form-data.
             */

            if (posterFile) {
                payload.posterUrl = "";
            }

            console.log(
                "2️⃣ EVENT PAYLOAD:",
                payload
            );

            console.log(
                "3️⃣ POSTER FILE:",
                posterFile
            );

            let savedEvent;

            // =================================================
            // CREATE
            // =================================================

            if (!isEditing) {
                console.log(
                    "4️⃣ CREATING EVENT..."
                );

                savedEvent =
                    await eventService.create(
                        payload
                    );

                console.log(
                    "5️⃣ EVENT CREATED:",
                    savedEvent
                );
            }

            // =================================================
            // UPDATE
            // =================================================

            else {
                console.log(
                    "4️⃣ UPDATING EVENT..."
                );

                savedEvent =
                    await eventService.update(
                        eventId,
                        payload
                    );

                console.log(
                    "5️⃣ EVENT UPDATED:",
                    savedEvent
                );
            }

            // =================================================
            // VALIDATE EVENT RESPONSE
            // =================================================

            if (!savedEvent) {
                throw new Error(
                    "Event API returned an empty response."
                );
            }

            if (
                posterFile &&
                !savedEvent.id
            ) {
                console.error(
                    "Event response does not contain ID:",
                    savedEvent
                );

                throw new Error(
                    "Event was saved but its ID was not returned by the server."
                );
            }

            // =================================================
            // UPLOAD POSTER
            // =================================================

            if (posterFile) {
                console.log(
                    "6️⃣ STARTING POSTER UPLOAD..."
                );

                console.log(
                    "Event ID:",
                    savedEvent.id
                );

                console.log(
                    "File:",
                    posterFile.name
                );

                await eventService.uploadPoster(
                    savedEvent.id,
                    posterFile
                );

                console.log(
                    "7️⃣ POSTER UPLOAD COMPLETE"
                );
            } else {
                console.log(
                    "6️⃣ NO NEW POSTER SELECTED"
                );
            }

            // =================================================
            // SUCCESS
            // =================================================

            console.log(
                "8️⃣ EVENT SAVE COMPLETE"
            );

            console.log(
                "===================================="
            );

            setSaving(false);

            navigate(
                "/dashboard/events"
            );
        } catch (requestError) {
            console.error(
                "❌ EVENT SAVE ERROR:",
                requestError
            );

            console.error(
                "❌ RESPONSE:",
                requestError.response
            );

            console.error(
                "❌ RESPONSE DATA:",
                requestError.response?.data
            );

            const data =
                requestError.response?.data;

            let validation = "";

            if (data?.errors) {
                validation =
                    Object.values(
                        data.errors
                    ).join(" ");
            }

            const message =
                validation ||
                data?.message ||
                requestError.message ||
                "Event could not be created.";

            setError(message);

            setSaving(false);
        }
    };

    // =========================================================
    // LOADING
    // =========================================================

    if (loading) {
        return (
            <main className="organizer-dashboard standalone-dashboard-page">
                <Sidebar />

                <section className="dashboard-content">
                    <div className="dashboard-loading">
                        Loading event...
                    </div>
                </section>
            </main>
        );
    }

    // =========================================================
    // UI
    // =========================================================

    return (
        <main className="organizer-dashboard standalone-dashboard-page">

            <Sidebar />

            <section className="dashboard-content">

                {/* BACK */}

                <Link
                    to="/dashboard/events"
                    className="dashboard-back"
                >
                    Back to events
                </Link>

                {/* HEADER */}

                <header className="dashboard-top create-event-heading">

                    <div>
                        <p className="dashboard-kicker">
                            Events
                        </p>

                        <h1>
                            {isEditing
                                ? "Edit event"
                                : "Create a new event"}
                        </h1>

                        <p>
                            {isEditing
                                ? "Update event details and notify attendees who booked tickets."
                                : "Share the details your audience needs to find and attend your event."}
                        </p>

                    </div>

                </header>

                {/* FORM */}

                <form
                    className="event-form-card"
                    onSubmit={submit}
                >

                    {/* ERROR */}

                    {error && (
                        <div className="error-message">
                            {error}
                        </div>
                    )}

                    <div className="event-form-grid">

                        {/* EVENT NAME */}

                        <label className="event-form-wide">

                            Event name

                            <input
                                type="text"
                                name="name"
                                value={form.name}
                                onChange={update}
                                placeholder="e.g. Maharashtra Live Fest"
                                required
                            />

                        </label>

                        {/* POSTER */}

                        <label className="event-form-wide">

                            Poster image

                            <input
                                type="file"
                                accept="image/png,image/jpeg,image/webp,image/jpg"
                                onChange={
                                    updatePosterFile
                                }
                            />

                            <small>
                                JPG, PNG or WEBP • Maximum
                                2 MB
                            </small>

                        </label>

                        {/* POSTER PREVIEW */}

                        {posterPreview && (
                            <div className="event-poster-preview event-form-wide">

                                <img
                                    src={
                                        posterPreview
                                    }
                                    alt="Event poster preview"
                                />

                            </div>
                        )}

                        {/* DESCRIPTION */}

                        <label className="event-form-wide">

                            Description

                            <textarea
                                name="description"
                                value={
                                    form.description
                                }
                                onChange={update}
                                placeholder="Tell people what makes your event special"
                                rows="5"
                                required
                            />

                        </label>

                        {/* GENRE */}

                        <label>

                            Genre

                            <input
                                type="text"
                                name="genre"
                                value={form.genre}
                                onChange={update}
                                placeholder="Music, comedy, workshop"
                            />

                        </label>

                        {/* LANGUAGE */}

                        <label>

                            Language

                            <input
                                type="text"
                                name="language"
                                value={form.language}
                                onChange={update}
                                placeholder="Marathi, Hindi, English"
                            />

                        </label>

                        {/* MINIMUM AGE */}

                        <label>

                            Minimum age

                            <input
                                type="number"
                                min="0"
                                name="minimumAge"
                                value={
                                    form.minimumAge
                                }
                                onChange={update}
                                placeholder="6"
                            />

                        </label>

                        {/* DATE */}

                        <label>

                            Date

                            <input
                                type="date"
                                name="date"
                                value={form.date}
                                onChange={update}
                                required
                            />

                        </label>

                        {/* TIME */}

                        <div className="event-time-row">

                            <label>

                                Time

                                <input
                                    type="time"
                                    name="time"
                                    value={
                                        form.time
                                    }
                                    onChange={update}
                                    required
                                />

                            </label>

                            <label>

                                AM/PM

                                <select
                                    name="timePeriod"
                                    value={
                                        form.timePeriod
                                    }
                                    onChange={update}
                                >

                                    <option value="AM">
                                        AM
                                    </option>

                                    <option value="PM">
                                        PM
                                    </option>

                                </select>

                            </label>

                        </div>

                        <label>

                            Event timezone

                            <select
                                name="timeZone"
                                value={form.timeZone}
                                onChange={update}
                            >
                                <option value="Asia/Kolkata">India (Asia/Kolkata)</option>
                                <option value="Asia/Dubai">UAE (Asia/Dubai)</option>
                                <option value="Europe/London">UK (Europe/London)</option>
                                <option value="America/New_York">US Eastern (America/New_York)</option>
                            </select>

                        </label>

                        {/* LOCATION */}

                        <label className="event-form-wide">

                            Location

                            <input
                                type="text"
                                name="location"
                                value={
                                    form.location
                                }
                                onChange={update}
                                placeholder="Venue name and city"
                                required
                            />

                        </label>

                        {/* TERMS */}

                        <label className="event-form-wide">

                            Terms and conditions

                            <textarea
                                name="termsAndConditions"
                                value={
                                    form.termsAndConditions
                                }
                                onChange={update}
                                placeholder="Add one condition per line. These will appear on the public event page."
                                rows="6"
                            />

                        </label>

                        {/* TOTAL SEATS */}

                        <label>

                            Total seats

                            <input
                                type="number"
                                min="1"
                                name="totalSeats"
                                value={
                                    form.totalSeats
                                }
                                onChange={update}
                                placeholder="200"
                                required
                            />

                        </label>

                        {/* EVENT TYPE */}

                        <fieldset>

                            <legend>
                                Event type
                            </legend>

                            <label className="event-radio">

                                <input
                                    type="radio"
                                    name="eventType"
                                    value="FREE"
                                    checked={
                                        form.eventType ===
                                        "FREE"
                                    }
                                    onChange={update}
                                />

                                Free

                            </label>

                            <label className="event-radio">

                                <input
                                    type="radio"
                                    name="eventType"
                                    value="PAID"
                                    checked={
                                        form.eventType ===
                                        "PAID"
                                    }
                                    onChange={update}
                                />

                                Paid

                            </label>

                        </fieldset>

                        {/* TICKET PRICE */}

                        {form.eventType ===
                            "PAID" && (
                            <label>

                                Ticket price (Rs.)

                                <input
                                    type="number"
                                    min="0"
                                    name="ticketPrice"
                                    value={
                                        form.ticketPrice
                                    }
                                    onChange={
                                        update
                                    }
                                    placeholder="0"
                                />

                            </label>
                        )}

                    </div>

                    {/* ACTIONS */}

                    <div className="event-form-actions">

                        <Link to="/dashboard/events">
                            Cancel
                        </Link>

                        <button
                            type="submit"
                            className="dashboard-create-button"
                            disabled={saving}
                        >

                            {saving
                                ? "Saving..."
                                : isEditing
                                ? "Save Changes"
                                : "Create Event"}

                        </button>

                    </div>

                </form>

            </section>

        </main>
    );
};

// =============================================================
// 24 HOUR → 12 HOUR
// =============================================================

const toClock12 = (value) => {
    if (!value) {
        return {
            time: "",
            period: "PM",
        };
    }

    const [
        rawHour = "0",
        minute = "00",
    ] = String(value).split(":");

    const hour = Number(rawHour);

    const period =
        hour >= 12
            ? "PM"
            : "AM";

    const displayHour =
        hour % 12 || 12;

    return {
        time: `${String(
            displayHour
        ).padStart(2, "0")}:${minute}`,

        period,
    };
};

// =============================================================
// 12 HOUR → 24 HOUR
// =============================================================

const toClock24 = (
    value,
    period
) => {
    const [
        rawHour = "0",
        minute = "00",
    ] = String(value || "").split(":");

    let hour = Number(rawHour);

    if (
        period === "PM" &&
        hour < 12
    ) {
        hour += 12;
    }

    if (
        period === "AM" &&
        hour === 12
    ) {
        hour = 0;
    }

    return `${String(
        hour
    ).padStart(2, "0")}:${minute}`;
};

// =============================================================
// BACKEND POSTER URL
// =============================================================

const resolvePosterUrl = (url) => {
    if (!url) {
        return "";
    }

    // Already usable URL
    if (
        url.startsWith("http://") ||
        url.startsWith("https://") ||
        url.startsWith("blob:") ||
        url.startsWith("data:")
    ) {
        return url;
    }

    const apiUrl =
        import.meta.env.VITE_API_URL ||
        "https://main-qr-event-platform-sanikas-workspace.light-cloud.io/api";

    const backendOrigin =
        apiUrl.replace(
            /\/api\/?$/,
            ""
        );

    return `${backendOrigin}${
        url.startsWith("/")
            ? url
            : `/${url}`
    }`;
};

export default CreateEvent;