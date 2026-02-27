package com.orchestrator.controller;

import com.orchestrator.config.OrchestrationProperties;
import com.orchestrator.engine.OrchestrationEngine;
import com.orchestrator.model.FlowConfig;
import com.orchestrator.model.FlowResult;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.server.ResponseStatusException;
import reactor.core.publisher.Mono;

import java.util.Map;
import java.util.Set;

/**
 * REST controller for executing orchestration flows.
 * 
 * Endpoints:
 * - GET  /api/orchestrate/{flowName}   -> Execute a pre-configured flow by name
 * - POST /api/orchestrate/adhoc        -> Execute an ad-hoc flow defined in the request body
 * - GET  /api/orchestrate/flows        -> List all configured flow names
 */
@RestController
@RequestMapping("/api/orchestrate")
public class OrchestrationController {

    private static final Logger log = LoggerFactory.getLogger(OrchestrationController.class);

    private final OrchestrationProperties orchestrationProperties;
    private final OrchestrationEngine orchestrationEngine;

    public OrchestrationController(OrchestrationProperties orchestrationProperties,
                                    OrchestrationEngine orchestrationEngine) {
        this.orchestrationProperties = orchestrationProperties;
        this.orchestrationEngine = orchestrationEngine;
    }

    /**
     * List all configured flow names.
     */
    @GetMapping("/flows")
    public Mono<Set<String>> listFlows() {
        return Mono.just(orchestrationProperties.getFlows().keySet());
    }

    /**
     * Get the configuration of a specific flow.
     */
    @GetMapping("/flows/{flowName}")
    public Mono<FlowConfig> getFlowConfig(@PathVariable String flowName) {
        FlowConfig flowConfig = orchestrationProperties.getFlows().get(flowName);
        if (flowConfig == null) {
            throw new ResponseStatusException(HttpStatus.NOT_FOUND,
                    "Flow not found: " + flowName + ". Available flows: " + orchestrationProperties.getFlows().keySet());
        }
        return Mono.just(flowConfig);
    }

    /**
     * Execute a pre-configured flow by name.
     */
    @GetMapping("/execute/{flowName}")
    public Mono<FlowResult> executeFlow(@PathVariable String flowName) {
        log.info("Received request to execute flow: {}", flowName);

        FlowConfig flowConfig = orchestrationProperties.getFlows().get(flowName);
        if (flowConfig == null) {
            throw new ResponseStatusException(HttpStatus.NOT_FOUND,
                    "Flow not found: " + flowName + ". Available flows: " + orchestrationProperties.getFlows().keySet());
        }

        return orchestrationEngine.executeFlow(flowConfig);
    }

    /**
     * Execute an ad-hoc flow defined in the request body.
     * This allows clients to define flows dynamically without pre-configuring them in YAML.
     */
    @PostMapping("/execute/adhoc")
    public Mono<FlowResult> executeAdhocFlow(@RequestBody FlowConfig flowConfig) {
        log.info("Received ad-hoc flow execution request: {}", flowConfig.getName());

        if (flowConfig.getName() == null || flowConfig.getName().isBlank()) {
            flowConfig.setName("adhoc-" + System.currentTimeMillis());
        }

        return orchestrationEngine.executeFlow(flowConfig);
    }
}
