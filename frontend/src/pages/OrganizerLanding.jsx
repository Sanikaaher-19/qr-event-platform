import { Link } from "react-router-dom";

const benefits = [
    {
        icon: "▣",
        title: "Easy event management",
        text: "Create event pages, manage ticket types, and keep every detail in one place.",
    },
    {
        icon: "▥",
        title: "Real-time insights",
        text: "See sales, registrations, and audience activity as your event grows.",
    },
    {
        icon: "▤",
        title: "Secure payments",
        text: "Collect payments through a reliable checkout with clear order tracking.",
    },
    {
        icon: "♙",
        title: "Audience insights",
        text: "Understand your attendees and build stronger connections after every event.",
    },
];

const steps = [
    ["01", "Create your event", "Add the essentials, choose your ticket types, and set your availability."],
    ["02", "Publish and promote", "Share a polished event page with the people who want to be there."],
    ["03", "Sell and track", "Follow sales and manage check-in from one simple organizer dashboard."],
];

const organizerEvents = [
    ["Music", "Live music nights", "Turn your next performance into a memorable ticketed experience."],
    ["Workshops", "Learning that connects", "Bring your community together around what you know best."],
    ["Community", "Events people remember", "Make it easy for your audience to discover and attend."],
];

const OrganizerLanding = () => (
    <>
        <div className="organizer-topbar">
            <div className="organizer-topbar-inner">
                <Link to="/login" className="organizer-top-login">Organizer Login</Link>
            </div>
        </div>
        <main className="organizer-page">
        <section className="organizer-hero">
            <div className="organizer-hero-copy">
                <span className="organizer-kicker">Welcome to EventFlow</span>
                <h1>Bring your <strong>event</strong> to life.</h1>
                <p>
                    The simple way to create, sell, and manage tickets for experiences
                    your audience will remember.
                </p>
                <div className="organizer-hero-actions">
                    <Link className="btn organizer-primary" to="/register?role=ORGANIZER">
                        Start selling tickets
                    </Link>
                    <Link className="organizer-text-link" to="/login">
                        Already an organizer? Log in
                    </Link>
                </div>
                <div className="organizer-proof">
                    <span><b>10,000+</b> events listed</span>
                    <span><b>50 lakh+</b> happy attendees</span>
                </div>
            </div>

            <div className="organizer-hero-card" aria-label="Event organizer preview">
                <div className="organizer-card-top">
                    <span className="organizer-card-icon">✦</span>
                    <span>YOUR EVENT, YOUR WAY</span>
                </div>
                <div>
                    <p className="organizer-card-label">NEXT UP</p>
                    <h2>Make it<br /><em>unmissable.</em></h2>
                </div>
                <div className="organizer-card-footer">
                    <span>Tickets made simple</span>
                    <span>↗</span>
                </div>
            </div>
        </section>

        <section className="organizer-section organizer-benefits">
            <div className="organizer-section-heading">
                <span className="organizer-kicker">Everything you need</span>
                <h2>Built for seamless experiences</h2>
                <p>Powerful tools for organizers who want to focus on the experience.</p>
            </div>
            <div className="organizer-benefit-grid">
                {benefits.map((benefit) => (
                    <article className="organizer-benefit" key={benefit.title}>
                        <span className="organizer-benefit-icon">{benefit.icon}</span>
                        <h3>{benefit.title}</h3>
                        <p>{benefit.text}</p>
                    </article>
                ))}
            </div>
        </section>

        <section className="organizer-section organizer-how">
            <div className="organizer-section-heading">
                <span className="organizer-kicker">Simple from start to finish</span>
                <h2>How it works</h2>
                <p>Go from idea to ticket sales in three clear steps.</p>
            </div>
            <div className="organizer-steps">
                {steps.map(([number, title, text]) => (
                    <article className="organizer-step" key={number}>
                        <span>{number}</span>
                        <h3>{title}</h3>
                        <p>{text}</p>
                    </article>
                ))}
            </div>
        </section>

        <section className="organizer-section organizer-showcase">
            <div className="organizer-section-heading organizer-showcase-heading">
                <span className="organizer-kicker">Made for every kind of gathering</span>
                <h2>Whatever you’re planning, we’re ready.</h2>
            </div>
            <div className="organizer-showcase-grid">
                {organizerEvents.map(([category, title, text]) => (
                    <article className="organizer-showcase-card" key={category}>
                        <span>{category}</span>
                        <h3>{title}</h3>
                        <p>{text}</p>
                    </article>
                ))}
            </div>
        </section>

        <section className="organizer-cta">
            <span className="organizer-kicker">Your audience is waiting</span>
            <h2>Ready to host your event?</h2>
            <p>Start creating your event today. It only takes a few minutes.</p>
            <Link className="btn organizer-light-button" to="/register?role=ORGANIZER">
                Get started
            </Link>
        </section>
    </main>
    </>
);

export default OrganizerLanding;
