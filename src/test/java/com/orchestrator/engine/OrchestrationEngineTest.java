package com.orchestrator.engine;

import com.orchestrator.model.*;
import okhttp3.mockwebserver.MockResponse;
import okhttp3.mockwebserver.MockWebServer;
import org.junit.jupiter.api.*;
import org.springframework.web.reactive.function.client.WebClient;
import reactor.test.StepVerifier;

import java.io.IOException;
import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;

class OrchestrationEngineTest {

    private MockWebServer mockWebServer;
    private OrchestrationEngine engine;

    @BeforeEach
    void setUp() throws IOException {
        mockWebServer = new MockWebServer();
        mockWebServer.start();
        WebClient webClient = WebClient.builder()
                .baseUrl(mockWebServer.url("/").toString())
                .build();
        engine = new OrchestrationEngine(webClient);
    }

    @AfterEach
    void tearDown() throws IOException {
        mockWebServer.shutdown();
    }

    @Test
    void shouldExecuteParallelStepsSuccessfully() {
        // Enqueue responses for 3 parallel calls
        mockWebServer.enqueue(new MockResponse()
                .setBody("{\"name\": \"user\"}")
                .addHeader("Content-Type", "application/json"));
        mockWebServer.enqueue(new MockResponse()
                .setBody("{\"orders\": []}")
                .addHeader("Content-Type", "application/json"));
        mockWebServer.enqueue(new MockResponse()
                .setBody("{\"notifications\": []}")
                .addHeader("Content-Type", "application/json"));

        String baseUrl = mockWebServer.url("/").toString();

        StepConfig step1 = new StepConfig();
        step1.setId("user");
        step1.setUrl(baseUrl + "user");
        step1.setMethod("GET");
        step1.setTimeoutMs(5000);

        StepConfig step2 = new StepConfig();
        step2.setId("orders");
        step2.setUrl(baseUrl + "orders");
        step2.setMethod("GET");
        step2.setTimeoutMs(5000);

        StepConfig step3 = new StepConfig();
        step3.setId("notifications");
        step3.setUrl(baseUrl + "notifications");
        step3.setMethod("GET");
        step3.setTimeoutMs(5000);

        StageConfig stage = new StageConfig();
        stage.setName("parallel-stage");
        stage.setExecutionMode(StageConfig.ExecutionMode.PARALLEL);
        stage.setSteps(List.of(step1, step2, step3));

        FlowConfig flow = new FlowConfig();
        flow.setName("test-parallel-flow");
        flow.setStages(List.of(stage));

        StepVerifier.create(engine.executeFlow(flow))
                .assertNext(result -> {
                    assertThat(result.isSuccess()).isTrue();
                    assertThat(result.getFlowName()).isEqualTo("test-parallel-flow");
                    assertThat(result.getStageResults()).hasSize(1);

                    StageResult stageResult = result.getStageResults().get(0);
                    assertThat(stageResult.getExecutionMode()).isEqualTo("PARALLEL");
                    assertThat(stageResult.getStepResults()).hasSize(3);
                    assertThat(stageResult.isSuccess()).isTrue();
                })
                .verifyComplete();
    }

    @Test
    void shouldExecuteSequentialStepsSuccessfully() {
        mockWebServer.enqueue(new MockResponse()
                .setBody("{\"step\": 1}")
                .addHeader("Content-Type", "application/json"));
        mockWebServer.enqueue(new MockResponse()
                .setBody("{\"step\": 2}")
                .addHeader("Content-Type", "application/json"));

        String baseUrl = mockWebServer.url("/").toString();

        StepConfig step1 = new StepConfig();
        step1.setId("seq-step-1");
        step1.setUrl(baseUrl + "step1");
        step1.setMethod("GET");
        step1.setTimeoutMs(5000);

        StepConfig step2 = new StepConfig();
        step2.setId("seq-step-2");
        step2.setUrl(baseUrl + "step2");
        step2.setMethod("GET");
        step2.setTimeoutMs(5000);

        StageConfig stage = new StageConfig();
        stage.setName("sequential-stage");
        stage.setExecutionMode(StageConfig.ExecutionMode.SEQUENTIAL);
        stage.setSteps(List.of(step1, step2));

        FlowConfig flow = new FlowConfig();
        flow.setName("test-sequential-flow");
        flow.setStages(List.of(stage));

        StepVerifier.create(engine.executeFlow(flow))
                .assertNext(result -> {
                    assertThat(result.isSuccess()).isTrue();
                    assertThat(result.getStageResults()).hasSize(1);

                    StageResult stageResult = result.getStageResults().get(0);
                    assertThat(stageResult.getExecutionMode()).isEqualTo("SEQUENTIAL");
                    assertThat(stageResult.getStepResults()).hasSize(2);
                })
                .verifyComplete();
    }

    @Test
    void shouldHandleStepFailureGracefully() {
        mockWebServer.enqueue(new MockResponse().setResponseCode(500).setBody("Server Error"));

        String baseUrl = mockWebServer.url("/").toString();

        StepConfig step1 = new StepConfig();
        step1.setId("failing-step");
        step1.setUrl(baseUrl + "fail");
        step1.setMethod("GET");
        step1.setTimeoutMs(5000);

        StageConfig stage = new StageConfig();
        stage.setName("error-stage");
        stage.setExecutionMode(StageConfig.ExecutionMode.SEQUENTIAL);
        stage.setStopOnError(false);
        stage.setSteps(List.of(step1));

        FlowConfig flow = new FlowConfig();
        flow.setName("test-error-flow");
        flow.setStages(List.of(stage));

        StepVerifier.create(engine.executeFlow(flow))
                .assertNext(result -> {
                    assertThat(result.getFlowName()).isEqualTo("test-error-flow");
                    assertThat(result.getStageResults()).hasSize(1);

                    StageResult stageResult = result.getStageResults().get(0);
                    assertThat(stageResult.getStepResults()).hasSize(1);

                    StepResult stepResult = stageResult.getStepResults().get(0);
                    assertThat(stepResult.isSuccess()).isFalse();
                    assertThat(stepResult.getStatusCode()).isEqualTo(500);
                })
                .verifyComplete();
    }

    @Test
    void shouldExecuteMultipleStagesSequentially() {
        // Stage 1 responses (2 parallel steps)
        mockWebServer.enqueue(new MockResponse()
                .setBody("{\"data\": \"a\"}")
                .addHeader("Content-Type", "application/json"));
        mockWebServer.enqueue(new MockResponse()
                .setBody("{\"data\": \"b\"}")
                .addHeader("Content-Type", "application/json"));
        // Stage 2 response (1 sequential step)
        mockWebServer.enqueue(new MockResponse()
                .setBody("{\"data\": \"c\"}")
                .addHeader("Content-Type", "application/json"));

        String baseUrl = mockWebServer.url("/").toString();

        StepConfig s1step1 = new StepConfig();
        s1step1.setId("s1-step1");
        s1step1.setUrl(baseUrl + "a");
        s1step1.setMethod("GET");
        s1step1.setTimeoutMs(5000);

        StepConfig s1step2 = new StepConfig();
        s1step2.setId("s1-step2");
        s1step2.setUrl(baseUrl + "b");
        s1step2.setMethod("GET");
        s1step2.setTimeoutMs(5000);

        StageConfig stage1 = new StageConfig();
        stage1.setName("stage-1-parallel");
        stage1.setExecutionMode(StageConfig.ExecutionMode.PARALLEL);
        stage1.setSteps(List.of(s1step1, s1step2));

        StepConfig s2step1 = new StepConfig();
        s2step1.setId("s2-step1");
        s2step1.setUrl(baseUrl + "c");
        s2step1.setMethod("GET");
        s2step1.setTimeoutMs(5000);

        StageConfig stage2 = new StageConfig();
        stage2.setName("stage-2-sequential");
        stage2.setExecutionMode(StageConfig.ExecutionMode.SEQUENTIAL);
        stage2.setSteps(List.of(s2step1));

        FlowConfig flow = new FlowConfig();
        flow.setName("test-multi-stage-flow");
        flow.setStages(List.of(stage1, stage2));

        StepVerifier.create(engine.executeFlow(flow))
                .assertNext(result -> {
                    assertThat(result.isSuccess()).isTrue();
                    assertThat(result.getStageResults()).hasSize(2);
                    assertThat(result.getStageResults().get(0).getStageName()).isEqualTo("stage-1-parallel");
                    assertThat(result.getStageResults().get(0).getStepResults()).hasSize(2);
                    assertThat(result.getStageResults().get(1).getStageName()).isEqualTo("stage-2-sequential");
                    assertThat(result.getStageResults().get(1).getStepResults()).hasSize(1);
                })
                .verifyComplete();
    }
}
