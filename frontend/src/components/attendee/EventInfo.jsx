function EventInfo({ event }) {
  return <section className="event-info"><h1>{event?.name || 'Event details'}</h1></section>
}

export default EventInfo
