export function Panel({ kicker, title, subtitle, actions, children, tone = "default" }) {
  return (
    <section className={`panel panel-${tone}`}>
      <header className="panel-header">
        <div>
          {kicker ? <p className="panel-kicker">{kicker}</p> : null}
          {title ? <h2 className="panel-title">{title}</h2> : null}
          {subtitle ? <p className="panel-subtitle">{subtitle}</p> : null}
        </div>
        {actions ? <div className="panel-actions">{actions}</div> : null}
      </header>
      {children}
    </section>
  );
}

export function StatCard({ label, value, hint }) {
  return (
    <article className="stat-card">
      <span>{label}</span>
      <strong>{value}</strong>
      {hint ? <small>{hint}</small> : null}
    </article>
  );
}

export function EmptyState({ title, description, action }) {
  return (
    <div className="empty-state">
      <h3>{title}</h3>
      <p>{description}</p>
      {action ? <div className="empty-state-action">{action}</div> : null}
    </div>
  );
}

export function Banner({ tone, message }) {
  if (!message) {
    return null;
  }

  return <div className={`banner banner-${tone}`}>{message}</div>;
}
