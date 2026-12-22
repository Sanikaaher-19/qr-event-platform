import React from "react";
import { useLocation, useNavigate } from "react-router-dom";

const PaymentFailed = () => {
  const location = useLocation();
  const navigate = useNavigate();

  const {
    event,
    registrationId,
    attendeeId,
    reason,
  } = location.state || {};

  const handleRetry = () => {
    if (!event || !registrationId) {
      navigate("/events");
      return;
    }

    navigate("/payment", {
      state: {
        event,
        registrationId,
        attendeeId,
      },
    });
  };

  return (
    <div style={styles.page}>
      <div style={styles.card}>

        {/* Failed Icon */}
        <div style={styles.failedIcon}>
          ×
        </div>

        <p style={styles.brand}>
          EVENTFLOW
        </p>

        <h1 style={styles.title}>
          Payment Failed
        </h1>

        <p style={styles.description}>
          Your payment could not be completed.
        </p>

        {/* Failure Reason */}
        {reason && (
          <div style={styles.reasonBox}>
            {reason}
          </div>
        )}

        {/* Event Information */}
        {event?.name && (
          <div style={styles.eventBox}>
            <span style={styles.label}>
              EVENT
            </span>

            <strong style={styles.eventName}>
              {event.name}
            </strong>
          </div>
        )}

        {/* Retry */}
        <button
          style={styles.primaryButton}
          onClick={handleRetry}
        >
          Try Payment Again
        </button>

        {/* Back */}
        <button
          style={styles.secondaryButton}
          onClick={() => navigate("/events")}
        >
          Back to Events
        </button>

      </div>
    </div>
  );
};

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
    maxWidth: "520px",
    background: "#ffffff",
    borderRadius: "25px",
    padding: "45px 35px",
    textAlign: "center",
    boxShadow:
      "0 20px 60px rgba(70, 40, 20, 0.12)",
    boxSizing: "border-box",
  },

  failedIcon: {
    width: "75px",
    height: "75px",
    margin: "0 auto 20px",
    borderRadius: "50%",
    background: "#fff0f0",
    color: "#c51b20",
    display: "flex",
    alignItems: "center",
    justifyContent: "center",
    fontSize: "45px",
    fontWeight: "400",
  },

  brand: {
    color: "#c51b20",
    fontWeight: "800",
    letterSpacing: "3px",
    fontSize: "12px",
    marginBottom: "8px",
  },

  title: {
    color: "#29211c",
    fontSize: "32px",
    margin: "10px 0",
  },

  description: {
    color: "#746b64",
    fontSize: "16px",
    marginBottom: "20px",
  },

  reasonBox: {
    marginTop: "20px",
    padding: "14px",
    background: "#fff0f0",
    color: "#a61d22",
    borderRadius: "10px",
    fontSize: "13px",
    lineHeight: "1.5",
  },

  eventBox: {
    marginTop: "15px",
    padding: "15px",
    background: "#fff8e8",
    borderRadius: "12px",
    display: "flex",
    flexDirection: "column",
    gap: "6px",
  },

  label: {
    color: "#8b8176",
    fontSize: "11px",
    letterSpacing: "1px",
  },

  eventName: {
    color: "#302923",
    fontSize: "16px",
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

export default PaymentFailed;