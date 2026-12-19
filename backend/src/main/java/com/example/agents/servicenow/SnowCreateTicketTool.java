package com.example.agents.servicenow;

import static com.example.agents.servicenow.ServiceNowSupport.*;

import com.example.agents.tool.AgentTool;
import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import java.util.Map;
import java.util.Set;
import org.springframework.stereotype.Component;

@Component
public class SnowCreateTicketTool implements AgentTool {

    private static final Set<String> ALLOWED =
            Set.of("short_description", "description", "urgency", "impact", "category", "subcategory");

    private final ServiceNowApi api;
    private final ObjectMapper mapper;

    public SnowCreateTicketTool(ServiceNowApi api, ObjectMapper mapper) {
        this.api = api;
        this.mapper = mapper;
    }

    @Override
    public String name() {
        return "snow_create_ticket";
    }

    @Override
    public String description() {
        return "Create a new ServiceNow ticket (incident). Input: a JSON object, for example "
                + "{\"short_description\":\"VPN not connecting\",\"description\":\"details here\",\"urgency\":\"2\",\"impact\":\"2\"}. "
                + "short_description is required (max 160 chars). Optional: description, urgency and impact "
                + "(1 = high, 2 = medium, 3 = low), category, subcategory. Returns the new ticket number.";
    }

    @Override
    public String execute(String input) {
        if (!api.isConfigured()) return NOT_CONFIGURED;
        try {
            Map<String, String> fields = parseFields(mapper, input, ALLOWED);
            String summary = fields.get("short_description");
            if (summary == null) throw new IllegalArgumentException("short_description is required.");
            if (summary.length() > 160) throw new IllegalArgumentException("short_description is too long (max 160 chars). Shorten it.");
            validateScale(fields);

            JsonNode created = api.createRecord(fields);
            String number = text(created.path("number"));
            if (number.isBlank()) return "ERROR: ServiceNow did not return a ticket number. Do not tell the user the ticket was created.";

            StringBuilder sb = new StringBuilder("Created ticket ").append(number);
            sb.append(" (state: ").append(text(created.path("state")))
              .append(", priority: ").append(text(created.path("priority"))).append(").");
            String sysId = text(created.path("sys_id"));
            if (!sysId.isBlank()) sb.append(" Link: ").append(api.recordUrl(sysId));
            return sb.toString();
        } catch (IllegalArgumentException | ServiceNowException e) {
            return "ERROR: " + e.getMessage();
        }
    }
}
