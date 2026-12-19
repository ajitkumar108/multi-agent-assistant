package com.example.agents.servicenow;

/** Safe-to-show failure (never contains credentials). Tools turn it into an observation the agent can react to. */
public class ServiceNowException extends RuntimeException {
    public ServiceNowException(String message) {
        super(message);
    }
}
