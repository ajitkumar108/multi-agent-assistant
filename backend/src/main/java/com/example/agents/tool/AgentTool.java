package com.example.agents.tool;

/**
 * A capability a ReAct agent can call. Implement as a Spring @Component and reference it by name()
 * from an agent definition in application.yml (dynamic tool binding).
 * Tools should return errors as text (not throw) whenever the LLM could recover by retrying.
 */
public interface AgentTool {
    String name();

    /** Shown to the LLM: what the tool does and the exact input format it expects. */
    String description();

    String execute(String input) throws Exception;
}
