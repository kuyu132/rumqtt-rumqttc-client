# Research: Load Testing Framework - 100 Clients × 100 Topics

**Feature Branch**: `001-rustjni-integration`
**Research Date**: 2026-02-14
**Researcher**: Automated Planning

## Overview

This document consolidates research findings for implementing a load testing framework that validates rumqttc's performance under high concurrent load (100 clients, 10,000 subscriptions total).

---

## Research Topic 1: Load Testing Architecture Pattern

**Decision**: Async Orchestrator Pattern with Tokio Task Spawning

**Rationale**:
- rumqttc is built on tokio async runtime (already a dependency)
- Each `AsyncClient` has its own eventloop that must be polled continuously
- Using `tokio::task::spawn` allows 100 independent client tasks to run concurrently
- `tokio::sync::mpsc` channels enable centralized metrics collection from all clients
- Async pattern aligns with rumqttc's `AsyncClient` API design

**Alternatives Considered**:
1. **Thread-based (std::thread)**: Rejected because it would require using blocking `Client` API, which is less efficient and doesn't leverage rumqttc's async architecture
2. **Single-threaded multiplexing**: Rejected because 100 eventloops would compete for poll time, creating unfair scheduling and potentially starving slow clients
3. **Actor framework (actix/async-std)**: Rejected because it adds unnecessary complexity; tokio is already a dependency and sufficient

**Technical Details**:
```rust
struct LoadTestOrchestrator {
    clients: Vec<JoinHandle<TestResult>>,
    metrics_rx: Receiver<MetricEvent>,
    config: LoadTestConfig,
}

// Main orchestrator spawns 100 tasks
for i in 0..config.num_clients {
    let (client, eventloop) = AsyncClient::new(options, 10).unwrap();
    let metrics_tx = metrics_tx.clone();
    let handle = tokio::spawn(async move {
        // Run client lifecycle with metrics
    });
    clients.push(handle);
}
```

---

## Research Topic 2: Subscription Storm Strategy

**Decision**: Staged Subscription with Rate Limiting

**Rationale**:
- 10,000 simultaneous subscriptions may overwhelm broker or hit rate limits
- Staged approach allows measuring incremental performance degradation
- Rate limiting (e.g., 500 subscriptions/second) matches realistic deployment patterns
- Staging enables detection of broker limits before complete failure

**Alternatives Considered**:
1. **Immediate 10,000 subscriptions**: Rejected because it risks broker timeout/rejection, doesn't reflect realistic usage
2. **Random staggered timing**: Rejected because it's non-deterministic, hard to reproduce results
3. **Client-level batching**: Partially adopted - each client subscribes to 100 topics in batches, but across clients we use global rate limiting

**Technical Details**:
```rust
const MAX_SUBSCRIPTIONS_PER_SECOND: u32 = 500;

async fn subscribe_with_rate_limit(
    client: &mut AsyncClient,
    topics: Vec<Topic>,
) -> Result<(), Error> {
    let start = Instant::now();
    for (i, topic) in topics.iter().enumerate() {
        client.subscribe(topic.name, topic.qos).await?;

        // Rate limiting delay
        let elapsed = start.elapsed().as_secs_f64();
        let expected_time = i as f64 / MAX_SUBSCRIPTIONS_PER_SECOND as f64;
        if elapsed < expected_time {
            time::sleep(Duration::from_secs_f64(expected_time - elapsed)).await;
        }
    }
    Ok(())
}
```

**Topic Distribution**:
- Topic pattern: `client-{client_id}/topic-{topic_num}`
- Each client subscribes to 100 unique topics: `client-0/topic-0` through `client-0/topic-99`
- Total 10,000 unique topics (no subscription overlap between clients)
- This tests broker's subscription index management without message forwarding complexity

---

## Research Topic 3: Metrics Collection and Monitoring

**Decision**: Structured Metrics with Tracing

**Rationale**:
- `tracing` crate provides structured, contextual logging (rumqttc already uses `log`, can upgrade to `tracing`)
- Histograms for percentiles (p50, p95, p99) using `hdrhistogram` or `metrics` crate
- Metrics channel (`tokio::sync::mpsc`) allows centralized aggregation without blocking clients
- Export to console (JSON/CSV) and optional Prometheus format for dashboards

**Alternatives Considered**:
1. **Simple println()**: Rejected because unstructured, hard to parse, no percentiles
2. **Prometheus client**: Rejected as overkill for simple load tests, adds external dependency
3. **Database logging**: Rejected because unnecessary overhead for ephemeral tests

**Technical Details**:
```rust
#[derive(Debug)]
enum MetricEvent {
    Connected { client_id: usize, latency_ms: u64 },
    Subscribed { client_id: usize, topic: String, latency_ms: u64 },
    MessageReceived { client_id: usize, topic: String, size_bytes: usize },
    Error { client_id: usize, error: Error },
    Disconnected { client_id: usize },
}

struct MetricsCollector {
    connection_latency: Histogram<u64>,
    subscription_latency: Histogram<u64>,
    message_throughput: Counter,
    error_counts: HashMap<ErrorType, u64>,
}
```

**Metrics to Collect**:
- Connection establishment latency (p50, p95, p99)
- Subscription confirmation latency (p50, p95, p99)
- Message throughput (messages/second per client and aggregate)
- Memory usage (peak, stable, leak detection)
- Error rates (connection failures, subscription failures, timeouts)
- Resource utilization (file descriptors, goroutines equivalent)

---

## Research Topic 4: Test Broker Setup

**Decision**: Use Existing `mqtt-test-server` Module

**Rationale**:
- Repository already contains `mqtt-test-server/` directory
- Local broker eliminates network variability in tests
- Configurable broker settings for testing limits
- Allows deterministic test conditions

**Alternatives Considered**:
1. **Public broker (test.mosquitto.org)**: Rejected because shared resource, rate limits, network variability
2. **Mosquitto installation**: Rejected because adds external dependency, setup complexity
3. **VerneMQ/EMQX**: Rejected because overkill, existing test-server sufficient

**Technical Details**:
- Broker configuration: Allow 100+ concurrent connections, 10,000+ subscriptions
- Enable metrics endpoint on broker for server-side monitoring
- Broker should run on localhost (127.0.0.1:1883)
- No auth required for load tests (simplifies setup)

**Broker Settings Needed**:
```toml
max_connections = 200
max_subscriptions = 20000
max_queued_messages = 100000
```

---

## Research Topic 5: Resource Limits and Constraints

**Decision**: System Resource Detection and Graceful Degradation

**Rationale**:
- File descriptor limits can prevent 100 connections (ulimit -n)
- Memory limits should be detected before test to avoid OOM kills
- Test should fail fast if constraints unmet rather than produce invalid results
- Graceful degradation allows partial results even if some clients fail

**Technical Details**:
```rust
fn check_system_resources() -> ResourceCheckResult {
    // Check file descriptor limit (need at least 1024)
    // Check available memory (need at least 2GB)
    // Check CPU cores (recommend 4+ for 100 concurrent tasks)
}
```

**Resource Requirements**:
- File descriptors: 1024+ (100 connections + overhead)
- Memory: 2GB+ (100 clients + 10,000 subscriptions)
- CPU: 4 cores recommended (8+ ideal)
- Network: localhost (1Gbps+ throughput)

---

## Research Topic 6: Test Scenarios

**Decision**: Multi-Phase Test Suite

**Rationale**:
- Single monolithic test doesn't isolate performance characteristics
- Phased approach enables detection of degradation points
- Each phase can be run independently for debugging

**Test Phases**:

1. **Connection Surge**:
   - Start 100 clients simultaneously
   - Measure connection establishment latency
   - Verify all clients reach connected state
   - Duration: 30 seconds

2. **Subscription Storm**:
   - Each client subscribes to 100 topics
   - Rate limited to 500 subscriptions/second
   - Measure subscription confirmation latency
   - Verify all 10,000 subscriptions succeed
   - Duration: 20 seconds

3. **Steady State**:
   - Publish test messages to each topic
   - Measure message throughput and latency
   - Verify no memory leaks (stable memory over 60s)
   - Duration: 60 seconds

4. **Graceful Shutdown**:
   - Disconnect all clients gracefully
   - Verify no resource leaks (fd, memory)
   - Measure shutdown latency
   - Duration: 10 seconds

**Alternative Scenario**: **Message Flood Test**
- Publish 100 messages/second to each subscribed topic
- Total: 10,000 messages/second
- Test message handling throughput under load

---

## Research Topic 7: Error Handling and Test Validation

**Decision**: Comprehensive Error Tracking and Assertion-Based Validation

**Rationale**:
- Load tests must fail clearly when requirements unmet
- Need to distinguish between transient errors vs systematic failures
- Validation assertions ensure test success criteria are met

**Technical Details**:
```rust
struct TestValidation {
    // Success criteria
    connection_success_rate: f32, // Must be >= 0.95
    subscription_success_rate: f32, // Must be >= 0.95
    p95_connection_latency_ms: u64, // Must be <= 500
    p95_subscription_latency_ms: u64, // Must be <= 200
    memory_leak_detected: bool, // Must be false
}

impl TestValidation {
    fn validate(&self) -> Result<(), ValidationError> {
        if self.connection_success_rate < 0.95 {
            return Err(ValidationError::ConnectionRateTooLow);
        }
        // ... other validations
    }
}
```

---

## Summary of Technical Decisions

| Aspect | Decision | Key Dependencies |
|--------|----------|------------------|
| Architecture | Async Orchestrator with Tokio | tokio (existing) |
| Subscription Strategy | Staged with Rate Limiting | tokio::time (existing) |
| Metrics Collection | Structured with Tracing | tracing, hdrhistogram (new) |
| Test Broker | Local mqtt-test-server | Existing in repo |
| Resource Handling | Pre-flight checks | sys-info (new) |
| Test Structure | Multi-phase scenarios | Custom harness |

---

## Open Questions (to be resolved during implementation)

1. Should the load test be integrated into `cargo test` or as a separate binary? **DECISION**: Separate binary in `examples/` or `tests/` directory for flexibility
2. Should metrics be persisted to files for historical comparison? **DECISION**: Yes, CSV export for historical tracking
3. Should the test support configurable broker endpoints for remote testing? **DECISION**: Yes, but default to localhost
4. Should we test both MQTT 3.1.1 and MQTT 5.0? **DECISION**: Parameterizable, default to 3.1.1

---

## Dependencies to Add

```toml
[dev-dependencies]
tracing = "0.1"
tracing-subscriber = "0.3"
hdrhistogram = "7.5"
sys-info = "0.9"
serde_json = "1.0"
clap = { version = "4.0", features = ["derive"] }
```

---

## Next Steps (Phase 1)

With research complete, proceed to:
1. Generate `data-model.md` defining test configuration and metrics structures
2. Design test harness interfaces and contracts
3. Create implementation tasks breakdown
