import React, { useEffect, useState } from "react";
import { useLocation, useNavigate } from "react-router-dom";

import {
    createPaymentOrder,
    verifyPayment,
} from "../../services/paymentService";
import { resolveEventImageUrl } from "../../utils/imageUrl";

const checkoutKeyFor = (registrationId) => {
    const storageKey = `payment-idempotency:${registrationId}`;
    const existingKey = window.sessionStorage.getItem(storageKey);
    if (existingKey) return existingKey;

    const idempotencyKey = window.crypto?.randomUUID?.()
        || `${Date.now()}-${Math.random().toString(36).slice(2)}`;
    window.sessionStorage.setItem(storageKey, idempotencyKey);
    return idempotencyKey;
};


const PaymentPage = () => {

    const location = useLocation();
    const navigate = useNavigate();


    // ============================================================
    // PAYMENT DATA
    // ============================================================

    const {
        event,
        registrationId,
        attendeeId,
    } = location.state || {};

    const posterUrl = resolveEventImageUrl(event);

    const [loading, setLoading] = useState(false);

    const [pageError, setPageError] = useState("");


    // ============================================================
    // CHECK PAYMENT DATA
    // ============================================================

    useEffect(() => {

        if (!event || !registrationId) {

            setPageError(
                "Payment information is missing. Please register for the event again."
            );

        }

    }, [event, registrationId]);


    // ============================================================
    // FORMAT DATE
    // ============================================================

    const formatDate = (date) => {

        if (!date) {
            return "Date not available";
        }

        try {

            return new Date(date).toLocaleDateString(
                "en-IN",
                {
                    day: "2-digit",
                    month: "short",
                    year: "numeric",
                }
            );

        } catch {

            return date;

        }
    };


    // ============================================================
    // GET ATTENDEE ID
    // ============================================================

    const getAttendeeId = () => {

        let storedUser = null;

        const storedUserString =
            localStorage.getItem("user");

        try {

            storedUser =
                storedUserString
                    ? JSON.parse(storedUserString)
                    : null;

        } catch {

            storedUser = null;

        }


        const resolvedAttendeeId =
            attendeeId ||
            localStorage.getItem("attendeeId") ||
            storedUser?.id ||
            storedUser?._id ||
            storedUser?.userId ||
            storedUser?.attendeeId ||
            null;


        console.log(
            "RESOLVED ATTENDEE ID:",
            resolvedAttendeeId
        );


        return resolvedAttendeeId;
    };


    // ============================================================
    // LOAD RAZORPAY CHECKOUT SCRIPT
    // ============================================================

    const loadRazorpay = () => {

        return new Promise((resolve, reject) => {

            // ----------------------------------------------------
            // Already loaded
            // ----------------------------------------------------

            if (
                typeof window.Razorpay ===
                "function"
            ) {

                console.log(
                    "RAZORPAY ALREADY AVAILABLE:",
                    typeof window.Razorpay
                );

                resolve(true);

                return;
            }


            // ----------------------------------------------------
            // Check if script already exists
            // ----------------------------------------------------

            const existingScript =
                document.querySelector(
                    'script[src="https://checkout.razorpay.com/v1/checkout.js"]'
                );


            if (existingScript) {

                console.log(
                    "RAZORPAY SCRIPT ALREADY EXISTS"
                );


                existingScript.addEventListener(
                    "load",
                    () => {

                        console.log(
                            "RAZORPAY SCRIPT LOADED:",
                            typeof window.Razorpay
                        );


                        if (
                            typeof window.Razorpay ===
                            "function"
                        ) {

                            resolve(true);

                        } else {

                            reject(
                                new Error(
                                    "Razorpay script loaded but Razorpay object was not created."
                                )
                            );

                        }

                    },
                    {
                        once: true,
                    }
                );


                existingScript.addEventListener(
                    "error",
                    () => {

                        reject(
                            new Error(
                                "Unable to load Razorpay Checkout script."
                            )
                        );

                    },
                    {
                        once: true,
                    }
                );


                return;
            }


            // ----------------------------------------------------
            // Create Razorpay script
            // ----------------------------------------------------

            const script =
                document.createElement("script");


            script.src =
                "https://checkout.razorpay.com/v1/checkout.js";


            script.async = true;


            // ----------------------------------------------------
            // Script loaded
            // ----------------------------------------------------

            script.onload = () => {

                console.log(
                    "RAZORPAY SCRIPT LOADED:",
                    typeof window.Razorpay
                );


                if (
                    typeof window.Razorpay ===
                    "function"
                ) {

                    resolve(true);

                } else {

                    reject(
                        new Error(
                            "Razorpay script loaded but Razorpay object is unavailable."
                        )
                    );

                }

            };


            // ----------------------------------------------------
            // Script failed
            // ----------------------------------------------------

            script.onerror = () => {

                reject(
                    new Error(
                        "Unable to load Razorpay Checkout script."
                    )
                );

            };


            document.head.appendChild(script);

        });
    };


    // ============================================================
    // START PAYMENT
    // ============================================================

    const handlePayment = async () => {

        if (!event || !registrationId) {

            setPageError(
                "Payment information is missing."
            );

            return;
        }


        setLoading(true);
        setPageError("");


        try {

            // ====================================================
            // GET ATTENDEE ID
            // ====================================================

            const resolvedAttendeeId =
                getAttendeeId();


            if (!resolvedAttendeeId) {

                throw new Error(
                    "Attendee information is missing. Please login again."
                );

            }


            // ====================================================
            // DEBUG
            // ====================================================

            console.log(
                "PAYMENT REQUEST DATA:",
                {
                    registrationId,
                    eventId: event?.id,
                    attendeeId:
                        resolvedAttendeeId,
                }
            );


            // ====================================================
            // CREATE RAZORPAY ORDER
            // ====================================================

            const order =
                await createPaymentOrder({

                    registrationId,

                    eventId:
                        event.id,

                    attendeeId:
                        resolvedAttendeeId,

                    idempotencyKey: checkoutKeyFor(registrationId),

                });


            console.log(
                "PAYMENT ORDER CREATED:",
                order
            );


            // ====================================================
            // LOAD RAZORPAY
            // ====================================================

            await loadRazorpay();


            // ====================================================
            // FINAL RAZORPAY CHECK
            // ====================================================

            if (
                typeof window.Razorpay !==
                "function"
            ) {

                throw new Error(
                    "Razorpay Checkout is not available. Please refresh the page."
                );

            }


            console.log(
                "RAZORPAY READY:",
                typeof window.Razorpay
            );


            // ====================================================
            // VALIDATE ORDER
            // ====================================================

            if (!order?.orderId) {

                throw new Error(
                    "Razorpay order ID is missing."
                );

            }


            if (!order?.keyId) {

                throw new Error(
                    "Razorpay key ID is missing."
                );

            }


            if (
                order?.amount === undefined ||
                order?.amount === null
            ) {

                throw new Error(
                    "Payment amount is missing."
                );

            }


            // ====================================================
            // AMOUNT
            // ====================================================

            // Backend response amount = Rupees
            //
            // Razorpay amount = Paise
            //
            // ₹500 = 50000 paise

            const razorpayAmount =
                Math.round(
                    Number(order.amount) * 100
                );


            if (
                !Number.isFinite(
                    razorpayAmount
                ) ||
                razorpayAmount <= 0
            ) {

                throw new Error(
                    "Invalid payment amount."
                );

            }


            // ====================================================
            // USER DETAILS FOR PREFILL
            // ====================================================

            let storedUser = null;

            try {

                const storedUserString =
                    localStorage.getItem("user");


                storedUser =
                    storedUserString
                        ? JSON.parse(
                            storedUserString
                        )
                        : null;

            } catch {

                storedUser = null;

            }


            const userName =
                localStorage.getItem(
                    "userName"
                ) ||
                storedUser?.name ||
                "";


            const userEmail =
                localStorage.getItem(
                    "userEmail"
                ) ||
                storedUser?.email ||
                "";


            const userPhone =
                localStorage.getItem(
                    "userPhone"
                ) ||
                storedUser?.phone ||
                "";


            // ====================================================
            // RAZORPAY OPTIONS
            // ====================================================

            const options = {

                key:
                    order.keyId,

                amount:
                    razorpayAmount,

                currency:
                    order.currency ||
                    "INR",

                name:
                    "EventFlow",

                description:
                    event.name ||
                    "EventFlow Event Registration",

                order_id:
                    order.orderId,


                // =================================================
                // PREFILL
                // =================================================

                prefill: {

                    name:
                        userName,

                    email:
                        userEmail,

                    contact:
                        userPhone,

                },


                // =================================================
                // NOTES
                // =================================================

                notes: {

                    eventId:
                        event.id,

                    registrationId:
                        registrationId,

                    attendeeId:
                        resolvedAttendeeId,

                },


                // =================================================
                // PAYMENT SUCCESS
                // =================================================

                handler:
                    async function (response) {

                        try {

                            setLoading(true);


                            console.log(
                                "RAZORPAY RESPONSE:",
                                response
                            );


                            // =====================================
                            // VERIFY PAYMENT ON BACKEND
                            // =====================================

                            const verificationResponse =
                                await verifyPayment({

                                    razorpayOrderId:
                                        response.razorpay_order_id,

                                    razorpayPaymentId:
                                        response.razorpay_payment_id,

                                    razorpaySignature:
                                        response.razorpay_signature,

                                    registrationId:
                                        registrationId,

                                });

                            window.sessionStorage.removeItem(`payment-idempotency:${registrationId}`);


                            console.log(
                                "PAYMENT VERIFIED:",
                                verificationResponse
                            );


                            // =====================================
                            // SUCCESS PAGE
                            // =====================================

                            navigate(
                                "/payment-success",
                                {
                                    state: {

                                        event,

                                        registrationId,

                                        attendeeId:
                                            resolvedAttendeeId,

                                        paymentId:
                                            response.razorpay_payment_id,

                                        orderId:
                                            response.razorpay_order_id,

                                    },
                                }
                            );


                        } catch (error) {

                            console.error(
                                "Payment Verification Error:",
                                error
                            );


                            navigate(
                                "/payment-failed",
                                {
                                    state: {

                                        event,

                                        registrationId,

                                        attendeeId:
                                            resolvedAttendeeId,

                                        reason:
                                            error?.response?.data?.message ||
                                            error?.response?.data?.error ||
                                            error?.message ||
                                            "Payment verification failed.",

                                    },
                                }
                            );


                        } finally {

                            setLoading(false);

                        }

                    },


                // =================================================
                // THEME
                // =================================================

                theme: {

                    color:
                        "#c51b20",

                },


                // =================================================
                // MODAL
                // =================================================

                modal: {

                    ondismiss:
                        function () {

                            console.log(
                                "Razorpay payment window closed."
                            );

                            setLoading(false);

                        },

                },

            };


            // ====================================================
            // CREATE RAZORPAY INSTANCE
            // ====================================================

            console.log(
                "CREATING RAZORPAY INSTANCE..."
            );


            const razorpay =
                new window.Razorpay(
                    options
                );


            // ====================================================
            // PAYMENT FAILED
            // ====================================================

            razorpay.on(
                "payment.failed",
                function (response) {

                    console.error(
                        "RAZORPAY PAYMENT FAILED:",
                        response
                    );


                    navigate(
                        "/payment-failed",
                        {
                            state: {

                                event,

                                registrationId,

                                attendeeId:
                                    resolvedAttendeeId,

                                reason:
                                    response?.error?.description ||
                                    "Payment failed.",

                            },
                        }
                    );

                }
            );


            // ====================================================
            // OPEN RAZORPAY
            // ====================================================

            console.log(
                "OPENING RAZORPAY CHECKOUT..."
            );


            razorpay.open();


        } catch (error) {

            console.error(
                "Payment initiation error:",
                error
            );


            const backendMessage =
                error?.response?.data?.message ||
                error?.response?.data?.error ||
                error?.message;


            setPageError(
                backendMessage ||
                "Unable to start payment. Please try again."
            );


        } finally {

            setLoading(false);

        }
    };


    // ============================================================
    // MISSING DATA SCREEN
    // ============================================================

    if (!event || !registrationId) {

        return (

            <div style={styles.page}>

                <div style={styles.errorCard}>

                    <div style={styles.icon}>
                        ⚠️
                    </div>


                    <h2>
                        Payment Information Missing
                    </h2>


                    <p>
                        We could not find the registration
                        information required for payment.
                    </p>


                    <button
                        style={styles.primaryButton}
                        onClick={() =>
                            navigate("/events")
                        }
                    >
                        Back to Events
                    </button>

                </div>

            </div>

        );
    }


    const ticketPrice =
        Number(event.tickitPrice || 0);


    // ============================================================
    // PAGE UI
    // ============================================================

    return (

        <div style={styles.page}>

            <div style={styles.container}>


                {/* =================================================
                    HEADER
                ================================================= */}

                <div style={styles.header}>

                    <p style={styles.smallText}>
                        EVENTFLOW
                    </p>


                    <h1 style={styles.heading}>
                        Complete Your Registration
                    </h1>


                    <p style={styles.subHeading}>
                        Secure payment for your event ticket
                    </p>

                </div>


                {/* =================================================
                    PAYMENT CARD
                ================================================= */}

                <div style={styles.paymentCard}>


                    {/* EVENT */}

                    <div style={styles.eventSection}>


                        {posterUrl ? (

                            <div style={styles.posterFrame}>
                                <img
                                    src={posterUrl}
                                    alt={event?.name || "Event poster"}
                                    style={styles.poster}
                                />
                            </div>

                        ) : (

                            <div
                                style={
                                    styles.posterPlaceholder
                                }
                            >
                                EVENT
                            </div>

                        )}


                        <div style={styles.eventDetails}>


                            <h2
                                style={
                                    styles.eventName
                                }
                            >
                                {event.name}
                            </h2>


                            {event.location && (

                                <p
                                    style={
                                        styles.info
                                    }
                                >
                                    📍 {event.location}
                                </p>

                            )}


                            {event.date && (

                                <p
                                    style={
                                        styles.info
                                    }
                                >
                                    📅 {formatDate(event.date)}
                                </p>

                            )}


                            {event.time && (

                                <p
                                    style={
                                        styles.info
                                    }
                                >
                                    🕐 {event.time}
                                </p>

                            )}

                        </div>

                    </div>


                    {/* PRICE */}

                    <div style={styles.priceBox}>

                        <div>

                            <p
                                style={
                                    styles.priceLabel
                                }
                            >
                                Ticket Price
                            </p>


                            <p
                                style={
                                    styles.priceDescription
                                }
                            >
                                EventFlow secure checkout
                            </p>

                        </div>


                        <div
                            style={
                                styles.price
                            }
                        >
                            ₹{ticketPrice.toFixed(2)}
                        </div>

                    </div>


                    {/* ERROR */}

                    {pageError && (

                        <div
                            style={
                                styles.errorMessage
                            }
                        >
                            {pageError}
                        </div>

                    )}


                    {/* PAY BUTTON */}

                    <button
                        style={{
                            ...styles.payButton,

                            opacity:
                                loading
                                    ? 0.7
                                    : 1,

                            cursor:
                                loading
                                    ? "not-allowed"
                                    : "pointer",
                        }}
                        onClick={
                            handlePayment
                        }
                        disabled={
                            loading
                        }
                    >

                        {loading
                            ? "Processing..."
                            : `Pay ₹${ticketPrice.toFixed(2)}`}

                    </button>


                    <p
                        style={
                            styles.secureText
                        }
                    >
                        🔒 Secure payment powered by Razorpay
                    </p>

                </div>

            </div>

        </div>

    );
};


/* ================================================================
   STYLES
================================================================ */

const styles = {

    page: {

        minHeight:
            "100vh",

        background:
            "linear-gradient(135deg, #fffaf0 0%, #fff 55%, #fff3d6 100%)",

        padding:
            "40px 20px",

        boxSizing:
            "border-box",

    },


    container: {

        width:
            "100%",

        maxWidth:
            "850px",

        margin:
            "0 auto",

    },


    header: {

        textAlign:
            "center",

        marginBottom:
            "25px",

    },


    smallText: {

        color:
            "#c51b20",

        fontWeight:
            "800",

        letterSpacing:
            "3px",

        fontSize:
            "12px",

        marginBottom:
            "8px",

    },


    heading: {

        margin:
            0,

        color:
            "#2c2520",

        fontSize:
            "32px",

    },


    subHeading: {

        color:
            "#777",

        marginTop:
            "8px",

    },


    paymentCard: {

        background:
            "#fff",

        borderRadius:
            "20px",

        padding:
            "30px",

        boxShadow:
            "0 15px 40px rgba(0,0,0,0.08)",

    },


    eventSection: {

        display:
            "flex",

        gap:
            "20px",

        alignItems:
            "center",

        flexWrap:
            "wrap",

    },

    posterFrame: {

        width:
            "180px",

        height:
            "130px",

        borderRadius:
            "14px",

        overflow:
            "hidden",

        background:
            "#f5efe2",

        boxShadow:
            "inset 0 0 0 1px rgba(16, 24, 40, 0.06)",

    },

    poster: {

        width:
            "100%",

        height:
            "100%",

        objectFit:
            "cover",

        display:
            "block",

    },


    posterPlaceholder: {

        width:
            "180px",

        height:
            "130px",

        borderRadius:
            "14px",

        background:
            "#f2dfb4",

        display:
            "flex",

        alignItems:
            "center",

        justifyContent:
            "center",

        color:
            "#7a5b20",

        fontWeight:
            "700",

    },


    eventDetails: {

        flex:
            1,

    },


    eventName: {

        marginTop:
            0,

        color:
            "#2c2520",

    },


    info: {

        color:
            "#666",

        margin:
            "7px 0",

    },


    priceBox: {

        marginTop:
            "25px",

        padding:
            "20px",

        borderRadius:
            "14px",

        background:
            "#fff8e8",

        border:
            "1px solid #efdfb8",

        display:
            "flex",

        justifyContent:
            "space-between",

        alignItems:
            "center",

    },


    priceLabel: {

        margin:
            0,

        fontWeight:
            "700",

        color:
            "#443a32",

    },


    priceDescription: {

        margin:
            "5px 0 0",

        color:
            "#888",

        fontSize:
            "13px",

    },


    price: {

        fontSize:
            "26px",

        fontWeight:
            "800",

        color:
            "#c51b20",

    },


    errorMessage: {

        marginTop:
            "20px",

        padding:
            "13px",

        background:
            "#fff0f0",

        color:
            "#b42318",

        border:
            "1px solid #efb4b1",

        borderRadius:
            "10px",

    },


    payButton: {

        width:
            "100%",

        marginTop:
            "25px",

        padding:
            "15px",

        border:
            "none",

        borderRadius:
            "12px",

        background:
            "#c51b20",

        color:
            "#fff",

        fontSize:
            "17px",

        fontWeight:
            "700",

    },


    secureText: {

        textAlign:
            "center",

        color:
            "#777",

        fontSize:
            "13px",

        marginTop:
            "12px",

    },


    errorCard: {

        width:
            "90%",

        maxWidth:
            "500px",

        margin:
            "100px auto",

        background:
            "#fff",

        borderRadius:
            "18px",

        padding:
            "35px",

        textAlign:
            "center",

        boxShadow:
            "0 15px 40px rgba(0,0,0,0.08)",

    },


    icon: {

        fontSize:
            "40px",

    },


    primaryButton: {

        marginTop:
            "15px",

        border:
            "none",

        borderRadius:
            "10px",

        padding:
            "12px 20px",

        background:
            "#c51b20",

        color:
            "#fff",

        cursor:
            "pointer",

    },

};


export default PaymentPage;