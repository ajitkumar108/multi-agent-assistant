// Single place that knows where the backend is and which endpoints exist.
export const API_BASE = import.meta.env.VITE_API_BASE ?? 'http://localhost:8080';

export async function fetchAgents() {
  const res = await fetch(`${API_BASE}/api/agents`);
  if (!res.ok) throw new Error(`GET /api/agents failed (${res.status})`);
  return res.json();
}

/** Server-Sent Events: routing, thought, action, observation, answer, final. */
export function openStream(query) {
  return new EventSource(`${API_BASE}/api/chat/stream?query=${encodeURIComponent(query)}`);
}
