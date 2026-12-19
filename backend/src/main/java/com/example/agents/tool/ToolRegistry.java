package com.example.agents.tool;

import java.util.List;
import java.util.Map;
import java.util.function.Function;
import java.util.stream.Collectors;
import org.springframework.stereotype.Component;

@Component
public class ToolRegistry {

    private final Map<String, AgentTool> tools;

    public ToolRegistry(List<AgentTool> all) {
        this.tools = all.stream().collect(Collectors.toUnmodifiableMap(AgentTool::name, Function.identity()));
    }

    /** Fails fast at startup if a YAML definition references a tool that does not exist. */
    public List<AgentTool> resolve(List<String> names) {
        return names.stream().map(n -> {
            AgentTool t = tools.get(n);
            if (t == null) throw new IllegalStateException("Unknown tool '" + n + "'. Available: " + tools.keySet());
            return t;
        }).toList();
    }
}
