import {
    BrowserRouter,
    Routes,
    Route,
    useLocation
} from "react-router-dom";


// ============================================================
// PUBLIC PAGES
// ============================================================

import Landing from "../pages/Landing";
import OrganizerLanding from "../pages/OrganizerLanding";
import Login from "../pages/Login";
import Register from "../pages/Register";


// ============================================================
// ATTENDEE PAGES
// ============================================================

import PublicEvent from "../pages/attendee/PublicEvent";
import EventRegistration from "../pages/attendee/EventRegistration";
import MyTickets from "../pages/attendee/MyTickets";


// ============================================================
// ORGANIZER PAGES
// ============================================================

import Dashboard from "../pages/organizer/Dashboard";
import CreateEvent from "../pages/organizer/CreateEvent";
import Events from "../pages/organizer/Events";
import Attendees from "../pages/organizer/Attendees";
import Scanner from "../pages/organizer/Scanner";
import Tickets from "../pages/organizer/Tickets";
import Reports from "../pages/organizer/Reports";


// ============================================================
// COMMON COMPONENTS
// ============================================================

import ProtectedRoute from "../components/common/ProtectedRoute";

import Navbar from "../components/layout/Navbar";
import Footer from "../components/layout/Footer";


// ============================================================
// STATIC PAGES
// ============================================================

import About from "../components/layout/About";
import Contact from "../components/layout/Contact";


// ============================================================
// INNER ROUTES
// ============================================================


import PaymentPage from "../pages/attendee/PaymentPage";
import PaymentSuccess from "../pages/attendee/PaymentSuccess";
import PaymentFailed from "../pages/attendee/PaymentFailed";

const InnerRoutes = () => {

    const location = useLocation();


    // ========================================================
    // ORGANIZER WORKSPACE CHECK
    // ========================================================

    const isOrganizerWorkspace =
        location.pathname.startsWith("/dashboard");


    // Navbar hide condition

    const hideNavbar =
        location.pathname === "/organizer" ||
        isOrganizerWorkspace;


    return (

        <>

            {/* =================================================
                NAVBAR
            ================================================= */}

            {!hideNavbar && <Navbar />}



            {/* =================================================
                ALL ROUTES
            ================================================= */}

            <Routes>


                {/* =================================================
                    HOME
                ================================================= */}

                <Route
                    path="/"
                    element={<Landing />}
                />



                {/* =================================================
                    LOGIN
                ================================================= */}

                <Route
                    path="/login"
                    element={<Login />}
                />



                {/* =================================================
                    REGISTER
                ================================================= */}

                <Route
                    path="/register"
                    element={<Register />}
                />



                {/* =================================================
                    ORGANIZER LANDING
                ================================================= */}

                <Route
                    path="/organizer"
                    element={<OrganizerLanding />}
                />



                {/* =================================================
                    EVENTS
                ================================================= */}

                <Route
                    path="/events"
                    element={<Landing />}
                />



                {/* =================================================
                    PUBLIC EVENT
                ================================================= */}

                <Route
                    path="/events/:slug"
                    element={<PublicEvent />}
                />



                {/* =================================================
                    EVENT REGISTRATION
                ================================================= */}

                <Route
                    path="/events/:slug/register"
                    element={<EventRegistration />}
                />



                {/* =================================================
                    MY TICKETS
                ================================================= */}

                <Route
                    path="/my-tickets"
                    element={
                        <ProtectedRoute role="ATTENDEE">
                            <MyTickets />
                        </ProtectedRoute>
                    }
                />



                {/* =================================================
                    ABOUT US
                ================================================= */}

                <Route
                    path="/about"
                    element={<About />}
                />



                {/* =================================================
                    CONTACT US
                ================================================= */}

                <Route
                    path="/contact"
                    element={<Contact />}
                />



                {/* =================================================
                    ORGANIZER DASHBOARD
                ================================================= */}

                <Route
                    path="/dashboard"
                    element={
                        <ProtectedRoute role="ORGANIZER">
                            <Dashboard />
                        </ProtectedRoute>
                    }
                />



                {/* =================================================
                    ORGANIZER EVENTS
                ================================================= */}

                <Route
                    path="/dashboard/events"
                    element={
                        <ProtectedRoute role="ORGANIZER">
                            <Events />
                        </ProtectedRoute>
                    }
                />



                {/* =================================================
                    CREATE EVENT
                ================================================= */}

                <Route
                    path="/dashboard/events/new"
                    element={
                        <ProtectedRoute role="ORGANIZER">
                            <CreateEvent />
                        </ProtectedRoute>
                    }
                />



                {/* =================================================
                    EDIT EVENT
                ================================================= */}

                <Route
                    path="/dashboard/events/:eventId/edit"
                    element={
                        <ProtectedRoute role="ORGANIZER">
                            <CreateEvent />
                        </ProtectedRoute>
                    }
                />



                {/* =================================================
                    ATTENDEES
                ================================================= */}

                <Route
                    path="/dashboard/attendees"
                    element={
                        <ProtectedRoute role="ORGANIZER">
                            <Attendees />
                        </ProtectedRoute>
                    }
                />



                {/* =================================================
                    SCANNER
                ================================================= */}

                <Route
                    path="/dashboard/scanner"
                    element={
                        <ProtectedRoute role="ORGANIZER">
                            <Scanner />
                        </ProtectedRoute>
                    }
                />



                {/* =================================================
                    TICKETS
                ================================================= */}

                <Route
                    path="/dashboard/tickets"
                    element={
                        <ProtectedRoute role="ORGANIZER">
                            <Tickets />
                        </ProtectedRoute>
                    }
                />



                {/* =================================================
                    REPORTS
                ================================================= */}

                <Route
                    path="/dashboard/reports"
                    element={
                        <ProtectedRoute role="ORGANIZER">
                            <Reports />
                        </ProtectedRoute>
                    }
                />


                <Route
                        path="/payment"
                        element={<PaymentPage />}
                />

                <Route
                        path="/payment-success"
                        element={<PaymentSuccess />}
                />

                <Route
                        path="/payment-failed"
                        element={<PaymentFailed />}
                />



                {/* =================================================
                    FALLBACK
                ================================================= */}

                <Route
                    path="*"
                    element={<Landing />}
                />

            </Routes>



            {/* =================================================
                FOOTER
            ================================================= */}

            {!isOrganizerWorkspace && <Footer />}

        </>

    );
};



// ============================================================
// APP ROUTES
// ============================================================

const AppRoutes = () => {

    return (

        <BrowserRouter>

            <InnerRoutes />

        </BrowserRouter>

    );
};


export default AppRoutes;