package com.example.agents.agent;

import com.example.agents.config.AgentsProperties;
import com.example.agents.config.AgentsProperties.AgentDefinition;
import com.example.agents.llm.LlmClient;
import com.example.agents.tool.ToolRegistry;
import java.util.Collection;
import java.util.LinkedHashMap;
import java.util.Map;
import org.springframework.stereotype.Component;

/** Builds one ReActAgent per YAML definition at startup. The supervisor reads this registry to route. */
@Component
public class AgentRegistry {

    private final Map<String, ReActAgent> agents = new LinkedHashMap<>();

    public AgentRegistry(AgentsProperties props, ToolRegistry tools, LlmClient llm) {
        for (AgentDefinition d : props.definitions()) {
            if (agents.containsKey(d.name())) throw new IllegalStateException("Duplicate agent name: " + d.name());
            agents.put(d.name(), new ReActAgent(d, tools.resolve(d.tools()), llm, props.toolTimeoutSeconds()));
        }
    }

    public boolean contains(String name) {
        return name != null && agents.containsKey(name);
    }

    public ReActAgent get(String name) {
        return agents.get(name);
    }

    public Collection<AgentDefinition> definitions() {
        return agents.values().stream().map(ReActAgent::definition).toList();
    }
}
