package com.example.agents.agent;

import static org.junit.jupiter.api.Assertions.*;

import com.example.agents.config.AgentsProperties.AgentDefinition;
import com.example.agents.llm.LlmClient;
import com.example.agents.model.AgentResult;
import com.example.agents.tool.AgentTool;
import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.Deque;
import java.util.List;
import org.junit.jupiter.api.Test;

class ReActAgentTest {

    private final AgentTool echo = new AgentTool() {
        public String name() { return "echo"; }
        public String description() { return "echoes input"; }
        public String execute(String in) { return "echo:" + in; }
    };

    @Test
    void callsToolThenAnswers() {
        Deque<String> script = new ArrayDeque<>(List.of(
                "Thought: need data\nAction: echo\nAction Input: hi",
                "Thought: done\nFinal Answer: got echo:hi"));
        LlmClient llm = (system, user) -> script.poll();
        var def = new AgentDefinition("t", "d", "You are a test agent.", List.of("echo"), List.of(), List.of(), 3);

        List<String> types = new ArrayList<>();
        AgentResult r = new ReActAgent(def, List.of(echo), llm, 5).run("q", e -> types.add(e.type()));

        assertEquals("got echo:hi", r.answer());
        assertTrue(r.completed());
        assertEquals(2, r.steps());
        assertEquals(List.of("THOUGHT", "ACTION", "OBSERVATION", "THOUGHT", "ANSWER"), types);
    }

    @Test
    void unknownToolBecomesObservationNotCrash() {
        Deque<String> script = new ArrayDeque<>(List.of(
                "Thought: try\nAction: nope\nAction Input: x",
                "Thought: ok\nFinal Answer: recovered"));
        var def = new AgentDefinition("t", "d", "p", List.of("echo"), List.of(), List.of(), 3);
        AgentResult r = new ReActAgent(def, List.of(echo), (s, u) -> script.poll(), 5).run("q", e -> { });
        assertEquals("recovered", r.answer());
    }

    @Test
    void stopsAtMaxStepsWithBestEffortAnswer() {
        LlmClient llm = (system, user) -> user.contains("out of steps")
                ? "Final Answer: partial"
                : "Thought: again\nAction: echo\nAction Input: loop";
        var def = new AgentDefinition("t", "d", "p", List.of("echo"), List.of(), List.of(), 2);
        AgentResult r = new ReActAgent(def, List.of(echo), llm, 5).run("q", e -> { });
        assertFalse(r.completed());
        assertEquals("partial", r.answer());
    }
}
