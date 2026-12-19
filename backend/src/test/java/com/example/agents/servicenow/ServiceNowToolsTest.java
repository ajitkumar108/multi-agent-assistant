package com.example.agents.servicenow;

import static org.junit.jupiter.api.Assertions.*;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

class ServiceNowToolsTest {

    private static final ObjectMapper M = new ObjectMapper();

    /** In-memory fake of ServiceNow. */
    static class FakeApi implements ServiceNowApi {
        boolean configured = true;
        final List<String> calls = new ArrayList<>();
        Map<String, String> lastFields;

        public boolean isConfigured() { return configured; }

        public JsonNode createRecord(Map<String, String> fields) {
            calls.add("create");
            lastFields = fields;
            return json("{\"number\":\"INC0010045\",\"sys_id\":\"abc123\",\"state\":\"New\",\"priority\":\"4 - Low\"}");
        }

        public JsonNode findByNumber(String number) {
            calls.add("find:" + number);
            return number.equals("INC0010023")
                    ? json("{\"number\":\"INC0010023\",\"sys_id\":\"sys23\",\"short_description\":\"VPN down\","
                         + "\"state\":\"In Progress\",\"priority\":\"2 - High\","
                         + "\"assigned_to\":{\"display_value\":\"Fred Luddy\",\"link\":\"x\"}}")
                    : null;
        }

        public JsonNode updateRecord(String sysId, Map<String, String> fields) {
            calls.add("update:" + sysId);
            lastFields = fields;
            return json("{\"number\":\"INC0010023\",\"state\":\"In Progress\"}");
        }

        public String recordUrl(String sysId) { return "https://x.service-now.com/nav_to.do?uri=incident.do?sys_id=" + sysId; }

        static JsonNode json(String s) {
            try { return M.readTree(s); } catch (Exception e) { throw new RuntimeException(e); }
        }
    }

    private FakeApi api;
    private SnowCreateTicketTool create;
    private SnowGetTicketTool get;
    private SnowUpdateTicketTool update;

    @BeforeEach
    void setUp() {
        api = new FakeApi();
        var props = new ServiceNowProperties("https://x.service-now.com", "u", "p", "", "incident", 15, null);
        create = new SnowCreateTicketTool(api, M);
        get = new SnowGetTicketTool(api, M);
        update = new SnowUpdateTicketTool(api, M, props);
    }

    @Test void createsTicket() {
        String r = create.execute("{\"short_description\":\"Laptop cannot reach VPN\",\"urgency\":2}");
        assertTrue(r.startsWith("Created ticket INC0010045"), r);
        assertEquals("2", api.lastFields.get("urgency"));
        assertTrue(r.contains("sys_id=abc123"));
    }

    @Test void createRequiresSummary() {
        assertTrue(create.execute("{\"description\":\"only details\"}").contains("short_description is required"));
        assertFalse(api.calls.contains("create"));
    }

    @Test void createRejectsFieldsOutsideWhitelist() {
        String r = create.execute("{\"short_description\":\"x\",\"state\":\"7\"}");
        assertTrue(r.startsWith("ERROR") && r.contains("Unsupported"), r);
        assertTrue(api.calls.isEmpty());
    }

    @Test void createRejectsBadUrgencyAndBadJson() {
        assertTrue(create.execute("{\"short_description\":\"x\",\"urgency\":\"9\"}").contains("urgency must be"));
        assertTrue(create.execute("not json").contains("valid JSON object"));
    }

    @Test void getsTicketAndHandlesReferenceFields() {
        String r = get.execute("inc0010023");
        assertTrue(r.contains("Number: INC0010023") && r.contains("State: In Progress") && r.contains("Assigned to: Fred Luddy"), r);
    }

    @Test void getAcceptsJsonWrapperAndReportsMissing() {
        assertTrue(get.execute("{\"number\":\"INC0010023\"}").contains("VPN down"));
        assertEquals("No ticket found with number INC0099999.", get.execute("INC0099999"));
        assertTrue(get.execute("hello").startsWith("ERROR"));
    }

    @Test void updatesTicketUsingSysId() {
        String r = update.execute("{\"number\":\"INC0010023\",\"comments\":\"Still blocked\"}");
        assertTrue(r.startsWith("Updated INC0010023"), r);
        assertTrue(api.calls.contains("update:sys23"));
        assertEquals(Map.of("comments", "Still blocked"), api.lastFields);
    }

    @Test void updateBlocksResolveAndClose() {
        for (String state : List.of("6", "7")) {
            String r = update.execute("{\"number\":\"INC0010023\",\"state\":\"" + state + "\"}");
            assertTrue(r.startsWith("ERROR") && r.contains("not allowed"), r);
        }
        assertTrue(api.calls.isEmpty());
    }

    @Test void updateNeedsNumberAndAtLeastOneField() {
        assertTrue(update.execute("{\"comments\":\"x\"}").contains("ticket number is required"));
        assertTrue(update.execute("{\"number\":\"INC0010023\"}").contains("Nothing to update"));
    }

    @Test void updateOfUnknownTicketChangesNothing() {
        assertTrue(update.execute("{\"number\":\"INC0099999\",\"comments\":\"x\"}").contains("Nothing was updated"));
        assertFalse(api.calls.stream().anyMatch(c -> c.startsWith("update")));
    }

    @Test void allToolsReportWhenNotConfigured() {
        api.configured = false;
        assertTrue(create.execute("{}").contains("not configured"));
        assertTrue(get.execute("INC0010023").contains("not configured"));
        assertTrue(update.execute("{}").contains("not configured"));
    }
}
