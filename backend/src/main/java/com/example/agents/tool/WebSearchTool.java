package com.example.agents.tool;

import com.fasterxml.jackson.databind.JsonNode;
import java.util.Map;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.MediaType;
import org.springframework.stereotype.Component;
import org.springframework.web.client.RestClient;

/** Tavily-style search API. Verify the request/response shape against your provider's docs before production. */
@Component
public class WebSearchTool implements AgentTool {

    private final RestClient http = RestClient.create();

    @Value("${tools.web-search.api-key:}")
    private String apiKey;

    @Override
    public String name() {
        return "web_search";
    }

    @Override
    public String description() {
        return "Search the public web for current information. Input: a search query string. Returns titles, URLs and snippets.";
    }

    @Override
    public String execute(String query) {
        if (apiKey == null || apiKey.isBlank()) {
            return "Web search is not configured (set tools.web-search.api-key). Tell the user you cannot browse right now.";
        }
        JsonNode res = http.post()
                .uri("https://api.tavily.com/search")
                .header("Authorization", "Bearer " + apiKey)
                .contentType(MediaType.APPLICATION_JSON)
                .body(Map.of("query", query, "max_results", 5))
                .retrieve()
                .body(JsonNode.class);

        StringBuilder sb = new StringBuilder();
        int i = 1;
        for (JsonNode r : res.path("results")) {
            String snippet = r.path("content").asText("");
            if (snippet.length() > 300) snippet = snippet.substring(0, 300) + "...";
            sb.append(i++).append(". ").append(r.path("title").asText()).append(" - ")
              .append(r.path("url").asText()).append("\n   ").append(snippet).append("\n");
        }
        return sb.isEmpty() ? "No results." : sb.toString();
    }
}
