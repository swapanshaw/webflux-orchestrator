# WebFlux Orchestrator

A **configuration-driven** request orchestration service built with **Spring Boot WebFlux**. It allows you to define orchestration flows in YAML that specify which HTTP calls should execute **sequentially** vs **in parallel**.

## Architecture

```
Flow
 └── Stage 1 (stages always execute sequentially)
 │    ├── Step A ─┐
 │    ├── Step B ─┤  (PARALLEL mode: all steps run concurrently)
 │    └── Step C ─┘
 └── Stage 2
      ├── Step D → Step E → Step F  (SEQUENTIAL mode: steps run one after another)
```

- **Flow**: A named orchestration pipeline composed of stages.
- **Stage**: A group of steps with an execution mode (`PARALLEL` or `SEQUENTIAL`). Stages always execute in order.
- **Step**: A single HTTP call with configurable URL, method, headers, body, and timeout.

## Configuration

Define flows in `application.yml`:

```yaml
orchestration:
  flows:
    my-flow:
      name: my-flow
      description: "Example orchestration flow"
      stages:
        - name: "fetch-data"
          executionMode: PARALLEL       # PARALLEL or SEQUENTIAL
          stopOnError: false            # If true, stops on first error (sequential only)
          steps:
            - id: user-service
              url: http://user-service/api/users/1
              method: GET
              timeoutMs: 5000
            - id: order-service
              url: http://order-service/api/orders?userId=1
              method: GET
              timeoutMs: 5000

        - name: "post-process"
          executionMode: SEQUENTIAL
          stopOnError: true
          steps:
            - id: analytics
              url: http://analytics-service/api/events
              method: POST
              timeoutMs: 3000
              body:
                event: "data_fetched"
```

### Step Configuration Options

| Property    | Type              | Default | Description                          |
|-------------|-------------------|---------|--------------------------------------|
| `id`        | String            | -       | Unique identifier for the step       |
| `url`       | String            | -       | Target URL                           |
| `method`    | String            | `GET`   | HTTP method (GET, POST, PUT, etc.)   |
| `headers`   | Map<String,String> | -      | Custom HTTP headers                  |
| `body`      | Object            | -       | Request body (for POST/PUT/PATCH)    |
| `timeoutMs` | long              | `5000`  | Timeout in milliseconds              |

## API Endpoints

### Orchestration

| Method | Endpoint                          | Description                              |
|--------|-----------------------------------|------------------------------------------|
| GET    | `/api/orchestrate/flows`          | List all configured flow names           |
| GET    | `/api/orchestrate/flows/{name}`   | Get flow configuration                   |
| GET    | `/api/orchestrate/execute/{name}` | Execute a pre-configured flow            |
| POST   | `/api/orchestrate/execute/adhoc`  | Execute an ad-hoc flow from request body |

### Dummy Endpoints (for testing)

| Method | Endpoint                      | Description                    |
|--------|-------------------------------|--------------------------------|
| GET    | `/api/dummy/user`             | Returns sample user data       |
| GET    | `/api/dummy/orders`           | Returns sample order data      |
| GET    | `/api/dummy/notifications`    | Returns sample notifications   |
| GET    | `/api/dummy/preferences`      | Returns sample preferences     |
| POST   | `/api/dummy/analytics`        | Accepts analytics events       |
| GET    | `/api/dummy/slow?delayMs=N`   | Delayed response for testing   |
| GET    | `/api/dummy/error?statusCode=N` | Error response for testing   |

All dummy endpoints accept a `delayMs` query parameter to simulate latency.

## Running

```bash
# Build
mvn clean package

# Run
mvn spring-boot:run

# Or run the jar
java -jar target/webflux-orchestrator-0.0.1-SNAPSHOT.jar
```

## Example Usage

```bash
# List available flows
curl http://localhost:8080/api/orchestrate/flows

# Execute the user-dashboard flow
curl http://localhost:8080/api/orchestrate/execute/user-dashboard

# Execute the parallel-blast flow
curl http://localhost:8080/api/orchestrate/execute/parallel-blast

# Execute an ad-hoc flow
curl -X POST http://localhost:8080/api/orchestrate/execute/adhoc \
  -H "Content-Type: application/json" \
  -d '{
    "name": "my-adhoc-flow",
    "stages": [{
      "name": "quick-check",
      "executionMode": "PARALLEL",
      "steps": [
        {"id": "s1", "url": "http://localhost:8080/api/dummy/user", "method": "GET", "timeoutMs": 3000},
        {"id": "s2", "url": "http://localhost:8080/api/dummy/orders", "method": "GET", "timeoutMs": 3000}
      ]
    }]
  }'
```

## Response Format

```json
{
  "flowName": "user-dashboard",
  "startedAt": "2024-01-01T00:00:00Z",
  "completedAt": "2024-01-01T00:00:01Z",
  "totalDurationMs": 1200,
  "success": true,
  "stageResults": [
    {
      "stageName": "fetch-user-data",
      "executionMode": "PARALLEL",
      "durationMs": 750,
      "success": true,
      "stepResults": [
        {
          "stepId": "user-profile",
          "statusCode": 200,
          "responseBody": { ... },
          "durationMs": 520,
          "success": true
        }
      ]
    }
  ]
}
```

## Pre-configured Flows

1. **user-dashboard** - Mixed parallel + sequential: fetches user data in parallel, then posts analytics sequentially.
2. **sequential-pipeline** - All steps execute one after another.
3. **parallel-blast** - All calls fire simultaneously.

## Tech Stack

- Java 17
- Spring Boot 3.2.5
- Spring WebFlux (reactive, non-blocking)
- Project Reactor
- Netty (embedded server)
