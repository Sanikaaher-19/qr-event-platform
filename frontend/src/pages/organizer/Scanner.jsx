import { useEffect, useRef, useState } from "react";
import { Link } from "react-router-dom";
import { Html5Qrcode } from "html5-qrcode";
import Sidebar from "../../components/layout/Sidebar";
import { checkinService } from "../../services/checkinService";

const SCANNER_REGION_ID = "eventflow-checkin-reader";

const Scanner = () => {
    const scannerRef = useRef(null);
    const mountedRef = useRef(false);
    const startRunIdRef = useRef(0);
    const lastScanRef = useRef("");
    const [scannerState, setScannerState] = useState("idle");
    const [manualToken, setManualToken] = useState("");
    const [result, setResult] = useState(null);

    useEffect(() => {
        mountedRef.current = true;
        startScanner();

        const stopWhenPageLeaves = () => {
            startRunIdRef.current += 1;
            stopScanner();
        };

        const stopWhenHidden = () => {
            if (document.visibilityState === "hidden") stopWhenPageLeaves();
        };

        window.addEventListener("pagehide", stopWhenPageLeaves);
        document.addEventListener("visibilitychange", stopWhenHidden);

        return () => {
            mountedRef.current = false;
            startRunIdRef.current += 1;
            window.removeEventListener("pagehide", stopWhenPageLeaves);
            document.removeEventListener("visibilitychange", stopWhenHidden);
            stopScanner();
        };
    }, []);

    const startScanner = async () => {
        if (!mountedRef.current) return;

        const runId = startRunIdRef.current + 1;
        startRunIdRef.current = runId;
        setResult(null);
        setScannerState("starting");
        lastScanRef.current = "";

        try {
            await stopScanner();
            const scanner = new Html5Qrcode(SCANNER_REGION_ID);
            scannerRef.current = scanner;

            await scanner.start(
                { facingMode: "environment" },
                { fps: 10, qrbox: { width: 250, height: 250 } },
                (decodedText) => handleScan(decodedText),
                () => {}
            );

            if (!mountedRef.current || startRunIdRef.current !== runId) {
                await stopScannerInstance(scanner);
                return;
            }

            setScannerState("scanning");
        } catch {
            if (!mountedRef.current || startRunIdRef.current !== runId) return;

            setScannerState("camera-error");
            setResult({
                type: "error",
                title: "Camera is not available",
                message: "Use manual QR token entry or allow camera access in the browser.",
            });
        }
    };

    const stopScanner = async () => {
        const scanner = scannerRef.current;
        if (!scanner) return;
        scannerRef.current = null;
        await stopScannerInstance(scanner);
    };

    const stopScannerInstance = async (scanner) => {
        try {
            if (scanner.isScanning) await scanner.stop();
            await scanner.clear();
        } catch {
            // Scanner cleanup can throw if the camera was never started.
        }
    };

    const handleScan = async (rawValue) => {
        if (!mountedRef.current) return;

        const qrToken = extractQrToken(rawValue);
        if (!qrToken || lastScanRef.current === qrToken || scannerState === "checking") return;

        lastScanRef.current = qrToken;
        setScannerState("checking");
        await stopScanner();

        try {
            const checkIn = await checkinService.scan(qrToken);
            if (!mountedRef.current) return;

            setResult({
                type: "success",
                title: "User verified",
                message: "Ticket verified successfully. Ready for next user scan.",
                checkIn,
            });
            setScannerState("result");
        } catch (error) {
            if (!mountedRef.current) return;

            setResult({
                type: "error",
                title: "Check-in failed",
                message: getScanErrorMessage(error),
            });
            setScannerState("result");
        }
    };

    const submitManualScan = (event) => {
        event.preventDefault();
        handleScan(manualToken);
    };

    const scanNext = () => {
        setManualToken("");
        startScanner();
    };

    return (
        <main className="organizer-dashboard scanner-page">
            <Sidebar />

            <section className="dashboard-content scanner-content">
                <header className="dashboard-top scanner-top">
                    <div>
                        <p className="dashboard-kicker">Event day check-in</p>
                        <h1>Scan attendee QR</h1>
                        <p>Point the organizer mobile camera at the ticket QR code.</p>
                    </div>
                    <Link className="dashboard-create-button" to="/dashboard">Back to dashboard</Link>
                </header>

                <section className="scanner-grid">
                    <div className="scanner-panel">
                        <div className="scanner-frame">
                            <div id={SCANNER_REGION_ID} className="scanner-reader" />
                            {scannerState !== "scanning" && scannerState !== "starting" && (
                                <div className="scanner-placeholder">
                                    <span>{scannerState === "checking" ? "Checking..." : "Ready"}</span>
                                </div>
                            )}
                            <span className="scanner-corner scanner-corner-tl" />
                            <span className="scanner-corner scanner-corner-tr" />
                            <span className="scanner-corner scanner-corner-bl" />
                            <span className="scanner-corner scanner-corner-br" />
                        </div>

                        <p className="scanner-status">
                            {scannerState === "starting" && "Starting camera..."}
                            {scannerState === "scanning" && "Camera is active. Scan one QR at a time."}
                            {scannerState === "checking" && "Verifying ticket with backend..."}
                            {scannerState === "camera-error" && "Camera access failed. Manual scan is available."}
                            {scannerState === "result" && (result?.type === "success" ? "Ready for next user scan." : "Scan result is ready.")}
                        </p>

                        <form className="manual-scan-form" onSubmit={submitManualScan}>
                            <label htmlFor="manualQrToken">Manual QR token</label>
                            <div>
                                <input
                                    id="manualQrToken"
                                    value={manualToken}
                                    onChange={(event) => setManualToken(event.target.value)}
                                    placeholder="Paste QR token"
                                />
                                <button type="submit" disabled={!manualToken.trim() || scannerState === "checking"}>
                                    Check
                                </button>
                            </div>
                        </form>
                    </div>

                    <ScanResult result={result} onScanNext={scanNext} />
                </section>
            </section>
        </main>
    );
};

const ScanResult = ({ result, onScanNext }) => {
    if (!result) {
        return (
            <aside className="scan-result scan-result-empty">
                <span>QR</span>
                <h2>Waiting for scan</h2>
                <p>Success, duplicate, invalid, and closed-event responses will appear here.</p>
            </aside>
        );
    }

    const checkIn = result.checkIn || {};
    const checkedInAt = checkIn.checkedInAt
        ? new Intl.DateTimeFormat("en-IN", { hour: "numeric", minute: "2-digit", hour12: true }).format(new Date(checkIn.checkedInAt))
        : "";

    return (
        <aside className={`scan-result scan-result-${result.type}`}>
            <span className="scan-result-mark">{result.type === "success" ? <CheckIcon /> : "!"}</span>
            <h2>{result.title}</h2>
            <p>{result.message}</p>

            {result.type === "success" && (
                <>
                    <div className="scan-ready-note">Ready for next user scan</div>
                    <dl className="scan-ticket-details">
                        <div>
                            <dt>Attendee</dt>
                            <dd>{checkIn.attendeeName || "Attendee"}</dd>
                        </div>
                        <div>
                            <dt>Email</dt>
                            <dd>{checkIn.attendeeEmail || "Not available"}</dd>
                        </div>
                        <div>
                            <dt>Ticket</dt>
                            <dd>{checkIn.ticketNumber || "Verified"}</dd>
                        </div>
                        <div>
                            <dt>Time</dt>
                            <dd>{checkedInAt || "Just now"}</dd>
                        </div>
                    </dl>
                </>
            )}

            <button type="button" className="dashboard-create-button" onClick={onScanNext}>
                {result.type === "success" ? "Scan next user" : "Try again"}
            </button>
        </aside>
    );
};

const CheckIcon = () => (
    <svg viewBox="0 0 24 24" aria-hidden="true">
        <path fill="none" stroke="currentColor" strokeLinecap="round" strokeLinejoin="round" strokeWidth="3" d="m5 12 4 4L19 6" />
    </svg>
);

const extractQrToken = (value) => {
    const cleanedValue = String(value || "").trim();
    if (!cleanedValue) return "";

    try {
        const parsedUrl = new URL(cleanedValue);
        return parsedUrl.searchParams.get("qrToken")
            || parsedUrl.searchParams.get("token")
            || parsedUrl.pathname.split("/").filter(Boolean).pop()
            || cleanedValue;
    } catch {
        return cleanedValue;
    }
};

const getScanErrorMessage = (error) => {
    if (error.response?.data?.message) return error.response.data.message;
    if (error.response?.status === 403) return "This organizer account is not allowed to check in this ticket.";
    if (error.response?.status === 401) return "Your session expired. Please log in again.";
    return "This ticket could not be checked in.";
};

export default Scanner;
