package com.orchestrator.model;

import java.util.List;

/**
 * Represents a complete orchestration flow containing multiple stages.
 * Each flow has a unique name and is composed of stages that execute sequentially.
 */
public class FlowConfig {

    private String name;
    private String description;
    private List<StageConfig> stages;

    public FlowConfig() {
    }

    public String getName() {
        return name;
    }

    public void setName(String name) {
        this.name = name;
    }

    public String getDescription() {
        return description;
    }

    public void setDescription(String description) {
        this.description = description;
    }

    public List<StageConfig> getStages() {
        return stages;
    }

    public void setStages(List<StageConfig> stages) {
        this.stages = stages;
    }

    @Override
    public String toString() {
        return "FlowConfig{name='" + name + "', stages=" + (stages != null ? stages.size() : 0) + "}";
    }
}
