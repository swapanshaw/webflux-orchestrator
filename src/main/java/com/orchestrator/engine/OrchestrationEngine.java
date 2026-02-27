package com.orchestrator.engine;

import com.orchestrator.model.*;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.http.HttpMethod;
import org.springframework.stereotype.Service;
import org.springframework.web.reactive.function.client.WebClient;
import org.springframework.web.reactive.function.client.WebClientResponseException;
import reactor.core.publisher.Flux;
import reactor.core.publisher.Mono;

import java.time.Duration;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;

/**
 * Core orchestration engine that executes flows by processing stages and steps
 * according to their configured execution mode (SEQUENTIAL or PARALLEL).
 */
@Service
public class OrchestrationEngine {

    private static final Logger log = LoggerFactory.getLogger(OrchestrationEngine.class);

    private final WebClient webClient;

    public OrchestrationEngine(WebClient webClient) {
        this.webClient = webClient;
    }

    /**
     * Execute an entire orchestration flow.
     * Stages are always executed sequentially; steps within a stage respect the stage's execution mode.
     */
    public Mono<FlowResult> executeFlow(FlowConfig flowConfig) {
        log.info("Starting flow: {}", flowConfig.getName());
        FlowResult flowResult = new FlowResult(flowConfig.getName());
        List<StageResult> stageResults = new ArrayList<>();

        // Execute stages sequentially using Flux.concat pattern
        return Flux.fromIterable(flowConfig.getStages())
                .concatMap(stage -> executeStage(stage)
                        .doOnNext(stageResult -> {
                            stageResults.add(stageResult);
                            log.info("Stage '{}' completed: success={}, durationMs={}",
                                    stageResult.getStageName(), stageResult.isSuccess(), stageResult.getDurationMs());
                        }))
                .then(Mono.fromCallable(() -> {
                    flowResult.setStageResults(stageResults);
                    flowResult.setSuccess(stageResults.stream().allMatch(StageResult::isSuccess));
                    flowResult.markCompleted();
                    log.info("Flow '{}' completed: success={}, totalDurationMs={}",
                            flowConfig.getName(), flowResult.isSuccess(), flowResult.getTotalDurationMs());
                    return flowResult;
                }))
                .onErrorResume(ex -> {
                    log.error("Flow '{}' failed with error: {}", flowConfig.getName(), ex.getMessage());
                    flowResult.setStageResults(stageResults);
                    flowResult.setSuccess(false);
                    flowResult.setError(ex.getMessage());
                    flowResult.markCompleted();
                    return Mono.just(flowResult);
                });
    }

    /**
     * Execute a single stage. Steps run in PARALLEL or SEQUENTIAL depending on the config.
     */
    private Mono<StageResult> executeStage(StageConfig stageConfig) {
        log.info("Executing stage '{}' in {} mode with {} steps",
                stageConfig.getName(), stageConfig.getExecutionMode(),
                stageConfig.getSteps() != null ? stageConfig.getSteps().size() : 0);

        long stageStart = System.currentTimeMillis();
        StageResult stageResult = new StageResult(stageConfig.getName());
        stageResult.setExecutionMode(stageConfig.getExecutionMode().name());

        Mono<List<StepResult>> stepResultsMono;

        if (stageConfig.getExecutionMode() == StageConfig.ExecutionMode.PARALLEL) {
            stepResultsMono = executeStepsInParallel(stageConfig.getSteps());
        } else {
            stepResultsMono = executeStepsSequentially(stageConfig.getSteps(), stageConfig.isStopOnError());
        }

        return stepResultsMono.map(stepResults -> {
            stageResult.setStepResults(stepResults);
            stageResult.setSuccess(stepResults.stream().allMatch(StepResult::isSuccess));
            stageResult.setDurationMs(System.currentTimeMillis() - stageStart);
            return stageResult;
        });
    }

    /**
     * Execute steps in parallel using Flux.merge.
     */
    private Mono<List<StepResult>> executeStepsInParallel(List<StepConfig> steps) {
        return Flux.fromIterable(steps)
                .flatMap(this::executeStep)
                .collectList();
    }

    /**
     * Execute steps sequentially using Flux.concatMap.
     */
    private Mono<List<StepResult>> executeStepsSequentially(List<StepConfig> steps, boolean stopOnError) {
        List<StepResult> results = new ArrayList<>();

        return Flux.fromIterable(steps)
                .concatMap(step -> executeStep(step)
                        .doOnNext(results::add)
                        .flatMap(result -> {
                            if (stopOnError && !result.isSuccess()) {
                                return Mono.error(new RuntimeException(
                                        "Step '" + step.getId() + "' failed: " + result.getError()));
                            }
                            return Mono.just(result);
                        }))
                .then(Mono.just(results))
                .onErrorResume(ex -> {
                    log.warn("Sequential execution stopped: {}", ex.getMessage());
                    return Mono.just(results);
                });
    }

    /**
     * Execute a single HTTP step using WebClient.
     */
    private Mono<StepResult> executeStep(StepConfig stepConfig) {
        log.info("Executing step: {} -> {} {}", stepConfig.getId(), stepConfig.getMethod(), stepConfig.getUrl());
        long startTime = System.currentTimeMillis();

        HttpMethod httpMethod = HttpMethod.valueOf(stepConfig.getMethod().toUpperCase());

        WebClient.RequestBodySpec requestSpec = webClient.method(httpMethod)
                .uri(stepConfig.getUrl());

        // Add custom headers
        if (stepConfig.getHeaders() != null) {
            for (Map.Entry<String, String> header : stepConfig.getHeaders().entrySet()) {
                requestSpec = (WebClient.RequestBodySpec) requestSpec.header(header.getKey(), header.getValue());
            }
        }

        // Add body for POST/PUT/PATCH
        WebClient.RequestHeadersSpec<?> finalSpec;
        if (stepConfig.getBody() != null && (httpMethod == HttpMethod.POST || httpMethod == HttpMethod.PUT || httpMethod == HttpMethod.PATCH)) {
            finalSpec = requestSpec.bodyValue(stepConfig.getBody());
        } else {
            finalSpec = requestSpec;
        }

        return finalSpec.retrieve()
                .bodyToMono(Object.class)
                .timeout(Duration.ofMillis(stepConfig.getTimeoutMs()))
                .map(body -> {
                    StepResult result = new StepResult(stepConfig.getId());
                    result.setStatusCode(200);
                    result.setResponseBody(body);
                    result.setSuccess(true);
                    result.setDurationMs(System.currentTimeMillis() - startTime);
                    return result;
                })
                .onErrorResume(WebClientResponseException.class, ex -> {
                    log.error("Step '{}' received error response: {}", stepConfig.getId(), ex.getStatusCode());
                    StepResult result = new StepResult(stepConfig.getId());
                    result.setStatusCode(ex.getStatusCode().value());
                    result.setResponseBody(ex.getResponseBodyAsString());
                    result.setSuccess(false);
                    result.setError(ex.getMessage());
                    result.setDurationMs(System.currentTimeMillis() - startTime);
                    return Mono.just(result);
                })
                .onErrorResume(ex -> {
                    log.error("Step '{}' failed: {}", stepConfig.getId(), ex.getMessage());
                    StepResult result = new StepResult(stepConfig.getId());
                    result.setStatusCode(0);
                    result.setSuccess(false);
                    result.setError(ex.getClass().getSimpleName() + ": " + ex.getMessage());
                    result.setDurationMs(System.currentTimeMillis() - startTime);
                    return Mono.just(result);
                });
    }
}
