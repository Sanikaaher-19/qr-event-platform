function QRCodeDisplay({ value }) {
  return <div className="qr-code" aria-label="Ticket QR code">{value || 'QR'}</div>
}

export default QRCodeDisplay
