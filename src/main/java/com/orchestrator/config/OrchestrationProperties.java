package com.orchestrator.config;

import com.orchestrator.model.FlowConfig;
import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.stereotype.Component;

import java.util.LinkedHashMap;
import java.util.Map;

/**
 * Binds the orchestration configuration from application.yml.
 * 
 * Example YAML:
 * orchestration:
 *   flows:
 *     user-enrichment:
 *       name: user-enrichment
 *       description: "Fetch user data from multiple sources"
 *       stages:
 *         - name: "fetch-basics"
 *           executionMode: PARALLEL
 *           steps:
 *             - id: user-profile
 *               url: http://localhost:8080/api/dummy/user
 *               method: GET
 *               timeoutMs: 3000
 */
@Component
@ConfigurationProperties(prefix = "orchestration")
public class OrchestrationProperties {

    private Map<String, FlowConfig> flows = new LinkedHashMap<>();

    public Map<String, FlowConfig> getFlows() {
        return flows;
    }

    public void setFlows(Map<String, FlowConfig> flows) {
        this.flows = flows;
    }
}
