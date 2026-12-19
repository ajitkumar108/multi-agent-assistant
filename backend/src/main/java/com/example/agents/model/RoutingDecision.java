package com.example.agents.model;

import com.fasterxml.jackson.annotation.JsonIgnoreProperties;

/** Structured output the supervisor LLM must return. agent = a registry name, "none", or "FINISH". */
@JsonIgnoreProperties(ignoreUnknown = true)
public record RoutingDecision(String agent, String reason, double confidence, String clarification) {}
