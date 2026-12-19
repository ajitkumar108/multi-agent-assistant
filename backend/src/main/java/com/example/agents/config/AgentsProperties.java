package com.example.agents.config;

import java.util.List;
import org.springframework.boot.context.properties.ConfigurationProperties;

/**
 * Everything about the agent system lives in application.yml.
 * Add a new sub-agent = add a new entry under agents.definitions. No Java changes needed
 * (unless it needs a brand-new tool, which is one new AgentTool bean).
 */
@ConfigurationProperties(prefix = "agents")
public record AgentsProperties(
        double confidenceThreshold,
        int maxHops,
        long toolTimeoutSeconds,
        List<AgentDefinition> definitions) {

    public AgentsProperties {
        if (confidenceThreshold <= 0) confidenceThreshold = 0.6;
        if (maxHops <= 0) maxHops = 1;
        if (toolTimeoutSeconds <= 0) toolTimeoutSeconds = 15;
        if (definitions == null) definitions = List.of();
    }

    /** One ReAct sub-agent: LLM prompt + few-shot examples + the tools it may use. */
    public record AgentDefinition(
            String name,
            String description,
            String prompt,
            List<String> tools,
            List<String> examples,       // sample user queries -> used by the supervisor's routing prompt
            List<String> reactExamples,  // sample Thought/Action/Observation traces -> used by this agent
            int maxSteps) {

        public AgentDefinition {
            if (tools == null) tools = List.of();
            if (examples == null) examples = List.of();
            if (reactExamples == null) reactExamples = List.of();
            if (maxSteps <= 0) maxSteps = 6;
        }
    }
}
