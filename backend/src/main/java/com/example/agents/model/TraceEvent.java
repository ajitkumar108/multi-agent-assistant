package com.example.agents.model;

import java.time.Instant;

/** One step of the reasoning trace. The front-end uses these to animate routing and tool calls live. */
public record TraceEvent(String type, String actor, String content, Instant at) {
    // type: ROUTING | THOUGHT | ACTION | OBSERVATION | ANSWER | ERROR
    public static TraceEvent of(String type, String actor, String content) {
        return new TraceEvent(type, actor, content, Instant.now());
    }
}
