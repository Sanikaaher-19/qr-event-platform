import React from "react";
import { useLocation, useNavigate } from "react-router-dom";

const PaymentSuccess = () => {
  const location = useLocation();
  const navigate = useNavigate();

  const {
    event,
    registrationId,
    paymentId,
    orderId,
  } = location.state || {};

  return (
    <div style={styles.page}>
      <div style={styles.card}>

        {/* SUCCESS ICON */}
        <div style={styles.successIcon}>
          ✓
        </div>

        {/* BRAND */}
        <p style={styles.brand}>
          EVENTFLOW
        </p>

        {/* TITLE */}
        <h1 style={styles.title}>
          Payment Successful
        </h1>

        <p style={styles.description}>
          Your payment has been successfully
          verified.
        </p>

        {/* EVENT DETAILS */}
        {event?.name && (
          <div style={styles.eventBox}>

            <span style={styles.label}>
              EVENT
            </span>

            <strong style={styles.eventName}>
              {event.name}
            </strong>

            {event?.date && (
              <span style={styles.eventInfo}>
                📅 {event.date}
              </span>
            )}

            {event?.location && (
              <span style={styles.eventInfo}>
                📍 {event.location}
              </span>
            )}

          </div>
        )}

        {/* PAYMENT DETAILS */}
        <div style={styles.paymentBox}>

          {paymentId && (
            <div style={styles.detailRow}>
              <span style={styles.detailLabel}>
                Payment ID
              </span>

              <span style={styles.detailValue}>
                {paymentId}
              </span>
            </div>
          )}

          {orderId && (
            <div style={styles.detailRow}>
              <span style={styles.detailLabel}>
                Order ID
              </span>

              <span style={styles.detailValue}>
                {orderId}
              </span>
            </div>
          )}

          {registrationId && (
            <div style={styles.detailRow}>
              <span style={styles.detailLabel}>
                Registration ID
              </span>

              <span style={styles.detailValue}>
                {registrationId}
              </span>
            </div>
          )}

        </div>

        {/* INFO */}
        <div style={styles.infoBox}>
          Your payment has been verified
          successfully.
        </div>

        {/* BUTTON */}
        <button
          style={styles.primaryButton}
          onClick={() =>
            navigate("/my-tickets")
          }
        >
          View My Tickets
        </button>

        <button
          style={styles.secondaryButton}
          onClick={() =>
            navigate("/events")
          }
        >
          Explore More Events
        </button>

      </div>
    </div>
  );
};


/* =========================
   STYLES
========================= */

const styles = {

  page: {
    minHeight: "100vh",

    display: "flex",

    alignItems: "center",

    justifyContent: "center",

    padding: "30px 20px",

    background:
      "linear-gradient(135deg, #fffaf0, #fff3d6)",

    boxSizing: "border-box",
  },


  card: {
    width: "100%",

    maxWidth: "560px",

    background: "#ffffff",

    borderRadius: "25px",

    padding: "45px 35px",

    textAlign: "center",

    boxShadow:
      "0 20px 60px rgba(70, 40, 20, 0.12)",

    boxSizing: "border-box",
  },


  successIcon: {
    width: "78px",

    height: "78px",

    margin: "0 auto 20px",

    borderRadius: "50%",

    background: "#e9f8ed",

    color: "#20853b",

    display: "flex",

    alignItems: "center",

    justifyContent: "center",

    fontSize: "42px",

    fontWeight: "700",
  },


  brand: {
    color: "#c51b20",

    fontWeight: "800",

    letterSpacing: "3px",

    fontSize: "12px",

    margin: "0 0 8px",
  },


  title: {
    color: "#29211c",

    fontSize: "32px",

    margin: "10px 0",
  },


  description: {
    color: "#746b64",

    fontSize: "16px",

    lineHeight: "1.6",

    marginBottom: "25px",
  },


  eventBox: {
    padding: "20px",

    background: "#fff8e8",

    borderRadius: "15px",

    display: "flex",

    flexDirection: "column",

    gap: "7px",

    marginBottom: "15px",
  },


  label: {
    color: "#8b8176",

    fontSize: "11px",

    textTransform: "uppercase",

    letterSpacing: "1.5px",
  },


  eventName: {
    color: "#302923",

    fontSize: "19px",

    marginBottom: "5px",
  },


  eventInfo: {
    color: "#665e57",

    fontSize: "13px",
  },


  paymentBox: {
    padding: "18px",

    background: "#fafafa",

    borderRadius: "14px",

    border: "1px solid #eee7de",

    textAlign: "left",
  },


  detailRow: {
    display: "flex",

    flexDirection: "column",

    gap: "4px",

    padding: "8px 0",

    borderBottom: "1px solid #eee",

  },


  detailLabel: {
    fontSize: "11px",

    color: "#8b8176",

    textTransform: "uppercase",

    letterSpacing: "1px",
  },


  detailValue: {
    fontSize: "12px",

    color: "#403831",

    wordBreak: "break-all",
  },


  infoBox: {
    marginTop: "18px",

    padding: "13px",

    borderRadius: "10px",

    background: "#f0faf2",

    color: "#28743b",

    fontSize: "13px",

    lineHeight: "1.5",
  },


  primaryButton: {
    width: "100%",

    marginTop: "25px",

    padding: "15px",

    border: "none",

    borderRadius: "12px",

    background: "#c51b20",

    color: "#ffffff",

    fontSize: "16px",

    fontWeight: "700",

    cursor: "pointer",
  },


  secondaryButton: {
    width: "100%",

    marginTop: "12px",

    padding: "14px",

    border: "1px solid #d9cbb8",

    borderRadius: "12px",

    background: "#ffffff",

    color: "#4f443b",

    fontSize: "15px",

    fontWeight: "600",

    cursor: "pointer",
  },
};


/* =========================
   DEFAULT EXPORT
========================= */

export default PaymentSuccess;