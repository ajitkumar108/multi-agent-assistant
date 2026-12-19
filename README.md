# Agentic Fullstack: Supervisor + ReAct multi-agent assistant

A user asks a question, a **supervisor agent** analyses it and routes it to the right **ReAct sub-agent**, which reasons step by step and calls **tools**. The UI shows that routing live.

```
 Browser  (frontend/, React + Vite, :5173)
    |   GET /api/agents      -> builds the architecture diagram
    |   GET /api/chat/stream -> live routing / thought / action / observation events (SSE)
    v
 Spring Boot (backend/, :8080)
    SupervisorAgent  = LLM + registry of sub-agents + routing prompt with examples
         |  dynamic routing (JSON with confidence; low confidence -> clarifying question)
    ReActAgent xN    = LLM + prompt + few-shot examples + tools
         |
    Tools            sql_query | web_search | knowledge_base (RAG) | order_lookup | refund_request
                     snow_create_ticket | snow_get_ticket | snow_update_ticket (ServiceNow agent)
```

## Folder structure
```
agentic-fullstack/
  README.md            this file
  backend/             Spring Boot 3 / Java 21 / Spring AI   -> backend/README.md
  frontend/            React 18 / Vite                       -> frontend/README.md
```

## Quick start (two terminals)
```bash
# 1) Backend: needs Java 21, Maven and an Azure OpenAI key
cd backend
export AZURE_OPENAI_API_KEY=your-azure-key
mvn spring-boot:run                 # http://localhost:8080

# 2) Frontend: needs Node 20.19+
cd frontend
npm install
npm run dev                         # http://localhost:5173
```
Open http://localhost:5173, click a sample question, and watch the path light up.

## Ports and CORS
Backend `8080`, frontend `5173`. The backend allows browser calls from `localhost:5173` and `localhost:3000` (`app.cors.allowed-origins`). Frontend API URL is `VITE_API_BASE`.

## Add a new agent
Add one entry to `backend/src/main/resources/application.yml` (name, description, prompt, tools, examples). Restart the backend. The supervisor routes to it and the frontend diagram shows it, with no code changes. A brand-new capability needs one new `AgentTool` class.

## Status
- Backend core ReAct loop and the ServiceNow tools (11 unit tests): compiled and tested locally. The real ServiceNow HTTP client needs your instance to test. Full Spring app: not run in the build environment (no Maven Central access), so run `mvn test` and `mvn spring-boot:run` first.
- Frontend: builds with 0 npm vulnerabilities and was exercised in a headless DOM against a simulated event stream. Not yet tested against the live backend.
- RAG (`knowledge_base`) needs a vector store configured. Web search needs a search API key. See `backend/README.md`.

## Read next
- `backend/README.md`: API, guardrails, RAG setup, how to add agents and tools
- `frontend/README.md`: structure, configuration, how the diagram is driven
"# multi-agent-assistant" 
