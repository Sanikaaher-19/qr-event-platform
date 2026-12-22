import { Link } from "react-router-dom";
import { useState } from "react";
import { useAuth } from "../../context/AuthContext";
import BrandLogo from "./BrandLogo";

const Navbar = () => {

    const [menuOpen, setMenuOpen] = useState(false);

    const {
        user,
        isAuthenticated,
        logout
    } = useAuth();


    return (

        <nav className="navbar discovery-navbar">

            <div className="navbar-container">

                {/* =================================================
                    LOGO
                ================================================= */}

                <BrandLogo
                    className="brand-logo nav-brand"
                />


                {/* =================================================
                    MOBILE MENU BUTTON
                ================================================= */}

                <button
                    className="mobile-menu-btn"
                    type="button"
                    onClick={() =>
                        setMenuOpen(!menuOpen)
                    }
                    aria-label="Toggle navigation"
                >
                    Menu
                </button>


                {/* =================================================
                    NAVIGATION LINKS
                ================================================= */}

                <div
                    className={`nav-links ${
                        menuOpen ? "active" : ""
                    }`}
                >

                    <Link to="/?category=Plays">
                        Plays
                    </Link>

                    <Link to="/?category=Music">
                        Music
                    </Link>

                    <Link to="/?category=Workshops">
                        Workshops
                    </Link>

                    <Link to="/events">
                        More
                    </Link>


                    {/* =================================================
                        NOT LOGGED IN
                    ================================================= */}

                    {!isAuthenticated && (
                        <>

                            {/* Create Event */}

                            <Link
                                className="nav-create"
                                to="/organizer"
                            >
                                Create Event
                            </Link>


                            {/* Sign Up */}

                            <Link
                                className="nav-signup"
                                to="/register?role=ATTENDEE"
                            >
                                Sign Up
                            </Link>


                            {/* Login */}

                            <Link
                                className="nav-login"
                                to="/login"
                            >
                                Login
                            </Link>

                        </>
                    )}


                    {/* =================================================
                        LOGGED IN
                    ================================================= */}

                    {isAuthenticated && (
                        <>

                            {user?.role === "ORGANIZER" && (

                                <Link to="/dashboard">
                                    Dashboard
                                </Link>

                            )}


                            {user?.role === "ATTENDEE" && (

                                <Link to="/my-tickets">
                                    My Tickets
                                </Link>

                            )}


                            <button
                                onClick={logout}
                                className="logout-btn"
                                type="button"
                            >
                                Logout
                            </button>

                        </>
                    )}

                </div>

            </div>

        </nav>

    );
};


export default Navbar;