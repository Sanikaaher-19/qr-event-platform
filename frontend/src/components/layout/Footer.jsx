import { Link } from "react-router-dom";
import BrandLogo from "./BrandLogo";

const Footer = () => (
    <footer className="site-footer">
        <div className="footer-main">
            <BrandLogo className="brand-logo footer-logo" />

            <div className="footer-column">
                <h3>Explore</h3>
                <Link to="/about">About Us</Link>
                <Link to="/contact">Contact Us</Link>
                <Link to="/events">Report a Bug</Link>
                <Link to="/organizer">Create Event</Link>
            </div>

            <div className="footer-column">
                <h3>Policies</h3>
                <a href="#privacy">Privacy Policy</a>
                <a href="#terms">Terms & Conditions</a>
                <a href="#delivery">Delivery & Shipping Policy</a>
                <a href="#payments">Razorpay Policy</a>
                <a href="#cancellation">Ticket Cancellation Policy</a>
            </div>

            <div className="footer-column">
                <h3>Contact Us</h3>
                <a href="mailto:contact@eventflow.local">contact@eventflow.local</a>
                <div className="footer-social">
                    <a href="#facebook" aria-label="Facebook">f</a>
                    <a href="#instagram" aria-label="Instagram">ig</a>
                </div>
            </div>
        </div>

        <div className="footer-bottom">
            <strong>EventFlow QR Ticketing Platform</strong>
            <span>Copyright 2026 EventFlow. All rights reserved.</span>
        </div>
    </footer>
);

export default Footer;
