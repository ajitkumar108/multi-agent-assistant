import { useState } from 'react';

function Row({ ev }) {
  const [open, setOpen] = useState(false);
  return (
    <div className="row">
      <div className={`tag ${ev.kind}`}>{ev.kind}</div>
      <div className="body">
        <div className="actor">{ev.actor}</div>
        <div
          className={`txt ${open ? 'open' : ''}`}
          title="Click to expand"
          onClick={() => setOpen((o) => !o)}
        >
          {ev.content}
        </div>
      </div>
    </div>
  );
}

export default function TraceLog({ events }) {
  return (
    <section className="card">
      <h2>Trace</h2>
      {events.length === 0 ? (
        <span className="muted">
          Run a query to see the supervisor's routing and each agent's thoughts, tool calls and observations.
        </span>
      ) : (
        events.map((ev, i) => <Row key={i} ev={ev} />)
      )}
    </section>
  );
}
