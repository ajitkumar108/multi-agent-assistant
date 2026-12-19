# Frontend: React + Vite

Single-page UI for the multi-agent backend. It draws the architecture as a live diagram and lights up the path (supervisor, chosen agent, tools, final answer) as trace events stream in.

## Run
Requirements: Node 20.19+ (or 22.12+).

```bash
npm install
npm run dev        # http://localhost:5173
npm run build      # production build in dist/
npm run preview    # serve the production build
```
Start the backend first (see `../backend/README.md`), otherwise the page shows "Cannot reach the backend".

## Configuration
The backend URL comes from `VITE_API_BASE` (default `http://localhost:8080`). Copy `.env.example` to `.env.local` to change it.
The dev server is fixed to port 5173 because the backend's CORS whitelist allows `localhost:5173` and `localhost:3000`. If you serve the UI from another origin, add it to `app.cors.allowed-origins` in the backend's `application.yml`.

## How it talks to the backend
| Call | Used for |
|---|---|
| `GET /api/agents` | Builds the diagram from live agent and tool definitions. A new agent added in the backend YAML appears with no UI change. |
| `GET /api/chat/stream?query=...` (EventSource) | Live events: `routing`, `thought`, `action`, `observation`, `answer`, `final` |

## Layout
```
index.html
vite.config.js
.env.example
src/
  main.jsx
  App.jsx                    page, input, sample questions, validation, error display
  api.js                     API base URL, fetchAgents, openStream (the only place that knows endpoints)
  hooks/useChatStream.js     opens the SSE stream, collects events, tracks busy/error/answer
  lib/active.js              pure function: events -> which nodes/edges are lit
  components/Diagram.jsx     SVG architecture diagram, layout computed from the agent list
  components/TraceLog.jsx    expandable trace rows
  components/AnswerCard.jsx  final answer, routing pills, "needs more detail" notice
  styles.css                 light and dark mode
```

## Notes
- All server text is rendered as React text (no `dangerouslySetInnerHTML`), so model or tool output cannot inject HTML.
- If the stream drops before the `final` event, the UI shows an error and re-enables the form.
- Verified: production build succeeds, `npm audit` reports 0 vulnerabilities, the dev server starts on 5173, and the app was mounted in a headless DOM against a simulated event stream (diagram built, correct path highlighted, trace and answer rendered, empty-input validation). It was not tested against the live backend or in a real browser.
