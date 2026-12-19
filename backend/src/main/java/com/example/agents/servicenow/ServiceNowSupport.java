package com.example.agents.servicenow;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.regex.Pattern;

/** Shared parsing, validation and formatting helpers for the ServiceNow tools. */
final class ServiceNowSupport {

    static final String NOT_CONFIGURED =
            "ERROR: ServiceNow is not configured (servicenow.base-url and credentials are missing). "
                    + "Tell the user the ticketing integration is unavailable.";
    private static final Pattern TICKET = Pattern.compile("^[A-Z]{2,5}\\d{4,}$");
    private static final String JSON_HINT = "Action Input must be a valid JSON object, e.g. {\"short_description\":\"...\"}";

    private ServiceNowSupport() {}

    /** Parses a JSON object, rejects unknown fields, drops null/blank values. */
    static Map<String, String> parseFields(ObjectMapper mapper, String input, Set<String> allowed) {
        JsonNode node;
        try {
            node = mapper.readTree(input);
        } catch (Exception e) {
            throw new IllegalArgumentException(JSON_HINT);
        }
        if (node == null || !node.isObject()) throw new IllegalArgumentException(JSON_HINT);

        Map<String, String> out = new LinkedHashMap<>();
        List<String> unknown = new ArrayList<>();
        node.fields().forEachRemaining(e -> {
            if (!allowed.contains(e.getKey())) {
                unknown.add(e.getKey());
            } else if (!e.getValue().isNull() && !e.getValue().asText().isBlank()) {
                out.put(e.getKey(), e.getValue().asText().trim());
            }
        });
        if (!unknown.isEmpty()) {
            throw new IllegalArgumentException("Unsupported field(s) " + unknown + ". Allowed fields: " + allowed);
        }
        return out;
    }

    /** urgency and impact must be 1 (high), 2 (medium) or 3 (low). */
    static void validateScale(Map<String, String> fields) {
        for (String key : List.of("urgency", "impact")) {
            String v = fields.get(key);
            if (v != null && !Set.of("1", "2", "3").contains(v)) {
                throw new IllegalArgumentException(key + " must be 1 (high), 2 (medium) or 3 (low).");
            }
        }
    }

    static String ticketNumber(String raw) {
        if (raw == null || raw.isBlank()) {
            throw new IllegalArgumentException("A ticket number is required, for example INC0010023.");
        }
        String n = raw.trim().toUpperCase();
        if (!TICKET.matcher(n).matches()) {
            throw new IllegalArgumentException("'" + raw.trim() + "' is not a valid ticket number. Expected something like INC0010023.");
        }
        return n;
    }

    /** Reference/choice fields may come back as plain text or as {display_value, link}. */
    static String text(JsonNode n) {
        if (n == null || n.isMissingNode() || n.isNull()) return "";
        if (n.isObject()) {
            if (n.has("display_value")) return n.path("display_value").asText("");
            if (n.has("value")) return n.path("value").asText("");
            return "";
        }
        return n.asText("");
    }

    static void line(StringBuilder sb, String label, String value) {
        if (value != null && !value.isBlank()) sb.append(label).append(": ").append(value).append("\n");
    }
}
