function TicketCard({ ticket }) {
  return <article className="ticket-card"><h2>{ticket?.number || 'Ticket'}</h2></article>
}

export default TicketCard
