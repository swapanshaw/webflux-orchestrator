package com.orchestrator.model;

import java.time.Instant;
import java.util.List;

/**
 * Holds the result of executing an entire orchestration flow.
 */
public class FlowResult {

    private String flowName;
    private Instant startedAt;
    private Instant completedAt;
    private long totalDurationMs;
    private List<StageResult> stageResults;
    private boolean success;
    private String error;

    public FlowResult() {
    }

    public FlowResult(String flowName) {
        this.flowName = flowName;
        this.startedAt = Instant.now();
    }

    public void markCompleted() {
        this.completedAt = Instant.now();
        this.totalDurationMs = completedAt.toEpochMilli() - startedAt.toEpochMilli();
    }

    public String getFlowName() {
        return flowName;
    }

    public void setFlowName(String flowName) {
        this.flowName = flowName;
    }

    public Instant getStartedAt() {
        return startedAt;
    }

    public void setStartedAt(Instant startedAt) {
        this.startedAt = startedAt;
    }

    public Instant getCompletedAt() {
        return completedAt;
    }

    public void setCompletedAt(Instant completedAt) {
        this.completedAt = completedAt;
    }

    public long getTotalDurationMs() {
        return totalDurationMs;
    }

    public void setTotalDurationMs(long totalDurationMs) {
        this.totalDurationMs = totalDurationMs;
    }

    public List<StageResult> getStageResults() {
        return stageResults;
    }

    public void setStageResults(List<StageResult> stageResults) {
        this.stageResults = stageResults;
    }

    public boolean isSuccess() {
        return success;
    }

    public void setSuccess(boolean success) {
        this.success = success;
    }

    public String getError() {
        return error;
    }

    public void setError(String error) {
        this.error = error;
    }
}
