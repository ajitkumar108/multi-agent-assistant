# Backend: Supervisor + ReAct agents (Spring Boot 3, Java 21, Spring AI)

REST + Server-Sent Events API. A supervisor agent routes each query to a ReAct sub-agent, which reasons and calls tools.

```
POST /api/chat, GET /api/chat/stream
        |
 SupervisorAgent   LLM + AgentRegistry + routing prompt with examples -> JSON {agent, reason, confidence, clarification}
        |
 ReActAgent x N    LLM + prompt + few-shot examples + tools; Thought -> Action -> Observation loop
        |
 AgentTool beans   sql_query | web_search | knowledge_base (RAG) | order_lookup | refund_request | snow_create_ticket | snow_get_ticket | snow_update_ticket
```

## Run
Requirements: Java 21, Maven, an Azure OpenAI / AI Foundry key (the LLM URL is `spring.ai.openai.base-url` in `backend/src/main/resources/application.yml`).

```bash
export AZURE_OPENAI_API_KEY=your-azure-key
export TAVILY_API_KEY=...      # optional: enables web_search
mvn spring-boot:run            # http://localhost:8080
mvn test
```

## Configure the LLM (Azure OpenAI / AI Foundry)
Edit `src/main/resources/application.yml`:
```yaml
spring.ai.openai:
  base-url: https://<your-resource>.services.ai.azure.com/openai/v1
  api-key: ${AZURE_OPENAI_API_KEY}
  chat:
    completions-path: /chat/completions
    options:
      model: <your-deployment-name>
```
`base-url` is the endpoint, `api-key` is the secret (use the environment variable), and `model` must be your Azure deployment name. `completions-path` avoids a doubled `/v1` because the base URL already ends in `/openai/v1`. A 404 on the first call usually means a wrong deployment name or path.

## API
| Method | Path | Purpose |
|---|---|---|
| POST | `/api/chat` `{"query":"..."}` | Answer plus the full trace |
| GET | `/api/chat/stream?query=...` | Live trace over SSE. Events: `routing`, `thought`, `action`, `observation`, `answer`, `final` |
| GET | `/api/agents` | Live agents and their tools (the frontend draws its diagram from this) |
| POST | `/api/kb/ingest` `{"source","text"}` | Add documents to the RAG store |

`ChatReply`: `{ answer, routedTo[], needsClarification, trace[ {type, actor, content, at} ] }`

```bash
curl -s localhost:8080/api/chat -H 'Content-Type: application/json' \
  -d '{"query":"Top 3 products by revenue last quarter"}'
curl -N "localhost:8080/api/chat/stream?query=Where%20is%20my%20order%204522"
```

## Layout
```
pom.xml
src/main/java/com/example/agents/
  AgentsApplication.java
  config/    AgentsProperties (YAML -> agent definitions), CorsConfig
  llm/       LlmClient, SpringAiLlmClient (retry + backoff), LlmException
  model/     TraceEvent, AgentResult, RoutingDecision, ChatReply
  agent/     SupervisorAgent, ReActAgent, AgentRegistry
  tool/      AgentTool, ToolRegistry, SqlQueryTool, WebSearchTool, KnowledgeBaseTool, OrderLookupTool, RefundTool
  servicenow/ ServiceNowProperties, ServiceNowClient (Table API), ServiceNowApi, Snow{Create,Get,Update}TicketTool
  api/       ChatController, KnowledgeIngestController, GlobalExceptionHandler, ChatRequest
src/main/resources/
  application.yml       ALL agents, prompts, examples and tool bindings live here
  schema.sql, data.sql  demo sales data for sql_query (in-memory H2)
src/test/java/.../ReActAgentTest.java, ServiceNowToolsTest.java
```

## CORS
Browsers may call the API from the origins in `app.cors.allowed-origins` (default `http://localhost:3000,http://localhost:5173`). Change it in `application.yml` for other hosts.

## ServiceNow agent
`servicenow_agent` creates, reads and updates ServiceNow tickets (incidents) through the ServiceNow **Table API**. The supervisor routes to it when the user wants to raise a ticket, check a ticket by number, or update/comment on one.

| Tool | Does | ServiceNow call |
|---|---|---|
| `snow_create_ticket` | Creates a ticket. Input is JSON: `short_description` (required), `description`, `urgency`, `impact`, `category`, `subcategory` | `POST /api/now/table/incident` |
| `snow_get_ticket` | Returns summary, state, priority, assignee, dates, description for a ticket number | `GET /api/now/table/incident?sysparm_query=number=INC...` |
| `snow_update_ticket` | Updates a ticket by number: `short_description`, `description`, `urgency`, `impact`, `state`, `comments`, `work_notes` | lookup by number, then `PATCH /api/now/table/incident/{sys_id}` |

### Configure (`application.yml` + environment variables)
```yaml
servicenow:
  base-url: ${SERVICENOW_URL:}          # https://<your-instance>.service-now.com
  username: ${SERVICENOW_USERNAME:}
  password: ${SERVICENOW_PASSWORD:}
  bearer-token: ${SERVICENOW_TOKEN:}    # optional: OAuth token, used instead of username/password
  table: incident
  blocked-states: [6, 7]
```
```powershell
# Windows PowerShell (same terminal that runs the backend)
$env:SERVICENOW_URL="https://dev12345.service-now.com"
$env:SERVICENOW_USERNAME="your-user"
$env:SERVICENOW_PASSWORD="your-password"
```
```bash
# Mac / Linux
export SERVICENOW_URL=https://dev12345.service-now.com SERVICENOW_USERNAME=your-user SERVICENOW_PASSWORD=your-password
```
If ServiceNow is not configured the app still starts, and the agent tells the user the integration is unavailable.

### Try it (Postman / curl: `POST http://localhost:8080/api/chat`)
```bash
curl -X POST "http://localhost:8080/api/chat" -H "Content-Type: application/json" \
  -d '{"query":"Create a ticket, my laptop cannot connect to the VPN since this morning"}'
curl -X POST "http://localhost:8080/api/chat" -H "Content-Type: application/json" \
  -d '{"query":"What is the status of INC0010023?"}'
curl -X POST "http://localhost:8080/api/chat" -H "Content-Type: application/json" \
  -d '{"query":"Add a comment to INC0010023 that I am still blocked"}'
```

### Guardrails
- Only whitelisted fields can be written; unknown fields are rejected.
- The assistant cannot set Resolved/Closed (`blocked-states`). A person must do that in ServiceNow.
- If the summary or ticket number is missing, the agent asks the user instead of guessing.
- Errors from ServiceNow come back as short, credential-free messages; credentials are never logged or sent to the LLM.
- Update first looks the ticket up, so an unknown number changes nothing.

### Adapting to your own API
This follows the standard ServiceNow Table API with Basic or Bearer auth. If your Jupyter calls differ (different endpoint, custom table, OAuth token flow, extra headers or fields), the only file to change is `servicenow/ServiceNowClient.java` (HTTP) and the field whitelists in the `Snow*Tool` classes.
Before production add per-user authorisation (for example only allow users to read or update tickets they raised), because any user of the chat could otherwise reference any ticket number.

## Add a new sub-agent (no routing code)
1. Add an entry under `agents.definitions` in `application.yml`: `name`, `description`, `prompt`, `tools`, `examples` (sample user queries, used for routing), `react-examples` (sample Thought/Action traces).
2. If it needs a new capability, add one `@Component` implementing `AgentTool` and reference its `name()`.

The supervisor prompt is rebuilt from the registry and the frontend diagram from `/api/agents`, so both pick the new agent up automatically.

## Enable RAG (knowledge_base tool)
Until a vector store exists the tool replies "not configured". To activate it:
1. Add a store starter, for example `spring-ai-starter-vector-store-pgvector`, plus an embedding model, and configure `spring.datasource` and `spring.ai.vectorstore.*`.
2. Ingest documents: `curl -X POST localhost:8080/api/kb/ingest -H 'Content-Type: application/json' -d '{"source":"hr-handbook.pdf","text":"..."}'`

If you point the default DataSource at Postgres for pgvector, give `sql_query` its own read-only DataSource (the demo uses the default one, in-memory H2).

## Design choices and guardrails
- Registry-driven routing; structured JSON output with a confidence score. Below `agents.confidence-threshold` the supervisor asks a clarifying question instead of guessing.
- Optional multi-hop (`agents.max-hops` > 1): chain agents, then synthesise one answer.
- ReAct step cap with a forced best-effort final answer; per-tool timeout; observations truncated.
- Tool errors come back as observations so the agent can self-correct (for example fix its own SQL). Unknown tools do not crash the loop. Startup fails fast if YAML references a missing tool.
- `sql_query` allows a single SELECT only. In production also use a read-only database user.
- `refund_request` only queues a request (PENDING_APPROVAL). The LLM never performs irreversible actions directly.
- Prompts tell the model to treat tool output and query text as data (prompt-injection hygiene).
- LLM calls retry 3 times with backoff; provider failures map to HTTP 502.

## Verified vs not verified
- The core ReAct loop was compiled and exercised locally (tool call, unknown-tool recovery, max-steps fallback).
- The ServiceNow tools (validation, guardrails, formatting) were compiled and their 11 unit tests pass against a fake ServiceNow. `ServiceNowClient` (the real HTTP calls) was NOT run: it needs your instance and Spring, so test it with your credentials.
- The full Spring app was NOT run in the build environment (no Maven Central access). Run `mvn test` and `mvn spring-boot:run` first.
- `WebSearchTool` assumes a Tavily-style API. Verify the request and response shape against your provider's docs.

## Next steps
Authentication and rate limiting (protect `/api/kb/ingest`), conversation memory, metrics and tracing, a routing test set in CI, an approval screen for queued refunds, streaming of answer tokens.
