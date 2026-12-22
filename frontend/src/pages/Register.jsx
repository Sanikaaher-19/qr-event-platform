import { useState } from "react";
import { useNavigate, useSearchParams } from "react-router-dom";

import {
    registerOrganizer,
    registerAttendee
} from "../services/authService";

const Register = () => {

    const navigate = useNavigate();
    const [searchParams] = useSearchParams();
    const redirect = searchParams.get("redirect");
    const role = searchParams.get("role") === "ORGANIZER" ? "ORGANIZER" : "ATTENDEE";

    const [formData, setFormData] = useState({
        name: "",
        email: "",
        phone: "",
        password: ""
    });

    const [error, setError] = useState("");
    const [success, setSuccess] = useState("");
    const [loading, setLoading] = useState(false);

    const handleChange = (e) => {

        setFormData({
            ...formData,
            [e.target.name]: e.target.value
        });

    };

    const handleSubmit = async (e) => {

        e.preventDefault();

        setError("");
        setSuccess("");
        setLoading(true);

        try {
            const submission = {
                ...formData,
                name: formData.name.trim(),
                email: formData.email.trim().toLowerCase(),
                phone: formData.phone.trim()
            };

            if (role === "ORGANIZER") {

                await registerOrganizer(submission);

            } else {

                await registerAttendee(submission);

            }

            setSuccess(
                "Registration successful! Redirecting to login..."
            );

            setTimeout(() => {
                navigate(redirect ? `/login?redirect=${encodeURIComponent(redirect)}` : "/login");
            }, 1500);

        } catch (error) {

            const responseData = error.response?.data;
            const fieldErrors = responseData?.errors
                ? Object.values(responseData.errors).join(" ")
                : "";

            setError(
                fieldErrors ||
                responseData?.message ||
                (error.request
                    ? "The server could not be reached. Make sure the backend is running on port 8080."
                    : "Registration failed. Please try again.")
            );

        } finally {

            setLoading(false);

        }
    };

    return (
        <div className={`auth-page ${role === "ORGANIZER" ? "organizer-auth-page" : ""}`}>

            <div className="auth-card">

                <div className="auth-header">

                    <p className="auth-eyebrow">{role === "ORGANIZER" ? "Organizer registration" : "Welcome to EventFlow"}</p>
                    <h1>{role === "ORGANIZER" ? "Host your next event" : "Create your account"}</h1>

                    <p>
                        {role === "ORGANIZER" ? "Create events, sell tickets and grow your audience." : "Register once and discover memorable events."}
                    </p>

                </div>

                {error && (
                    <div className="error-message">
                        {error}
                    </div>
                )}

                {success && (
                    <div className="success-message">
                        {success}
                    </div>
                )}

                <form onSubmit={handleSubmit}>

                    <div className="form-group">

                        <label>Full Name</label>

                        <input
                            type="text"
                            name="name"
                            value={formData.name}
                            onChange={handleChange}
                            placeholder="Enter your name"
                            required
                        />

                    </div>

                    <div className="form-group">

                        <label>Email</label>

                        <input
                            type="email"
                            name="email"
                            value={formData.email}
                            onChange={handleChange}
                            placeholder="Enter your email"
                            required
                        />

                    </div>

                    <div className="form-group">

                        <label>Phone</label>

                        <input
                            type="tel"
                            name="phone"
                            value={formData.phone}
                            onChange={handleChange}
                            placeholder="Enter phone number"
                            required
                        />

                    </div>

                    <div className="form-group">

                        <label>Password</label>

                        <input
                            type="password"
                            name="password"
                            value={formData.password}
                            onChange={handleChange}
                            placeholder="Create a password"
                            required
                        />

                    </div>

                    <button
                        type="submit"
                        className="btn btn-primary full-width"
                        disabled={loading}
                    >
                        {loading ? "Creating account..." : role === "ORGANIZER" ? "Start hosting" : "Create Account"}
                    </button>

                </form>

            </div>

        </div>
    );
};

export default Register;