function EventCard({ event }) {
  return <article className="event-card"><h2>{event?.name || 'Untitled event'}</h2></article>
}

export default EventCard
