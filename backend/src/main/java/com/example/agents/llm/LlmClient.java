package com.example.agents.llm;

/** Thin abstraction so agents never depend on a specific provider (and are trivial to unit test). */
@FunctionalInterface
public interface LlmClient {
    String complete(String system, String user);
}
