package com.example.agents.llm;

import java.util.List;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.ai.chat.messages.SystemMessage;
import org.springframework.ai.chat.messages.UserMessage;
import org.springframework.ai.chat.model.ChatModel;
import org.springframework.ai.chat.prompt.Prompt;
import org.springframework.stereotype.Component;

/**
 * Uses ChatModel with explicit messages on purpose: ChatClient's .system(String) runs the text through a
 * template engine, which would choke on the JSON braces in our routing/ReAct prompts.
 * Includes simple retry with backoff (guardrail for transient provider errors).
 */
@Component
public class SpringAiLlmClient implements LlmClient {

    private static final Logger log = LoggerFactory.getLogger(SpringAiLlmClient.class);
    private static final int MAX_ATTEMPTS = 3;

    private final ChatModel chatModel;

    public SpringAiLlmClient(ChatModel chatModel) {
        this.chatModel = chatModel;
    }

    @Override
    public String complete(String system, String user) {
        RuntimeException last = null;
        for (int attempt = 1; attempt <= MAX_ATTEMPTS; attempt++) {
            try {
                var response = chatModel.call(new Prompt(List.of(new SystemMessage(system), new UserMessage(user))));
                return response.getResult().getOutput().getText();
            } catch (RuntimeException e) {
                last = e;
                log.warn("LLM call failed (attempt {}/{}): {}", attempt, MAX_ATTEMPTS, e.getMessage());
                try {
                    Thread.sleep(500L * attempt);
                } catch (InterruptedException ie) {
                    Thread.currentThread().interrupt();
                    break;
                }
            }
        }
        throw new LlmException("LLM unavailable after " + MAX_ATTEMPTS + " attempts", last);
    }
}
