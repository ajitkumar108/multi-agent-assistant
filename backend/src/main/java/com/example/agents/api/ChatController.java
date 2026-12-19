package com.example.agents.api;

import com.example.agents.agent.AgentRegistry;
import com.example.agents.agent.SupervisorAgent;
import com.example.agents.model.ChatReply;
import jakarta.validation.Valid;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;
import java.io.IOException;
import java.util.List;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import org.springframework.http.MediaType;
import org.springframework.validation.annotation.Validated;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.servlet.mvc.method.annotation.SseEmitter;

@RestController
@RequestMapping("/api")
@Validated
public class ChatController {

    private static final ExecutorService STREAM_POOL = Executors.newVirtualThreadPerTaskExecutor();

    private final SupervisorAgent supervisor;
    private final AgentRegistry registry;

    public ChatController(SupervisorAgent supervisor, AgentRegistry registry) {
        this.supervisor = supervisor;
        this.registry = registry;
    }

    public record AgentInfo(String name, String description, List<String> tools) {}

    /** Lets the UI render the architecture diagram from live config instead of hard-coding it. */
    @GetMapping("/agents")
    public List<AgentInfo> agents() {
        return registry.definitions().stream()
                .map(d -> new AgentInfo(d.name(), d.description(), d.tools())).toList();
    }

    /** Simple request/response: returns the answer plus the full trace. */
    @PostMapping("/chat")
    public ChatReply chat(@Valid @RequestBody ChatRequest req) {
        return supervisor.handle(req.query(), e -> { });
    }

    /**
     * Live trace over Server-Sent Events. Event names: routing, thought, action, observation, answer, final.
     * "final" carries the complete ChatReply JSON.
     */
    @GetMapping(value = "/chat/stream", produces = MediaType.TEXT_EVENT_STREAM_VALUE)
    public SseEmitter stream(@RequestParam @NotBlank @Size(max = 2000) String query) {
        SseEmitter emitter = new SseEmitter(120_000L);
        STREAM_POOL.submit(() -> {
            try {
                ChatReply reply = supervisor.handle(query, e -> send(emitter, e.type().toLowerCase(), e));
                send(emitter, "final", reply);
                emitter.complete();
            } catch (Exception ex) {
                emitter.completeWithError(ex);
            }
        });
        return emitter;
    }

    private void send(SseEmitter emitter, String name, Object data) {
        try {
            emitter.send(SseEmitter.event().name(name).data(data, MediaType.APPLICATION_JSON));
        } catch (IOException | IllegalStateException ignored) {
            // client disconnected
        }
    }
}
