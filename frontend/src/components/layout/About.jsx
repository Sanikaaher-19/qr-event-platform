import React from "react";
import { Link } from "react-router-dom";

const About = () => {
    return (
        <div className="about-page">

            {/* =====================================================
                ABOUT HERO
            ===================================================== */}

            <section className="about-hero">

                <div className="about-hero-overlay"></div>

                <div className="about-hero-content">

                    <span className="about-hero-tag">
                        EVENTFLOW
                    </span>

                    <h1>
                        About Us
                    </h1>

                    <p>
                        A simpler way to create, manage and experience events.
                    </p>

                </div>

            </section>


            {/* =====================================================
                WHO WE ARE + OUR PURPOSE
            ===================================================== */}

            <section className="about-introduction">

                <div className="about-info-grid">


                    {/* WHO WE ARE */}

                    <div className="about-info-card">

                        <div className="about-card-icon">
                            🎟
                        </div>

                        <div className="about-card-content">

                            <span className="about-card-label">
                                WHO WE ARE
                            </span>

                            <h2>
                                Events, made simpler.
                            </h2>

                            <p>
                                EventFlow is an event management platform
                                designed to make the entire event journey
                                easier for organizers and attendees.
                            </p>

                            <p>
                                From creating an event and managing
                                registrations to issuing digital tickets
                                and checking attendees in, EventFlow
                                brings the essential parts of an event
                                together in one place.
                            </p>

                        </div>

                    </div>


                    {/* OUR PURPOSE */}

                    <div className="about-info-card">

                        <div className="about-card-icon">
                            ✦
                        </div>

                        <div className="about-card-content">

                            <span className="about-card-label">
                                OUR PURPOSE
                            </span>

                            <h2>
                                Built around the experience.
                            </h2>

                            <p>
                                We believe event management should be
                                organized without becoming complicated.
                            </p>

                            <p>
                                Our aim is to help organizers focus on
                                creating meaningful events while giving
                                attendees a smooth and convenient
                                experience from registration to check-in.
                            </p>

                        </div>

                    </div>

                </div>

            </section>


            {/* =====================================================
                WHY EVENTFLOW
            ===================================================== */}

            <section className="why-eventflow">

                <div className="section-heading">

                    <span className="section-eyebrow">
                        WHY EVENTFLOW
                    </span>

                    <h2>
                        Everything your event
                        <span> needs in one flow.</span>
                    </h2>

                    <p>
                        EventFlow connects the important steps of event
                        management so organizers and attendees can
                        have a more organized experience.
                    </p>

                </div>


                <div className="eventflow-feature-grid">


                    {/* FEATURE 01 */}

                    <div className="eventflow-feature-card">

                        <div className="feature-number">
                            01
                        </div>

                        <div className="feature-icon">
                            +
                        </div>

                        <h3>
                            Create Events
                        </h3>

                        <p>
                            Create and manage your event with essential
                            information such as date, time, location,
                            seats and ticket details.
                        </p>

                    </div>


                    {/* FEATURE 02 */}

                    <div className="eventflow-feature-card">

                        <div className="feature-number">
                            02
                        </div>

                        <div className="feature-icon ticket-symbol">
                            ▣
                        </div>

                        <h3>
                            Digital Tickets
                        </h3>

                        <p>
                            Give attendees a digital ticket with a
                            unique QR code for a simple and convenient
                            event experience.
                        </p>

                    </div>


                    {/* FEATURE 03 */}

                    <div className="eventflow-feature-card">

                        <div className="feature-number">
                            03
                        </div>

                        <div className="feature-icon">
                            ✓
                        </div>

                        <h3>
                            Quick Check-in
                        </h3>

                        <p>
                            Verify attendees at the venue through
                            QR-based check-in and keep entry organized.
                        </p>

                    </div>


                    {/* FEATURE 04 */}

                    <div className="eventflow-feature-card">

                        <div className="feature-number">
                            04
                        </div>

                        <div className="feature-icon">
                            ♧
                        </div>

                        <h3>
                            Attendee Management
                        </h3>

                        <p>
                            Keep registration and attendee information
                            organized so organizers can manage their
                            event with ease.
                        </p>

                    </div>


                    {/* FEATURE 05 */}

                    <div className="eventflow-feature-card">

                        <div className="feature-number">
                            05
                        </div>

                        <div className="feature-icon">
                            ↗
                        </div>

                        <h3>
                            Event Insights
                        </h3>

                        <p>
                            Understand registrations and attendance
                            through organized event information and
                            activity.
                        </p>

                    </div>


                </div>

            </section>


            {/* =====================================================
                EVENTFLOW PHILOSOPHY STRIP
            ===================================================== */}

            <section className="eventflow-strip">

                <div className="strip-decoration">
                    ─────
                </div>

                <span>
                    PLAN
                </span>

                <b>•</b>

                <span>
                    CONNECT
                </span>

                <b>•</b>

                <span>
                    EXPERIENCE
                </span>

                <div className="strip-decoration">
                    ─────
                </div>

            </section>


            {/* =====================================================
                HOW EVENTFLOW WORKS
            ===================================================== */}

            <section className="about-process">

                <div className="section-heading process-heading">

                    <span className="section-eyebrow">
                        THE EVENT JOURNEY
                    </span>

                    <h2>
                        From the first click
                        <span> to the check-in.</span>
                    </h2>

                    <p>
                        EventFlow keeps the event journey connected
                        from registration to entry.
                    </p>

                </div>


                <div className="process-grid">


                    {/* STEP 01 */}

                    <div className="process-item">

                        <div className="process-number">
                            01
                        </div>

                        <div>
                            <h3>
                                Discover
                            </h3>

                            <p>
                                Attendees find an event and explore
                                its details.
                            </p>
                        </div>

                    </div>


                    <div className="process-line"></div>


                    {/* STEP 02 */}

                    <div className="process-item">

                        <div className="process-number">
                            02
                        </div>

                        <div>
                            <h3>
                                Register
                            </h3>

                            <p>
                                Attendees register for the event and
                                provide the required details.
                            </p>
                        </div>

                    </div>


                    <div className="process-line"></div>


                    {/* STEP 03 */}

                    <div className="process-item">

                        <div className="process-number">
                            03
                        </div>

                        <div>
                            <h3>
                                Receive
                            </h3>

                            <p>
                                A digital ticket with a unique QR code
                                is generated for the attendee.
                            </p>
                        </div>

                    </div>


                    <div className="process-line"></div>


                    {/* STEP 04 */}

                    <div className="process-item">

                        <div className="process-number">
                            04
                        </div>

                        <div>
                            <h3>
                                Check-in
                            </h3>

                            <p>
                                The QR code is scanned at the venue
                                for a quick and organized entry.
                            </p>
                        </div>

                    </div>

                </div>

            </section>


            {/* =====================================================
                OUR APPROACH
            ===================================================== */}

            <section className="about-approach">

                <div className="approach-content">

                    <span className="section-eyebrow">
                        OUR APPROACH
                    </span>

                    <h2>
                        Less complexity.
                        <span> Better events.</span>
                    </h2>

                    <p>
                        Event management involves many small details.
                        EventFlow is designed to bring those details
                        together in a clear and organized experience.
                    </p>

                    <p>
                        Whether it is a small gathering, workshop,
                        college event or a larger experience, our goal
                        is to make the process easier for everyone
                        involved.
                    </p>

                </div>


                <div className="approach-points">

                    <div className="approach-point">

                        <span>
                            01
                        </span>

                        <div>
                            <strong>
                                Simple
                            </strong>

                            <p>
                                Keep the experience easy to understand.
                            </p>
                        </div>

                    </div>


                    <div className="approach-point">

                        <span>
                            02
                        </span>

                        <div>
                            <strong>
                                Organized
                            </strong>

                            <p>
                                Keep event information and attendees
                                structured.
                            </p>
                        </div>

                    </div>


                    <div className="approach-point">

                        <span>
                            03
                        </span>

                        <div>
                            <strong>
                                Connected
                            </strong>

                            <p>
                                Connect registration, tickets and
                                check-in in one journey.
                            </p>
                        </div>

                    </div>

                </div>

            </section>


            {/* =====================================================
                CTA
            ===================================================== */}

            <section className="about-cta">

                <div className="cta-inner">

                    <span className="section-eyebrow">
                        YOUR NEXT EVENT STARTS HERE
                    </span>

                    <h2>
                        Let's make your next
                        <span> event memorable.</span>
                    </h2>

                    <p>
                        Create an event, bring your attendees together
                        and manage the experience with EventFlow.
                    </p>

                    <div className="cta-actions">

                        <Link
                            to="/events"
                            className="about-primary-button"
                        >
                            Explore Events
                        </Link>

                        <Link
                            to="/organizer"
                            className="about-secondary-button"
                        >
                            Create an Event
                        </Link>

                    </div>

                </div>

            </section>

        </div>
    );
};

export default About;