import { useCallback, useEffect, useRef, useState } from 'react';
import { openStream } from '../api.js';

const EVENT_TYPES = ['routing', 'thought', 'action', 'observation', 'answer'];

export function useChatStream() {
  const [events, setEvents] = useState([]);
  const [answer, setAnswer] = useState(null);
  const [busy, setBusy] = useState(false);
  const [started, setStarted] = useState(false);
  const [error, setError] = useState('');
  const esRef = useRef(null);
  const doneRef = useRef(false);

  const close = useCallback(() => {
    if (esRef.current) { esRef.current.close(); esRef.current = null; }
  }, []);

  const ask = useCallback((query) => {
    close();
    doneRef.current = false;
    setEvents([]); setAnswer(null); setError(''); setBusy(true); setStarted(true);

    const es = openStream(query);
    esRef.current = es;
    EVENT_TYPES.forEach((kind) =>
      es.addEventListener(kind, (ev) => {
        const data = JSON.parse(ev.data);
        setEvents((prev) => [...prev, { ...data, kind }]);
      })
    );
    es.addEventListener('final', (ev) => {
      doneRef.current = true;
      close();
      setAnswer(JSON.parse(ev.data));
      setBusy(false);
    });
    es.onerror = () => {
      if (doneRef.current) return;
      close();
      setBusy(false);
      setError('Something went wrong. Check that the backend is running and its AI API key is set, then try again.');
    };
  }, [close]);

  useEffect(() => close, [close]);

  return { events, answer, busy, started, error, ask };
}
