import { Link } from "react-router-dom";

const logoModules = import.meta.glob("../../assets/logo.{png,jpg,jpeg,webp,svg}", {
    eager: true,
    query: "?url",
    import: "default",
});

const logoSrc = Object.values(logoModules)[0];

const BrandLogo = ({ className = "brand-logo" }) => (
    <Link to="/" className={className} aria-label="EventFlow home">
        {logoSrc ? (
            <img src={logoSrc} alt="EventFlow" />
        ) : (
            <>
                <span className="brand-ticket" aria-hidden="true">
                    <span>QR</span>
                </span>
                <span className="brand-wordmark">
                    <strong>EVENT</strong>
                    <strong>FLOW</strong>
                    <small>Scan. Book. Celebrate.</small>
                </span>
            </>
        )}
    </Link>
);

export default BrandLogo;
