package com.example.agents.model;

import java.util.List;

public record ChatReply(String answer, List<String> routedTo, boolean needsClarification, List<TraceEvent> trace) {}
