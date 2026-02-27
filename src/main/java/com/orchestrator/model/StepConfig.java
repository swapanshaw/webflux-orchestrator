package com.orchestrator.model;

import java.util.Map;

/**
 * Represents a single API call step in an orchestration flow.
 */
public class StepConfig {

    private String id;
    private String url;
    private String method;
    private Map<String, String> headers;
    private Object body;
    private long timeoutMs;

    public StepConfig() {
        this.method = "GET";
        this.timeoutMs = 5000;
    }

    public String getId() {
        return id;
    }

    public void setId(String id) {
        this.id = id;
    }

    public String getUrl() {
        return url;
    }

    public void setUrl(String url) {
        this.url = url;
    }

    public String getMethod() {
        return method;
    }

    public void setMethod(String method) {
        this.method = method;
    }

    public Map<String, String> getHeaders() {
        return headers;
    }

    public void setHeaders(Map<String, String> headers) {
        this.headers = headers;
    }

    public Object getBody() {
        return body;
    }

    public void setBody(Object body) {
        this.body = body;
    }

    public long getTimeoutMs() {
        return timeoutMs;
    }

    public void setTimeoutMs(long timeoutMs) {
        this.timeoutMs = timeoutMs;
    }

    @Override
    public String toString() {
        return "StepConfig{id='" + id + "', url='" + url + "', method='" + method + "', timeoutMs=" + timeoutMs + "}";
    }
}
