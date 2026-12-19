import { useEffect, useMemo, useState } from 'react';
import { fetchAgents } from './api.js';
import { useChatStream } from './hooks/useChatStream.js';
import { deriveActive } from './lib/active.js';
import Diagram from './components/Diagram.jsx';
import AnswerCard from './components/AnswerCard.jsx';
import TraceLog from './components/TraceLog.jsx';

const SAMPLES = [
  'Top 5 products by revenue last quarter',
  'What does our travel policy say about hotel limits?',
  'Where is my order 4522?',
  'I want a refund for order 4521',
  'Create a ticket, my laptop cannot connect to the VPN',
  'What is the status of INC0010023?',
  'hello',
];

export default function App() {
  const [agents, setAgents] = useState([]);
  const [agentsError, setAgentsError] = useState('');
  const [query, setQuery] = useState('');
  const [formError, setFormError] = useState('');
  const { events, answer, busy, started, error, ask } = useChatStream();

  useEffect(() => {
    fetchAgents().then(setAgents).catch(() =>
      setAgentsError('Cannot reach the backend. Is the Spring Boot app running on the configured API base URL?')
    );
  }, []);

  const active = useMemo(() => deriveActive(events), [events]);

  function submit(q) {
    const text = q.trim();
    if (!text) return setFormError('Enter a question first');
    if (text.length > 2000) return setFormError('Keep your question under 2000 characters');
    setFormError('');
    ask(text);
  }

  const shownError = formError || error || agentsError;

  return (
    <main>
      <h1>Multi-agent assistant</h1>
      <p className="muted">
        A supervisor routes your question to a ReAct agent, which reasons and calls tools. Watch the path light up.
      </p>

      <div className="chips">
        {SAMPLES.map((s) => (
          <button key={s} disabled={busy} onClick={() => { setQuery(s); submit(s); }}>{s}</button>
        ))}
      </div>

      <form className="inputrow" onSubmit={(e) => { e.preventDefault(); submit(query); }}>
        <label className="sr" htmlFor="q">Your question</label>
        <input
          id="q" type="text" maxLength={2000} autoComplete="off" value={query}
          placeholder="Ask about sales, policies, news or an order"
          onChange={(e) => { setQuery(e.target.value); setFormError(''); }}
        />
        <button type="submit" className="primary" disabled={busy}>{busy ? 'Working\u2026' : 'Ask'}</button>
      </form>
      <div className="err" role="alert">{shownError}</div>

      <section className="card">
        {agents.length > 0
          ? <Diagram agents={agents} active={active} running={busy || (started && events.length > 0)} />
          : <span className="muted">Loading architecture&hellip;</span>}
      </section>

      <AnswerCard answer={answer} />
      <TraceLog events={events} />
    </main>
  );
}
