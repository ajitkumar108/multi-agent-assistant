package com.example.agents.servicenow;

import static com.example.agents.servicenow.ServiceNowSupport.*;

import com.example.agents.tool.AgentTool;
import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import java.util.Map;
import java.util.Set;
import org.springframework.stereotype.Component;

/**
 * Updates an existing ticket. Guardrails: only whitelisted fields can be written, and the states listed in
 * servicenow.blocked-states (default Resolved and Closed) cannot be set, so a human must close tickets.
 */
@Component
public class SnowUpdateTicketTool implements AgentTool {

    private static final Set<String> ALLOWED = Set.of(
            "number", "short_description", "description", "urgency", "impact", "state", "work_notes", "comments");

    private final ServiceNowApi api;
    private final ObjectMapper mapper;
    private final ServiceNowProperties props;

    public SnowUpdateTicketTool(ServiceNowApi api, ObjectMapper mapper, ServiceNowProperties props) {
        this.api = api;
        this.mapper = mapper;
        this.props = props;
    }

    @Override
    public String name() {
        return "snow_update_ticket";
    }

    @Override
    public String description() {
        return "Update an existing ServiceNow ticket. Input: a JSON object with the ticket \"number\" and the fields to change, "
                + "for example {\"number\":\"INC0010023\",\"comments\":\"Still blocked, please prioritise\",\"urgency\":\"1\"}. "
                + "Allowed fields: short_description, description, urgency, impact (1 high, 2 medium, 3 low), "
                + "state (numeric, e.g. 2 = In Progress), comments (visible to the customer), work_notes (internal). "
                + "Resolving or closing a ticket is not allowed.";
    }

    @Override
    public String execute(String input) {
        if (!api.isConfigured()) return NOT_CONFIGURED;
        try {
            Map<String, String> fields = parseFields(mapper, input, ALLOWED);
            String number = ticketNumber(fields.remove("number"));
            if (fields.isEmpty()) {
                throw new IllegalArgumentException("Nothing to update. Provide at least one field to change.");
            }
            validateScale(fields);
            checkState(fields.get("state"));

            JsonNode existing = api.findByNumber(number);
            if (existing == null) return "No ticket found with number " + number + ". Nothing was updated.";
            String sysId = text(existing.path("sys_id"));
            if (sysId.isBlank()) return "ERROR: could not resolve the ticket record. Nothing was updated.";

            JsonNode updated = api.updateRecord(sysId, fields);
            return "Updated " + number + ". Changed: " + String.join(", ", fields.keySet())
                    + ". Current state: " + text(updated.path("state")) + ".";
        } catch (IllegalArgumentException | ServiceNowException e) {
            return "ERROR: " + e.getMessage();
        }
    }

    private void checkState(String state) {
        if (state == null) return;
        if (!state.matches("\\d+")) {
            throw new IllegalArgumentException("state must be a number, for example 2 for In Progress.");
        }
        if (props.blockedStates().contains(state)) {
            throw new IllegalArgumentException("Setting state " + state
                    + " (resolve/close) is not allowed for the assistant. Tell the user a person must do this in ServiceNow.");
        }
    }
}
