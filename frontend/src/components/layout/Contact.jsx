import React, { useState } from "react";

const Contact = () => {

    // =========================================================
    // FORM STATE
    // =========================================================

    const [formData, setFormData] = useState({
        name: "",
        email: "",
        phone: "",
        subject: "",
        message: ""
    });

    const [submitted, setSubmitted] = useState(false);


    // =========================================================
    // HANDLE INPUT CHANGE
    // =========================================================

    const handleChange = (e) => {

        const { name, value } = e.target;

        setFormData((previousData) => ({
            ...previousData,
            [name]: value
        }));

        // User starts typing again
        // so hide previous success message
        setSubmitted(false);
    };


    // =========================================================
    // HANDLE FORM SUBMIT
    // =========================================================

    const handleSubmit = (e) => {

        e.preventDefault();

        console.log("EventFlow Contact Form:", formData);

        setSubmitted(true);

        // Clear form
        setFormData({
            name: "",
            email: "",
            phone: "",
            subject: "",
            message: ""
        });
    };


    // =========================================================
    // JSX
    // =========================================================

    return (

        <main className="contact-page">


            {/* =================================================
                HERO SECTION
            ================================================= */}

            <section className="contact-hero">

                <div className="contact-hero-overlay"></div>

                <div className="contact-hero-content">

                    <p className="contact-eyebrow">
                        EVENTFLOW
                    </p>

                    <h1>
                        Contact Us
                    </h1>

                    <p className="contact-hero-text">
                        Have a question, suggestion or need help
                        with your event? We're here to help.
                    </p>

                </div>

            </section>



            {/* =================================================
                CONTACT INFORMATION CARDS
            ================================================= */}

            <section className="contact-info-section">

                <div className="contact-info-container">


                    {/* EMAIL CARD */}

                    <div className="contact-info-card">

                        <div className="contact-info-icon">
                            <span>✉</span>
                        </div>

                        <div className="contact-info-content">

                            <p className="contact-card-label">
                                EMAIL
                            </p>

                            <h3>
                                hello@eventflow.com
                            </h3>

                            <p>
                                Send us your questions anytime.
                            </p>

                        </div>

                    </div>



                    {/* SUPPORT CARD */}

                    <div className="contact-info-card">

                        <div className="contact-info-icon">
                            <span>?</span>
                        </div>

                        <div className="contact-info-content">

                            <p className="contact-card-label">
                                SUPPORT
                            </p>

                            <h3>
                                Event Support
                            </h3>

                            <p>
                                Need help with your event or ticket?
                            </p>

                        </div>

                    </div>



                    {/* RESPONSE CARD */}

                    <div className="contact-info-card">

                        <div className="contact-info-icon">
                            <span>◷</span>
                        </div>

                        <div className="contact-info-content">

                            <p className="contact-card-label">
                                RESPONSE TIME
                            </p>

                            <h3>
                                Within 24 Hours
                            </h3>

                            <p>
                                We usually respond within one working day.
                            </p>

                        </div>

                    </div>

                </div>

            </section>



            {/* =================================================
                MAIN CONTACT AREA
            ================================================= */}

            <section className="contact-main-section">

                <div className="contact-main-container">


                    {/* =================================================
                        LEFT SIDE
                    ================================================= */}

                    <div className="contact-left">


                        {/* SMALL HEADING */}

                        <p className="contact-section-tag">
                            LET'S CONNECT
                        </p>


                        {/* MAIN HEADING */}

                        <h2 className="contact-main-heading">

                            Let's make your
                            <span> next event </span>
                            memorable.

                        </h2>


                        {/* DESCRIPTION */}

                        <p className="contact-description">

                            Whether you're an organizer planning an event,
                            an attendee facing an issue, or simply curious
                            about EventFlow, feel free to reach out.

                        </p>



                        {/* =================================================
                            MAP STYLE BOX
                        ================================================= */}

                        <div className="eventflow-map">


                            {/* Background */}

                            <div className="map-background"></div>


                            {/* Roads */}

                            <div className="map-road map-road-1"></div>

                            <div className="map-road map-road-2"></div>

                            <div className="map-road map-road-3"></div>

                            <div className="map-road map-road-4"></div>


                            {/* Location */}

                            <div className="eventflow-location">

                                <div className="eventflow-pin">
                                    E
                                </div>

                                <div className="eventflow-location-label">
                                    EventFlow
                                </div>

                            </div>


                            {/* Map Labels */}

                            <span className="map-place map-place-1">
                                EVENT VENUE
                            </span>

                            <span className="map-place map-place-2">
                                CITY CENTRE
                            </span>

                            <span className="map-place map-place-3">
                                EVENT DISTRICT
                            </span>


                            {/* Compass */}

                            <div className="map-compass">
                                N
                            </div>

                        </div>



                        {/* =================================================
                            CONTACT DETAILS
                        ================================================= */}

                        <div className="contact-details">


                            <div className="contact-detail">

                                <div className="detail-symbol">
                                    ✉
                                </div>

                                <div>

                                    <strong>
                                        Email
                                    </strong>

                                    <p>
                                        hello@eventflow.com
                                    </p>

                                </div>

                            </div>



                            <div className="contact-detail">

                                <div className="detail-symbol">
                                    ☎
                                </div>

                                <div>

                                    <strong>
                                        Phone
                                    </strong>

                                    <p>
                                        +91 XXXXX XXXXX
                                    </p>

                                </div>

                            </div>



                            <div className="contact-detail">

                                <div className="detail-symbol">
                                    ◷
                                </div>

                                <div>

                                    <strong>
                                        Working Hours
                                    </strong>

                                    <p>
                                        Monday – Friday, 10 AM – 6 PM
                                    </p>

                                </div>

                            </div>

                        </div>

                    </div>



                    {/* =================================================
                        RIGHT SIDE - FORM
                    ================================================= */}

                    <div className="contact-form-card">


                        {/* FORM HEADER */}

                        <div className="contact-form-header">

                            <p className="contact-section-tag">
                                SEND A MESSAGE
                            </p>

                            <h2>
                                How can we help?
                            </h2>

                            <p>
                                Tell us a little about what you need
                                and we'll get back to you.
                            </p>

                        </div>



                        {/* =================================================
                            SUCCESS MESSAGE
                        ================================================= */}

                        {submitted && (

                            <div className="contact-success">

                                <div className="success-icon">
                                    ✓
                                </div>

                                <div>

                                    <strong>
                                        Message sent successfully!
                                    </strong>

                                    <p>
                                        Thank you for contacting EventFlow.
                                    </p>

                                </div>

                            </div>

                        )}



                        {/* =================================================
                            FORM
                        ================================================= */}

                        <form
                            className="contact-form"
                            onSubmit={handleSubmit}
                        >


                            {/* NAME */}

                            <div className="contact-field">

                                <label htmlFor="name">
                                    Full Name
                                    <span>*</span>
                                </label>

                                <input
                                    type="text"
                                    id="name"
                                    name="name"
                                    value={formData.name}
                                    onChange={handleChange}
                                    placeholder="Enter your full name"
                                    required
                                />

                            </div>



                            {/* EMAIL + PHONE */}

                            <div className="contact-form-row">


                                <div className="contact-field">

                                    <label htmlFor="email">
                                        Email
                                        <span>*</span>
                                    </label>

                                    <input
                                        type="email"
                                        id="email"
                                        name="email"
                                        value={formData.email}
                                        onChange={handleChange}
                                        placeholder="Enter your email"
                                        required
                                    />

                                </div>



                                <div className="contact-field">

                                    <label htmlFor="phone">
                                        Phone
                                    </label>

                                    <input
                                        type="tel"
                                        id="phone"
                                        name="phone"
                                        value={formData.phone}
                                        onChange={handleChange}
                                        placeholder="Enter mobile number"
                                    />

                                </div>

                            </div>



                            {/* SUBJECT */}

                            <div className="contact-field">

                                <label htmlFor="subject">
                                    What can we help with?
                                </label>

                                <select
                                    id="subject"
                                    name="subject"
                                    value={formData.subject}
                                    onChange={handleChange}
                                >

                                    <option value="">
                                        Select a subject
                                    </option>

                                    <option value="event">
                                        Creating an Event
                                    </option>

                                    <option value="registration">
                                        Event Registration
                                    </option>

                                    <option value="ticket">
                                        Ticket Issue
                                    </option>

                                    <option value="checkin">
                                        Check-in Support
                                    </option>

                                    <option value="organizer">
                                        Organizer Support
                                    </option>

                                    <option value="other">
                                        Other
                                    </option>

                                </select>

                            </div>



                            {/* MESSAGE */}

                            <div className="contact-field">

                                <label htmlFor="message">
                                    Message
                                    <span>*</span>
                                </label>

                                <textarea
                                    id="message"
                                    name="message"
                                    value={formData.message}
                                    onChange={handleChange}
                                    placeholder="Write your message here..."
                                    rows="6"
                                    required
                                ></textarea>

                            </div>



                            {/* BUTTON */}

                            <button
                                type="submit"
                                className="contact-submit"
                            >

                                <span>
                                    Send Message
                                </span>

                                <strong>
                                    →
                                </strong>

                            </button>

                        </form>

                    </div>

                </div>

            </section>



            {/* =================================================
                BOTTOM CTA
            ================================================= */}

            <section className="contact-cta">

                <div className="contact-cta-inner">

                    <p>
                        EVENTFLOW
                    </p>

                    <h2>
                        Your event starts with a simple idea.
                    </h2>

                    <span>
                        Let's turn it into an experience.
                    </span>

                </div>

            </section>

        </main>
    );
};


// =============================================================
// IMPORTANT
// THIS IS THE DEFAULT EXPORT
// =============================================================

export default Contact;