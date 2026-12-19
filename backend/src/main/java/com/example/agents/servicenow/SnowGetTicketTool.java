package com.example.agents.servicenow;

import static com.example.agents.servicenow.ServiceNowSupport.*;

import com.example.agents.tool.AgentTool;
import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.springframework.stereotype.Component;

@Component
public class SnowGetTicketTool implements AgentTool {

    private final ServiceNowApi api;
    private final ObjectMapper mapper;

    public SnowGetTicketTool(ServiceNowApi api, ObjectMapper mapper) {
        this.api = api;
        this.mapper = mapper;
    }

    @Override
    public String name() {
        return "snow_get_ticket";
    }

    @Override
    public String description() {
        return "Get the details of a ServiceNow ticket. Input: the ticket number only, for example INC0010023. "
                + "Returns summary, state, priority, assignee, dates and description.";
    }

    @Override
    public String execute(String input) {
        if (!api.isConfigured()) return NOT_CONFIGURED;
        try {
            String number = ticketNumber(extractNumber(input));
            JsonNode t = api.findByNumber(number);
            if (t == null) return "No ticket found with number " + number + ".";

            StringBuilder sb = new StringBuilder();
            line(sb, "Number", text(t.path("number")));
            line(sb, "Summary", text(t.path("short_description")));
            line(sb, "State", text(t.path("state")));
            line(sb, "Priority", text(t.path("priority")));
            line(sb, "Urgency", text(t.path("urgency")));
            line(sb, "Impact", text(t.path("impact")));
            line(sb, "Assigned to", text(t.path("assigned_to")));
            line(sb, "Assignment group", text(t.path("assignment_group")));
            line(sb, "Opened", text(t.path("opened_at")));
            line(sb, "Last updated", text(t.path("sys_updated_on")));
            String desc = text(t.path("description"));
            if (desc.length() > 500) desc = desc.substring(0, 500) + "...";
            line(sb, "Description", desc);
            return sb.toString().trim();
        } catch (IllegalArgumentException | ServiceNowException e) {
            return "ERROR: " + e.getMessage();
        }
    }

    /** Tolerates the model sending {"number":"INC..."} instead of a bare number. */
    private String extractNumber(String input) {
        String s = input == null ? "" : input.trim();
        if (s.startsWith("{")) {
            try {
                return mapper.readTree(s).path("number").asText("");
            } catch (Exception ignored) {
                return s;
            }
        }
        return s.replaceAll("^[\"']|[\"']$", "");
    }
}
