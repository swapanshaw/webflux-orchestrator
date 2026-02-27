package com.orchestrator.model;

import java.util.List;

/**
 * Represents a stage in the orchestration flow.
 * A stage contains one or more steps that execute according to the stage's execution mode.
 * 
 * - PARALLEL: All steps in this stage execute concurrently.
 * - SEQUENTIAL: Steps execute one after another in order.
 * 
 * Stages themselves always execute sequentially (stage 1 completes before stage 2 starts),
 * but steps within a stage can run in parallel.
 */
public class StageConfig {

    public enum ExecutionMode {
        SEQUENTIAL, PARALLEL
    }

    private String name;
    private ExecutionMode executionMode;
    private List<StepConfig> steps;
    private boolean stopOnError;

    public StageConfig() {
        this.executionMode = ExecutionMode.SEQUENTIAL;
        this.stopOnError = true;
    }

    public String getName() {
        return name;
    }

    public void setName(String name) {
        this.name = name;
    }

    public ExecutionMode getExecutionMode() {
        return executionMode;
    }

    public void setExecutionMode(ExecutionMode executionMode) {
        this.executionMode = executionMode;
    }

    public List<StepConfig> getSteps() {
        return steps;
    }

    public void setSteps(List<StepConfig> steps) {
        this.steps = steps;
    }

    public boolean isStopOnError() {
        return stopOnError;
    }

    public void setStopOnError(boolean stopOnError) {
        this.stopOnError = stopOnError;
    }

    @Override
    public String toString() {
        return "StageConfig{name='" + name + "', executionMode=" + executionMode +
                ", steps=" + (steps != null ? steps.size() : 0) + ", stopOnError=" + stopOnError + "}";
    }
}
