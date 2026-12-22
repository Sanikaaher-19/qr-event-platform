import React, { useEffect, useState } from "react";
import { Link, useNavigate, useParams } from "react-router-dom";

import { eventService } from "../../services/eventService";

import {
    registerAttendee,
    login
} from "../../services/authService";

import { useAuth } from "../../context/AuthContext";


// ======================================================
// BACKEND URL
// ======================================================

const BACKEND_URL = "https://main-qr-event-platform-sanikas-workspace.light-cloud.io";


// ======================================================
// POSTER URL HELPER
// ======================================================

const resolvePosterUrl = (posterUrl) => {

    if (!posterUrl) {
        return "";
    }

    // If already a complete URL
    if (
        posterUrl.startsWith("http://") ||
        posterUrl.startsWith("https://")
    ) {
        return posterUrl;
    }

    // Backend stores:
    // /uploads/events/filename.png

    if (posterUrl.startsWith("/")) {
        return `${BACKEND_URL}${posterUrl}`;
    }

    return `${BACKEND_URL}/${posterUrl}`;
};


// ======================================================
// COMPONENT
// ======================================================

const EventRegistration = () => {

    const { slug } = useParams();
    const navigate = useNavigate();

    const {
        user,
        loginUser
    } = useAuth();


    // ==================================================
    // STATES
    // ==================================================

    const [event, setEvent] = useState(null);

    const [loading, setLoading] = useState(true);
    const [submitting, setSubmitting] = useState(false);

    const [error, setError] = useState("");
    const [success, setSuccess] = useState("");


    const [form, setForm] = useState({
        name: "",
        email: "",
        phone: "",
        quantity: 1,

        members: [
            {
                name: "",
            },
        ],
    });


    const [showSignup, setShowSignup] =
        useState(false);

    const [signupSubmitting, setSignupSubmitting] =
        useState(false);

    const [signupError, setSignupError] =
        useState("");


    const [signupForm, setSignupForm] = useState({
        name: "",
        email: "",
        phone: "",
        password: "",
    });


    // ==================================================
    // LOAD EVENT
    // ==================================================

    useEffect(() => {

        loadEvent();

    }, [slug]);


    const loadEvent = async () => {

        try {

            setLoading(true);
            setError("");

            const response =
                await eventService.get(slug);


            console.log(
                "================================"
            );

            console.log(
                "PUBLIC EVENT RESPONSE:",
                response
            );

            console.log(
                "POSTER URL:",
                response?.posterUrl
            );

            console.log(
                "RESOLVED POSTER URL:",
                resolvePosterUrl(
                    response?.posterUrl
                )
            );

            console.log(
                "================================"
            );


            setEvent(response);

        } catch (err) {

            console.error(
                "Load Event Error:",
                err
            );


            const message =
                err?.response?.data?.message ||
                err?.response?.data?.error ||
                err?.message ||
                "Unable to load event.";


            setError(message);

        } finally {

            setLoading(false);

        }
    };


    // ==================================================
    // AUTO FILL LOGGED-IN USER
    // ==================================================

    useEffect(() => {

        if (!user) {
            return;
        }


        setForm((prev) => ({

            ...prev,

            name:
                user.name ||
                user.fullName ||
                prev.name,

            email:
                user.email ||
                prev.email,

            phone:
                user.phone ||
                prev.phone,

        }));

    }, [user]);


    // ==================================================
    // FORM CHANGE
    // ==================================================

    const handleChange = (e) => {

        const {
            name,
            value
        } = e.target;


        setForm((prev) => ({

            ...prev,

            [name]: value,

        }));

    };


    // ==================================================
    // QUANTITY CHANGE
    // ==================================================

    const handleQuantityChange = (e) => {

        let quantity =
            Number(e.target.value);


        if (quantity < 1) {

            quantity = 1;

        }


        if (event?.availableSeats) {

            quantity = Math.min(
                quantity,
                event.availableSeats
            );

        }


        setForm((prev) => {

            const oldMembers =
                prev.members || [];


            const newMembers = [];


            for (
                let i = 0;
                i < quantity;
                i++
            ) {

                newMembers.push({

                    name:
                        oldMembers[i]?.name ||
                        "",

                });

            }


            return {

                ...prev,

                quantity,

                members: newMembers,

            };

        });

    };


    // ==================================================
    // MEMBER CHANGE
    // ==================================================

    const handleMemberChange = (
        index,
        value
    ) => {

        setForm((prev) => {

            const members =
                [...prev.members];


            members[index] = {

                ...members[index],

                name: value,

            };


            return {

                ...prev,

                members,

            };

        });

    };


    // ==================================================
    // SIGNUP FORM CHANGE
    // ==================================================

    const handleSignupChange = (e) => {

        const {
            name,
            value
        } = e.target;


        setSignupForm((prev) => ({

            ...prev,

            [name]: value,

        }));

    };


    // ==================================================
    // VALIDATE REGISTRATION
    // ==================================================

    const validateRegistrationForm = () => {

        if (!event) {

            setError(
                "Event information is missing."
            );

            return false;

        }


        if (!form.name.trim()) {

            setError(
                "Please enter your name."
            );

            return false;

        }


        if (!form.email.trim()) {

            setError(
                "Please enter your email."
            );

            return false;

        }


        if (!form.phone.trim()) {

            setError(
                "Please enter your phone number."
            );

            return false;

        }


        if (
            !form.quantity ||
            form.quantity < 1
        ) {

            setError(
                "Please select at least one ticket."
            );

            return false;

        }


        for (
            let i = 0;
            i < form.members.length;
            i++
        ) {

            if (
                !form.members[i].name.trim()
            ) {

                setError(
                    `Please enter ticket holder ${
                        i + 1
                    } name.`
                );

                return false;

            }

        }


        return true;

    };


    // ==================================================
    // COMPLETE REGISTRATION
    // ==================================================

    const completeEventRegistration =
        async () => {

            try {

                setSubmitting(true);

                setError("");

                setSuccess("");


                const response =
                    await eventService.register({

                        eventId:
                            event.id,

                        attendeeName:
                            form.name
                                .trim(),

                        attendeeEmail:
                            form.email
                                .trim()
                                .toLowerCase(),

                        attendeePhone:
                            form.phone
                                .trim(),

                        ticketQuantity:
                            Number(
                                form.quantity
                            ),

                        ticketHolders:
                            form.members.map(
                                (member) => ({

                                    name:
                                        member.name
                                            .trim(),

                                })
                            ),

                    });


                console.log(
                    "REGISTRATION RESPONSE:",
                    response
                );


                const registrationId =
                    response?.registrationId;


                if (!registrationId) {

                    throw new Error(
                        "Registration was created but registration ID was not returned."
                    );

                }


                // ======================================
                // PAID EVENT
                // ======================================

                if (
                    event.eventType ===
                    "PAID"
                ) {

                    const attendeeId =
                        user?.id ||
                        user?._id ||
                        user?.userId ||
                        user?.attendeeId ||
                        localStorage.getItem(
                            "attendeeId"
                        ) ||
                        null;


                    console.log(
                        "======================================"
                    );

                    console.log(
                        "PAID EVENT PAYMENT REDIRECT"
                    );

                    console.log(
                        "USER:",
                        user
                    );

                    console.log(
                        "ATTENDEE ID:",
                        attendeeId
                    );

                    console.log(
                        "REGISTRATION ID:",
                        registrationId
                    );

                    console.log(
                        "EVENT ID:",
                        event.id
                    );

                    console.log(
                        "======================================"
                    );


                    if (!attendeeId) {

                        throw new Error(
                            "Attendee ID is missing after login. Please login again."
                        );

                    }


                    navigate(
                        "/payment",
                        {
                            state: {

                                event:
                                    event,

                                registrationId:
                                    registrationId,

                                attendeeId:
                                    attendeeId,

                            }
                        }
                    );


                    return;

                }


                // ======================================
                // FREE EVENT
                // ======================================

                setSuccess(
                    response?.message ||
                    "Registration confirmed. Your QR tickets are available in My Tickets."
                );


            } catch (err) {

                console.error(
                    "Registration Error:",
                    err
                );


                const backendMessage =
                    err?.response?.data?.message ||
                    err?.response?.data?.error ||
                    err?.message;


                setError(
                    backendMessage ||
                    "Unable to complete registration."
                );


            } finally {

                setSubmitting(false);

            }

        };


    // ==================================================
    // SUBMIT REGISTRATION
    // ==================================================

    const handleSubmit = async (e) => {

        e.preventDefault();


        setError("");
        setSuccess("");


        const valid =
            validateRegistrationForm();


        if (!valid) {
            return;
        }


        const token =
            localStorage.getItem("token");


        // ==============================================
        // NOT LOGGED IN
        // ==============================================

        if (!token) {

            setSignupError("");


            setSignupForm({

                name:
                    form.name.trim(),

                email:
                    form.email
                        .trim()
                        .toLowerCase(),

                phone:
                    form.phone.trim(),

                password:
                    "",

            });


            setShowSignup(true);


            return;

        }


        await completeEventRegistration();

    };


    // ==================================================
    // SIGNUP
    // ==================================================

    const handleSignupSubmit =
        async (e) => {

            e.preventDefault();


            setSignupError("");


            if (
                !signupForm.name.trim()
            ) {

                setSignupError(
                    "Please enter your name."
                );

                return;

            }


            if (
                !signupForm.email.trim()
            ) {

                setSignupError(
                    "Please enter your email."
                );

                return;

            }


            if (
                !signupForm.phone.trim()
            ) {

                setSignupError(
                    "Please enter your phone number."
                );

                return;

            }


            if (
                !signupForm.password
            ) {

                setSignupError(
                    "Please create a password."
                );

                return;

            }


            if (
                signupForm.password.length < 6
            ) {

                setSignupError(
                    "Password must be at least 6 characters."
                );

                return;

            }


            try {

                setSignupSubmitting(true);


                const registerData = {

                    name:
                        signupForm.name
                            .trim(),

                    email:
                        signupForm.email
                            .trim()
                            .toLowerCase(),

                    phone:
                        signupForm.phone
                            .trim(),

                    password:
                        signupForm.password,

                };


                console.log(
                    "ATTENDEE SIGNUP DATA:",
                    {
                        ...registerData,
                        password: "***"
                    }
                );


                // ======================================
                // REGISTER
                // ======================================

                await registerAttendee(
                    registerData
                );


                console.log(
                    "ATTENDEE ACCOUNT CREATED"
                );


                // ======================================
                // AUTO LOGIN
                // ======================================

                const loginResponse =
                    await login({

                        email:
                            registerData.email,

                        password:
                            registerData.password,

                    });


                console.log(
                    "AUTO LOGIN RESPONSE:",
                    loginResponse
                );


                loginUser(
                    loginResponse
                );


                console.log(
                    "ATTENDEE AUTO LOGIN SUCCESS"
                );


                setShowSignup(false);


                // ======================================
                // CONTINUE REGISTRATION
                // ======================================

                await completeEventRegistration();


            } catch (err) {

                console.error(
                    "Signup Error:",
                    err
                );


                const backendMessage =
                    err?.response?.data?.message ||
                    err?.response?.data?.error ||
                    err?.message;


                setSignupError(
                    backendMessage ||
                    "Unable to create account. Please try again."
                );


            } finally {

                setSignupSubmitting(false);

            }

        };


    // ==================================================
    // LOADING
    // ==================================================

    if (loading) {

        return (

            <div style={styles.centerPage}>

                <div style={styles.loader}>

                    Loading event...

                </div>

            </div>

        );

    }


    // ==================================================
    // EVENT NOT FOUND
    // ==================================================

    if (!event) {

        return (

            <div style={styles.centerPage}>

                <div style={styles.errorCard}>

                    <h2>
                        Event not found
                    </h2>

                    <p>

                        {error ||
                            "This event is unavailable."}

                    </p>


                    <Link
                        to="/events"
                        style={styles.backButton}
                    >
                        Back to Events
                    </Link>

                </div>

            </div>

        );

    }


    // ==================================================
    // EVENT CALCULATIONS
    // ==================================================

    const isPaid =
        event.eventType === "PAID";

    const isClosed = event.status === "COMPLETED";

    const ticketPrice =
        Number(
            event.tickitPrice || 0
        );


    const totalAmount =
        isPaid
            ? ticketPrice *
              Number(
                  form.quantity || 1
              )
            : 0;


    // ==================================================
    // FINAL UI
    // ==================================================

    return (

        <div style={styles.page}>

            <div style={styles.container}>


                {/* ======================================
                    EVENT HEADER
                ====================================== */}

                <div style={styles.eventHeader}>


                    {/* ==================================
                        POSTER
                    ================================== */}

                    {event.posterUrl ? (

                        <img
                            src={
                                resolvePosterUrl(
                                    event.posterUrl
                                )
                            }

                            alt={event.name}

                            style={styles.poster}

                            onLoad={() => {

                                console.log(
                                    "================================"
                                );

                                console.log(
                                    "✅ POSTER LOADED SUCCESSFULLY"
                                );

                                console.log(
                                    "Poster URL:",
                                    event.posterUrl
                                );

                                console.log(
                                    "Final URL:",
                                    resolvePosterUrl(
                                        event.posterUrl
                                    )
                                );

                                console.log(
                                    "================================"
                                );

                            }}

                            onError={(e) => {

                                console.error(
                                    "================================"
                                );

                                console.error(
                                    "❌ POSTER FAILED TO LOAD"
                                );

                                console.error(
                                    "Original URL:",
                                    event.posterUrl
                                );

                                console.error(
                                    "Final URL:",
                                    resolvePosterUrl(
                                        event.posterUrl
                                    )
                                );

                                console.error(
                                    "================================"
                                );


                                // Show placeholder
                                e.currentTarget.style.display =
                                    "none";

                            }}
                        />

                    ) : (

                        <div
                            style={
                                styles.posterPlaceholder
                            }
                        >
                            EVENT
                        </div>

                    )}


                    {/* ==================================
                        EVENT INFO
                    ================================== */}

                    <div style={styles.eventInfo}>

                        <h1 style={styles.title}>

                            {event.name}

                        </h1>


                        {event.description && (

                            <p
                                style={
                                    styles.description
                                }
                            >

                                {event.description}

                            </p>

                        )}


                        <div
                            style={
                                styles.infoGrid
                            }
                        >

                            <div>

                                📅{" "}

                                {
                                    event.date ||
                                    "Date not available"
                                }

                            </div>


                            <div>

                                🕐{" "}

                                {
                                    event.time ||
                                    "Time not available"
                                }

                            </div>


                            <div>

                                📍{" "}

                                {
                                    event.location ||
                                    "Location not available"
                                }

                            </div>


                            <div>

                                🎟️{" "}

                                {
                                    event.availableSeats ??
                                    0
                                }{" "}

                                seats available

                            </div>

                        </div>


                        <div
                            style={{
                                ...styles.typeBadge,

                                background:
                                    isPaid
                                        ? "#fff0d6"
                                        : "#e9f8ee",

                                color:
                                    isPaid
                                        ? "#a15c00"
                                        : "#1d7a42",

                            }}
                        >

                            {isPaid
                                ? `PAID • ₹${ticketPrice.toFixed(
                                    2
                                )}`
                                : "FREE EVENT"}

                        </div>

                    </div>

                </div>


                {/* ======================================
                    REGISTRATION CARD
                ====================================== */}

                <div style={styles.card}>

                    <h2
                        style={
                            styles.cardTitle
                        }
                    >

                        Register for Event

                    </h2>


                    <p
                        style={
                            styles.cardSubtitle
                        }
                    >

                        Enter your details to continue.

                    </p>


                    {/* ERROR */}

                    {error && (

                        <div
                            style={
                                styles.errorMessage
                            }
                        >

                            {error}

                        </div>

                    )}


                    {/* SUCCESS */}

                    {success && (

                        <div
                            style={
                                styles.successMessage
                            }
                        >

                            <strong>
                                Registration successful!
                            </strong>


                            <p>
                                {success}
                            </p>


                            <Link
                                to="/my-tickets"
                                style={
                                    styles.ticketButton
                                }
                            >
                                Go to My Tickets
                            </Link>

                        </div>

                    )}


                    {/* FORM */}

                    {isClosed && !success && (
                        <p role="status">
                            Registration is closed because the event date has passed.
                        </p>
                    )}

                    {!success && !isClosed && (

                        <form
                            onSubmit={
                                handleSubmit
                            }
                        >


                            {/* NAME */}

                            <div
                                style={
                                    styles.formGroup
                                }
                            >

                                <label
                                    style={
                                        styles.label
                                    }
                                >
                                    Full Name
                                </label>


                                <input
                                    type="text"
                                    name="name"
                                    value={form.name}
                                    onChange={
                                        handleChange
                                    }
                                    placeholder="Enter your full name"
                                    style={
                                        styles.input
                                    }
                                    disabled={
                                        submitting
                                    }
                                />

                            </div>


                            {/* EMAIL */}

                            <div
                                style={
                                    styles.formGroup
                                }
                            >

                                <label
                                    style={
                                        styles.label
                                    }
                                >
                                    Email
                                </label>


                                <input
                                    type="email"
                                    name="email"
                                    value={form.email}
                                    onChange={
                                        handleChange
                                    }
                                    placeholder="Enter your email"
                                    style={
                                        styles.input
                                    }
                                    disabled={
                                        submitting
                                    }
                                />

                            </div>


                            {/* PHONE */}

                            <div
                                style={
                                    styles.formGroup
                                }
                            >

                                <label
                                    style={
                                        styles.label
                                    }
                                >
                                    Phone Number
                                </label>


                                <input
                                    type="tel"
                                    name="phone"
                                    value={form.phone}
                                    onChange={
                                        handleChange
                                    }
                                    placeholder="Enter phone number"
                                    style={
                                        styles.input
                                    }
                                    disabled={
                                        submitting
                                    }
                                />

                            </div>


                            {/* QUANTITY */}

                            <div
                                style={
                                    styles.formGroup
                                }
                            >

                                <label
                                    style={
                                        styles.label
                                    }
                                >
                                    Number of Tickets
                                </label>


                                <select
                                    value={
                                        form.quantity
                                    }
                                    onChange={
                                        handleQuantityChange
                                    }
                                    style={
                                        styles.input
                                    }
                                    disabled={
                                        submitting
                                    }
                                >

                                    {Array.from(
                                        {
                                            length:
                                                Math.min(
                                                    event.availableSeats ||
                                                        1,
                                                    10
                                                ),
                                        },
                                        (_, index) =>
                                            index + 1
                                    ).map(
                                        (number) => (

                                            <option
                                                key={
                                                    number
                                                }
                                                value={
                                                    number
                                                }
                                            >

                                                {number}

                                            </option>

                                        )
                                    )}

                                </select>

                            </div>


                            {/* TICKET HOLDERS */}

                            <div
                                style={
                                    styles.holderSection
                                }
                            >

                                <h3
                                    style={
                                        styles.holderTitle
                                    }
                                >
                                    Ticket Holder Details
                                </h3>


                                <p
                                    style={
                                        styles.holderSubtitle
                                    }
                                >

                                    Enter the name of each person
                                    attending the event.

                                </p>


                                {form.members.map(
                                    (
                                        member,
                                        index
                                    ) => (

                                        <div
                                            key={index}
                                            style={
                                                styles.formGroup
                                            }
                                        >

                                            <label
                                                style={
                                                    styles.label
                                                }
                                            >

                                                Ticket Holder{" "}
                                                {index + 1}

                                            </label>


                                            <input
                                                type="text"
                                                value={
                                                    member.name
                                                }
                                                onChange={
                                                    (e) =>
                                                        handleMemberChange(
                                                            index,
                                                            e.target.value
                                                        )
                                                }
                                                placeholder={`Enter holder ${
                                                    index + 1
                                                } name`}
                                                style={
                                                    styles.input
                                                }
                                                disabled={
                                                    submitting
                                                }
                                            />

                                        </div>

                                    )
                                )}

                            </div>


                            {/* PRICE */}

                            {isPaid && (

                                <div
                                    style={
                                        styles.priceSummary
                                    }
                                >

                                    <div
                                        style={
                                            styles.priceSummaryRow
                                        }
                                    >

                                        <span>
                                            Ticket Price
                                        </span>


                                        <strong>

                                            ₹
                                            {ticketPrice.toFixed(
                                                2
                                            )}

                                        </strong>

                                    </div>


                                    <div
                                        style={
                                            styles.priceSummaryRow
                                        }
                                    >

                                        <span>
                                            Quantity
                                        </span>


                                        <strong>
                                            {form.quantity}
                                        </strong>

                                    </div>


                                    <div
                                        style={
                                            styles.totalRow
                                        }
                                    >

                                        <span>
                                            Total Amount
                                        </span>


                                        <strong>

                                            ₹
                                            {totalAmount.toFixed(
                                                2
                                            )}

                                        </strong>

                                    </div>

                                </div>

                            )}


                            {/* SUBMIT */}

                            <button
                                type="submit"
                                disabled={
                                    submitting
                                }
                                style={{
                                    ...styles.submitButton,

                                    opacity:
                                        submitting
                                            ? 0.7
                                            : 1,

                                    cursor:
                                        submitting
                                            ? "not-allowed"
                                            : "pointer",
                                }}
                            >

                                {submitting
                                    ? "Processing..."
                                    : isPaid
                                        ? `Continue to Payment • ₹${totalAmount.toFixed(
                                            2
                                        )}`
                                        : "Confirm Registration"}

                            </button>


                            {isPaid && (

                                <p
                                    style={
                                        styles.secureNote
                                    }
                                >

                                    🔒 You will be redirected to
                                    secure Razorpay checkout after
                                    registration.

                                </p>

                            )}

                        </form>

                    )}

                </div>

            </div>


            {/* ==========================================
                SIGNUP MODAL
            ========================================== */}

            {showSignup && !isClosed && (

                <div
                    style={
                        styles.modalOverlay
                    }
                >

                    <div
                        style={
                            styles.signupModal
                        }
                    >


                        {/* CLOSE */}

                        <button
                            type="button"
                            onClick={() => {

                                if (
                                    signupSubmitting
                                ) {
                                    return;
                                }


                                setShowSignup(
                                    false
                                );

                                setSignupError(
                                    ""
                                );

                            }}
                            style={
                                styles.closeButton
                            }
                        >
                            ×
                        </button>


                        {/* HEADER */}

                        <div
                            style={
                                styles.signupHeader
                            }
                        >

                            <div
                                style={
                                    styles.signupIcon
                                }
                            >
                                ✨
                            </div>


                            <h2
                                style={
                                    styles.signupTitle
                                }
                            >
                                Create Your Account
                            </h2>


                            <p
                                style={
                                    styles.signupSubtitle
                                }
                            >

                                Create an attendee account to continue
                                with your event registration.

                            </p>

                        </div>


                        {/* SIGNUP ERROR */}

                        {signupError && (

                            <div
                                style={
                                    styles.signupError
                                }
                            >

                                {signupError}

                            </div>

                        )}


                        {/* SIGNUP FORM */}

                        <form
                            onSubmit={
                                handleSignupSubmit
                            }
                        >


                            {/* NAME */}

                            <div
                                style={
                                    styles.formGroup
                                }
                            >

                                <label
                                    style={
                                        styles.label
                                    }
                                >
                                    Full Name
                                </label>


                                <input
                                    type="text"
                                    name="name"
                                    value={
                                        signupForm.name
                                    }
                                    onChange={
                                        handleSignupChange
                                    }
                                    placeholder="Enter your full name"
                                    style={
                                        styles.input
                                    }
                                    disabled={
                                        signupSubmitting
                                    }
                                />

                            </div>


                            {/* EMAIL */}

                            <div
                                style={
                                    styles.formGroup
                                }
                            >

                                <label
                                    style={
                                        styles.label
                                    }
                                >
                                    Email
                                </label>


                                <input
                                    type="email"
                                    name="email"
                                    value={
                                        signupForm.email
                                    }
                                    onChange={
                                        handleSignupChange
                                    }
                                    placeholder="Enter your email"
                                    style={
                                        styles.input
                                    }
                                    disabled={
                                        signupSubmitting
                                    }
                                />

                            </div>


                            {/* PHONE */}

                            <div
                                style={
                                    styles.formGroup
                                }
                            >

                                <label
                                    style={
                                        styles.label
                                    }
                                >
                                    Phone Number
                                </label>


                                <input
                                    type="tel"
                                    name="phone"
                                    value={
                                        signupForm.phone
                                    }
                                    onChange={
                                        handleSignupChange
                                    }
                                    placeholder="Enter phone number"
                                    style={
                                        styles.input
                                    }
                                    disabled={
                                        signupSubmitting
                                    }
                                />

                            </div>


                            {/* PASSWORD */}

                            <div
                                style={
                                    styles.formGroup
                                }
                            >

                                <label
                                    style={
                                        styles.label
                                    }
                                >
                                    Create Password
                                </label>


                                <input
                                    type="password"
                                    name="password"
                                    value={
                                        signupForm.password
                                    }
                                    onChange={
                                        handleSignupChange
                                    }
                                    placeholder="Create a password"
                                    style={
                                        styles.input
                                    }
                                    disabled={
                                        signupSubmitting
                                    }
                                />


                                <small
                                    style={
                                        styles.passwordHint
                                    }
                                >

                                    Minimum 6 characters

                                </small>

                            </div>


                            {/* SIGNUP BUTTON */}

                            <button
                                type="submit"
                                disabled={
                                    signupSubmitting
                                }
                                style={{

                                    ...styles.signupButton,

                                    opacity:
                                        signupSubmitting
                                            ? 0.7
                                            : 1,

                                    cursor:
                                        signupSubmitting
                                            ? "not-allowed"
                                            : "pointer",

                                }}
                            >

                                {signupSubmitting
                                    ? "Creating Account..."
                                    : "Create Account & Continue"}

                            </button>


                            <p
                                style={
                                    styles.signupFooter
                                }
                            >

                                Your account will be used to manage
                                your EventFlow tickets.

                            </p>

                        </form>

                    </div>

                </div>

            )}

        </div>

    );

};


// ======================================================
// STYLES
// ======================================================

const styles = {

    page: {

        minHeight: "100vh",

        background:
            "linear-gradient(135deg, #fffaf0 0%, #ffffff 55%, #fff3d6 100%)",

        padding: "40px 20px",

        boxSizing: "border-box",

    },


    container: {

        width: "100%",

        maxWidth: "1000px",

        margin: "0 auto",

    },


    centerPage: {

        minHeight: "100vh",

        display: "flex",

        alignItems: "center",

        justifyContent: "center",

        padding: "30px",

        background: "#fffaf0",

    },


    loader: {

        fontSize: "18px",

        color: "#555",

    },


    errorCard: {

        width: "100%",

        maxWidth: "500px",

        background: "#fff",

        borderRadius: "18px",

        padding: "35px",

        textAlign: "center",

        boxShadow:
            "0 10px 30px rgba(0,0,0,0.08)",

    },


    backButton: {

        display: "inline-block",

        marginTop: "20px",

        padding: "12px 20px",

        borderRadius: "10px",

        background: "#c51b20",

        color: "#fff",

        textDecoration: "none",

    },


    eventHeader: {

        display: "flex",

        gap: "25px",

        alignItems: "center",

        background: "#fff",

        borderRadius: "20px",

        padding: "25px",

        marginBottom: "25px",

        boxShadow:
            "0 10px 30px rgba(0,0,0,0.06)",

    },


    poster: {

        width: "220px",

        height: "150px",

        objectFit: "contain",

        objectPosition: "center",

        background: "#f3eee4",

        borderRadius: "14px",

        display: "block",

        flexShrink: 0,

    },


    posterPlaceholder: {

        width: "220px",

        height: "150px",

        borderRadius: "14px",

        background: "#f1dfb6",

        display: "flex",

        alignItems: "center",

        justifyContent: "center",

        fontWeight: "700",

        color: "#7c5a19",

        flexShrink: 0,

    },


    eventInfo: {

        flex: 1,

    },


    title: {

        margin: "0 0 10px",

        fontSize: "30px",

        color: "#2c2520",

    },


    description: {

        color: "#666",

        lineHeight: "1.6",

        marginBottom: "15px",

    },


    infoGrid: {

        display: "grid",

        gridTemplateColumns:
            "repeat(auto-fit, minmax(180px, 1fr))",

        gap: "10px",

        color: "#555",

        fontSize: "14px",

    },


    typeBadge: {

        display: "inline-block",

        marginTop: "15px",

        padding: "7px 12px",

        borderRadius: "20px",

        fontSize: "13px",

        fontWeight: "700",

    },


    card: {

        background: "#fff",

        borderRadius: "20px",

        padding: "30px",

        boxShadow:
            "0 10px 30px rgba(0,0,0,0.06)",

    },


    cardTitle: {

        margin: "0",

        fontSize: "26px",

        color: "#2c2520",

    },


    cardSubtitle: {

        color: "#777",

        marginTop: "8px",

        marginBottom: "25px",

    },


    formGroup: {

        marginBottom: "18px",

    },


    label: {

        display: "block",

        marginBottom: "7px",

        fontWeight: "600",

        color: "#38312c",

    },


    input: {

        width: "100%",

        padding: "13px 14px",

        border: "1px solid #ddd",

        borderRadius: "10px",

        fontSize: "15px",

        boxSizing: "border-box",

        outline: "none",

        background: "#fff",

    },


    holderSection: {

        marginTop: "25px",

        paddingTop: "20px",

        borderTop: "1px solid #eee",

    },


    holderTitle: {

        margin: "0",

        color: "#302a26",

    },


    holderSubtitle: {

        color: "#777",

        fontSize: "14px",

    },


    priceSummary: {

        marginTop: "25px",

        padding: "18px",

        borderRadius: "14px",

        background: "#fff8e8",

        border: "1px solid #f0dfb5",

    },


    priceSummaryRow: {

        display: "flex",

        justifyContent: "space-between",

        marginBottom: "8px",

    },


    totalRow: {

        display: "flex",

        justifyContent: "space-between",

        marginTop: "14px",

        paddingTop: "14px",

        borderTop: "1px solid #e6d6af",

        fontSize: "18px",

    },


    submitButton: {

        width: "100%",

        marginTop: "25px",

        padding: "15px",

        border: "none",

        borderRadius: "12px",

        background: "#c51b20",

        color: "#fff",

        fontSize: "16px",

        fontWeight: "700",

    },


    secureNote: {

        textAlign: "center",

        color: "#777",

        fontSize: "13px",

        marginTop: "12px",

    },


    errorMessage: {

        background: "#fff0f0",

        color: "#b42318",

        border: "1px solid #f2b8b5",

        borderRadius: "10px",

        padding: "12px",

        marginBottom: "20px",

    },


    successMessage: {

        background: "#eefaf1",

        color: "#246b3a",

        border: "1px solid #b7dfc2",

        borderRadius: "12px",

        padding: "18px",

    },


    ticketButton: {

        display: "inline-block",

        marginTop: "10px",

        padding: "10px 16px",

        background: "#c51b20",

        color: "#fff",

        borderRadius: "9px",

        textDecoration: "none",

    },


    modalOverlay: {

        position: "fixed",

        top: 0,

        left: 0,

        right: 0,

        bottom: 0,

        background:
            "rgba(0,0,0,0.55)",

        display: "flex",

        alignItems: "center",

        justifyContent: "center",

        padding: "20px",

        zIndex: 9999,

        boxSizing: "border-box",

    },


    signupModal: {

        position: "relative",

        width: "100%",

        maxWidth: "480px",

        maxHeight: "90vh",

        overflowY: "auto",

        background: "#fff",

        borderRadius: "20px",

        padding: "30px",

        boxSizing: "border-box",

        boxShadow:
            "0 20px 60px rgba(0,0,0,0.20)",

    },


    closeButton: {

        position: "absolute",

        top: "12px",

        right: "15px",

        width: "35px",

        height: "35px",

        border: "none",

        background: "#f5f5f5",

        borderRadius: "50%",

        fontSize: "24px",

        lineHeight: "30px",

        cursor: "pointer",

        color: "#555",

    },


    signupHeader: {

        textAlign: "center",

        marginBottom: "25px",

        paddingTop: "5px",

    },


    signupIcon: {

        width: "52px",

        height: "52px",

        margin: "0 auto 12px",

        borderRadius: "50%",

        background: "#fff3d6",

        display: "flex",

        alignItems: "center",

        justifyContent: "center",

        fontSize: "25px",

    },


    signupTitle: {

        margin: "0",

        fontSize: "25px",

        color: "#2c2520",

    },


    signupSubtitle: {

        margin: "8px 0 0",

        color: "#777",

        fontSize: "14px",

        lineHeight: "1.5",

    },


    signupError: {

        background: "#fff0f0",

        color: "#b42318",

        border:
            "1px solid #f2b8b5",

        borderRadius: "10px",

        padding: "12px",

        marginBottom: "18px",

        fontSize: "14px",

    },


    passwordHint: {

        display: "block",

        marginTop: "6px",

        color: "#888",

        fontSize: "12px",

    },


    signupButton: {

        width: "100%",

        padding: "14px",

        border: "none",

        borderRadius: "11px",

        background: "#c51b20",

        color: "#fff",

        fontSize: "15px",

        fontWeight: "700",

        marginTop: "5px",

    },


    signupFooter: {

        textAlign: "center",

        color: "#888",

        fontSize: "12px",

        margin: "14px 0 0",

        lineHeight: "1.5",

    },

};


export default EventRegistration;