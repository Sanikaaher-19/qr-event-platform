function AttendeeCard({ attendee }) {
  return <article className="attendee-card"><h2>{attendee?.name || 'Attendee'}</h2></article>
}

export default AttendeeCard
