package com.example.agents.servicenow;

import java.util.List;
import org.springframework.boot.context.properties.ConfigurationProperties;

/** Connection settings for ServiceNow. All values come from application.yml / environment variables. */
@ConfigurationProperties(prefix = "servicenow")
public record ServiceNowProperties(
        String baseUrl,          // e.g. https://dev12345.service-now.com
        String username,         // basic auth
        String password,         // basic auth
        String bearerToken,      // optional: OAuth access token. If set it is used instead of basic auth
        String table,            // table to work with, default "incident"
        long timeoutSeconds,
        List<String> blockedStates) {  // state values the assistant may NOT set (default 6 Resolved, 7 Closed)

    public ServiceNowProperties {
        baseUrl = baseUrl == null ? "" : baseUrl.trim().replaceAll("/+$", "");
        username = username == null ? "" : username;
        password = password == null ? "" : password;
        bearerToken = bearerToken == null ? "" : bearerToken;
        if (table == null || table.isBlank()) table = "incident";
        if (timeoutSeconds <= 0) timeoutSeconds = 15;
        if (blockedStates == null) blockedStates = List.of("6", "7");
    }

    public boolean isConfigured() {
        return !baseUrl.isBlank() && (!bearerToken.isBlank() || !username.isBlank());
    }
}
