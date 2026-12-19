package com.example.agents.servicenow;

import com.fasterxml.jackson.databind.JsonNode;
import java.net.http.HttpClient;
import java.nio.charset.StandardCharsets;
import java.time.Duration;
import java.util.Base64;
import java.util.Map;
import java.util.function.Supplier;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.http.client.JdkClientHttpRequestFactory;
import org.springframework.stereotype.Component;
import org.springframework.web.client.ResourceAccessException;
import org.springframework.web.client.RestClient;
import org.springframework.web.client.RestClientResponseException;

/**
 * ServiceNow Table API client (https://docs.servicenow.com, "Table API").
 *   POST  /api/now/table/{table}            create
 *   GET   /api/now/table/{table}?sysparm_query=number=INC...   read
 *   PATCH /api/now/table/{table}/{sys_id}   update
 * Uses the JDK HttpClient request factory because the default one does not support PATCH.
 */
@Component
public class ServiceNowClient implements ServiceNowApi {

    private static final Logger log = LoggerFactory.getLogger(ServiceNowClient.class);
    private static final String READ_FIELDS =
            "number,sys_id,short_description,description,state,priority,urgency,impact,"
                    + "assigned_to,assignment_group,opened_at,sys_updated_on";
    private static final String WRITE_FIELDS = "number,sys_id,state,priority,short_description";

    private final ServiceNowProperties props;
    private final RestClient http;

    public ServiceNowClient(ServiceNowProperties props) {
        this.props = props;
        if (!props.isConfigured()) {
            log.warn("ServiceNow is not configured (set servicenow.base-url and credentials). The agent will report this.");
            this.http = null;
            return;
        }
        Duration timeout = Duration.ofSeconds(props.timeoutSeconds());
        var factory = new JdkClientHttpRequestFactory(HttpClient.newBuilder().connectTimeout(timeout).build());
        factory.setReadTimeout(timeout);

        String auth = !props.bearerToken().isBlank()
                ? "Bearer " + props.bearerToken()
                : "Basic " + Base64.getEncoder()
                        .encodeToString((props.username() + ":" + props.password()).getBytes(StandardCharsets.UTF_8));

        this.http = RestClient.builder()
                .baseUrl(props.baseUrl())
                .requestFactory(factory)
                .defaultHeader(HttpHeaders.AUTHORIZATION, auth)
                .defaultHeader(HttpHeaders.ACCEPT, MediaType.APPLICATION_JSON_VALUE)
                .build();
    }

    @Override
    public boolean isConfigured() {
        return http != null;
    }

    @Override
    public JsonNode createRecord(Map<String, String> fields) {
        return call("create", () -> http.post()
                .uri(u -> u.path("/api/now/table/{table}")
                        .queryParam("sysparm_display_value", "true")
                        .queryParam("sysparm_fields", WRITE_FIELDS)
                        .build(props.table()))
                .contentType(MediaType.APPLICATION_JSON)
                .body(fields)
                .retrieve()
                .body(JsonNode.class)
                .path("result"));
    }

    @Override
    public JsonNode findByNumber(String number) {
        return call("read", () -> {
            JsonNode result = http.get()
                    .uri(u -> u.path("/api/now/table/{table}")
                            .queryParam("sysparm_query", "number={number}")
                            .queryParam("sysparm_limit", "1")
                            .queryParam("sysparm_display_value", "true")
                            .queryParam("sysparm_fields", READ_FIELDS)
                            .build(props.table(), number))
                    .retrieve()
                    .body(JsonNode.class)
                    .path("result");
            return result.isArray() && !result.isEmpty() ? result.get(0) : null;
        });
    }

    @Override
    public JsonNode updateRecord(String sysId, Map<String, String> fields) {
        return call("update", () -> http.patch()
                .uri(u -> u.path("/api/now/table/{table}/{sysId}")
                        .queryParam("sysparm_display_value", "true")
                        .queryParam("sysparm_fields", WRITE_FIELDS)
                        .build(props.table(), sysId))
                .contentType(MediaType.APPLICATION_JSON)
                .body(fields)
                .retrieve()
                .body(JsonNode.class)
                .path("result"));
    }

    @Override
    public String recordUrl(String sysId) {
        return props.baseUrl() + "/nav_to.do?uri=" + props.table() + ".do?sys_id=" + sysId;
    }

    /** Turns HTTP/network failures into ServiceNowException with a short, credential-free message. */
    private <T> T call(String operation, Supplier<T> action) {
        try {
            return action.get();
        } catch (RestClientResponseException e) {
            String body = e.getResponseBodyAsString();
            if (body.length() > 300) body = body.substring(0, 300) + "...";
            log.warn("ServiceNow {} failed: HTTP {}", operation, e.getStatusCode().value());
            throw new ServiceNowException("ServiceNow returned HTTP " + e.getStatusCode().value() + ": " + body);
        } catch (ResourceAccessException e) {
            log.warn("ServiceNow {} unreachable: {}", operation, e.getMessage());
            throw new ServiceNowException("Could not reach ServiceNow (network error or timeout).");
        }
    }
}
