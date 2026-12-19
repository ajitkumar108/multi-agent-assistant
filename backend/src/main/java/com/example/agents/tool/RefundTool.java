package com.example.agents.tool;

import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.atomic.AtomicInteger;
import org.springframework.stereotype.Component;

/**
 * Human-in-the-loop by design: the agent can only REQUEST a refund. The request is queued as
 * PENDING_APPROVAL and a person approves it elsewhere (admin UI / endpoint). Side-effecting tools
 * should never execute irreversibly straight from an LLM decision.
 */
@Component
public class RefundTool implements AgentTool {

    private final AtomicInteger seq = new AtomicInteger(1000);
    private final Map<String, String> pending = new ConcurrentHashMap<>();

    @Override
    public String name() {
        return "refund_request";
    }

    @Override
    public String description() {
        return "Create a refund REQUEST (needs human approval, it is not executed immediately). "
                + "Input format: <orderNumber> | <short reason>.";
    }

    @Override
    public String execute(String input) {
        String[] parts = input.split("\\|", 2);
        String orderId = parts[0].replaceAll("\\D", "");
        if (orderId.isEmpty()) return "ERROR: input must look like '4521 | item arrived damaged'.";
        String reason = parts.length > 1 ? parts[1].trim() : "not given";
        String id = "RF-" + seq.incrementAndGet();
        pending.put(id, orderId + " | " + reason);
        return "Refund request " + id + " for order " + orderId + " created with status PENDING_APPROVAL. "
                + "A human agent will review it. Tell the user it is pending, not completed.";
    }
}
