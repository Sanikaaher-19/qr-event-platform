function StatCard({ label, value }) {
  return <article className="stat-card"><strong>{value}</strong><span>{label}</span></article>
}

export default StatCard
