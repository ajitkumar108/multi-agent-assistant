package com.example.agents.servicenow;

import com.fasterxml.jackson.databind.JsonNode;
import java.util.Map;

/** What the tools need from ServiceNow. Implemented by ServiceNowClient; faked in tests. */
public interface ServiceNowApi {

    boolean isConfigured();

    /** Creates a record and returns the created record (number, sys_id, state, priority...). */
    JsonNode createRecord(Map<String, String> fields);

    /** Returns the record with this ticket number, or null if none exists. */
    JsonNode findByNumber(String number);

    /** Updates the record with this sys_id and returns the updated record. */
    JsonNode updateRecord(String sysId, Map<String, String> fields);

    /** Browser link to a record. */
    String recordUrl(String sysId);
}
