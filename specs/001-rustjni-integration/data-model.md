# Data Model: Load Testing Framework

**Feature Branch**: `001-rustjni-integration`
**Date**: 2026-02-14

## Overview

This document defines the core data structures and entities for the load testing framework that orchestrates 100 MQTT clients with 10,000 total subscriptions.

---

## Core Entities

### 1. LoadTestConfig

**Description**: Configuration parameters for the load test. Controls all test behavior.

**Fields**:
```rust
pub struct LoadTestConfig {
    // Test scale parameters
    pub num_clients: usize,                    // Number of concurrent clients (default: 100)
    pub topics_per_client: usize,              // Topics each client subscribes to (default: 100)

    // Broker configuration
    pub broker_addr: String,                   // Broker address (default: "127.0.0.1:1883")
    pub mqtt_version: MqttVersion,            // MQTT version: 3.1.1 or 5.0 (default: MQTT_3_1_1)

    // Timing and rate limiting
    pub max_subscriptions_per_second: u32,    // Subscription rate limit (default: 500)
    pub connection_timeout_secs: u64,         // Connection attempt timeout (default: 30)
    pub steady_state_duration_secs: u64,       // How long to run steady state (default: 60)

    // Client options
    pub keep_alive_secs: u64,                 // MQTT keep-alive interval (default: 10)
    pub client_id_prefix: String,             // Client ID prefix (default: "load-test-client")
    pub qos: QoS,                             // QoS level for subscriptions (default: AtLeastOnce)

    // Message flood test (optional)
    pub enable_message_flood: bool,           // Whether to publish test messages (default: false)
    pub messages_per_second: u32,            // Message rate per topic (default: 10)

    // Test phases
    pub phases: TestPhases,                   // Which test phases to run (default: All)
}

pub enum MqttVersion {
    MQTT_3_1_1,
    MQTT_5_0,
}

#[derive(Clone, Copy)]
pub struct TestPhases {
    pub connection_surge: bool,
    pub subscription_storm: bool,
    pub steady_state: bool,
    pub graceful_shutdown: bool,
}

impl Default for TestPhases {
    fn default() -> Self {
        Self {
            connection_surge: true,
            subscription_storm: true,
            steady_state: true,
            graceful_shutdown: true,
        }
    }
}
```

**Validation Rules**:
- `num_clients`: Must be >= 1, <= 1000 (practical limit)
- `topics_per_client`: Must be >= 1, <= 1000 (practical limit)
- `max_subscriptions_per_second`: Must be >= 1, <= 10000
- `keep_alive_secs`: Must be >= 5, <= 300
- `broker_addr`: Must be valid host:port format

---

### 2. LoadTestResult

**Description**: Aggregated results from the load test execution.

**Fields**:
```rust
pub struct LoadTestResult {
    pub config: LoadTestConfig,
    pub start_time: Instant,
    pub end_time: Instant,
    pub duration: Duration,
    pub success: bool,

    // Connection metrics
    pub connections: ConnectionMetrics,

    // Subscription metrics
    pub subscriptions: SubscriptionMetrics,

    // Message metrics (if enabled)
    pub messages: Option<MessageMetrics>,

    // Resource metrics
    pub resources: ResourceMetrics,

    // Error summary
    pub errors: ErrorSummary,
}

pub struct ConnectionMetrics {
    pub total_attempts: usize,
    pub successful_connections: usize,
    pub failed_connections: usize,
    pub success_rate: f32,
    pub latency_histogram: Histogram<u64>,      // Milliseconds
    pub p50_latency_ms: u64,
    pub p95_latency_ms: u64,
    pub p99_latency_ms: u64,
}

pub struct SubscriptionMetrics {
    pub total_subscriptions: usize,
    pub successful_subscriptions: usize,
    pub failed_subscriptions: usize,
    pub success_rate: f32,
    pub latency_histogram: Histogram<u64>,      // Milliseconds
    pub p50_latency_ms: u64,
    pub p95_latency_ms: u64,
    pub p99_latency_ms: u64,
}

pub struct MessageMetrics {
    pub messages_published: usize,
    pub messages_received: usize,
    pub throughput_per_second: f64,            // Messages/second
    pub avg_message_size_bytes: usize,
}

pub struct ResourceMetrics {
    pub peak_memory_mb: usize,
    pub final_memory_mb: usize,
    pub memory_leak_detected: bool,
    pub max_file_descriptors: usize,
    pub final_file_descriptors: usize,
}
```

**Derived Metrics**:
- `connections.success_rate` = `successful_connections / total_attempts`
- `subscriptions.success_rate` = `successful_subscriptions / total_subscriptions`
- `resources.memory_leak_detected` = true if `final_memory_mb` >= `peak_memory_mb * 0.95` (within 5% of peak after cleanup)

---

### 3. MetricEvent

**Description**: Individual metric events sent from client tasks to the central collector.

**Discriminator**: `event_type` enum

```rust
pub enum MetricEvent {
    Connected {
        client_id: usize,
        latency_ms: u64,
        timestamp: Instant,
    },
    ConnectionFailed {
        client_id: usize,
        error: String,
        timestamp: Instant,
    },
    Subscribed {
        client_id: usize,
        topic: String,
        latency_ms: u64,
        timestamp: Instant,
    },
    SubscriptionFailed {
        client_id: usize,
        topic: String,
        error: String,
        timestamp: Instant,
    },
    MessageReceived {
        client_id: usize,
        topic: String,
        size_bytes: usize,
        timestamp: Instant,
    },
    Disconnected {
        client_id: usize,
        reason: DisconnectReason,
        timestamp: Instant,
    },
}

pub enum DisconnectReason {
    NormalShutdown,
    ConnectionLost,
    Error(String),
}
```

---

### 4. ClientTask

**Description**: Represents one MQTT client's lifecycle as an async task.

**Fields**:
```rust
pub struct ClientTask {
    pub id: usize,
    pub client: AsyncClient,
    pub eventloop: EventLoop,
    pub config: ClientConfig,
    pub metrics_tx: Sender<MetricEvent>,
    pub shutdown_rx: Receiver<ShutdownSignal>,
}

pub struct ClientConfig {
    pub broker_addr: String,
    pub client_id: String,
    pub topics: Vec<TopicConfig>,
    pub keep_alive: Duration,
    pub mqtt_version: MqttVersion,
}

pub struct TopicConfig {
    pub name: String,
    pub qos: QoS,
    pub expected_messages: usize,
}
```

**State Transitions**:
```
Initialized → Connecting → Connected → Subscribing → Subscribed
                         ↓            ↓             ↓
                    Failed ←──── Failed ←────── Failed ←─────
                                           ↓
                                    SteadyState
                                           ↓
                                    ShuttingDown
                                           ↓
                                    Completed / Failed
```

---

### 5. MetricsCollector

**Description**: Central collector that aggregates metrics from all client tasks.

**Fields**:
```rust
pub struct MetricsCollector {
    pub config: LoadTestConfig,
    pub event_rx: Receiver<MetricEvent>,
    pub result: LoadTestResult,

    // Internal tracking
    pub connected_clients: HashSet<usize>,
    pub subscriptions_per_client: HashMap<usize, usize>,
    pub errors: Vec<MetricEvent>,
}
```

**Relationships**:
- Receives `MetricEvent` from 100 `ClientTask` instances via channel
- Aggregates into `LoadTestResult` structure
- One-to-many: One collector, many clients

---

### 6. LoadTestOrchestrator

**Description**: Main test controller that manages the entire load test lifecycle.

**Fields**:
```rust
pub struct LoadTestOrchestrator {
    pub config: LoadTestConfig,
    pub tasks: Vec<JoinHandle<ClientResult>>,
    pub collector: MetricsCollector,
    pub system_checker: SystemResourceChecker,
}

pub struct ClientResult {
    pub client_id: usize,
    pub success: bool,
    pub connected: bool,
    pub subscribed: bool,
    pub messages_received: usize,
    pub error: Option<String>,
}
```

**Responsibilities**:
1. Pre-flight resource checks
2. Spawn 100 client tasks
3. Coordinate test phases
4. Collect results
5. Generate reports
6. Clean shutdown

---

## Relationships

```mermaid
classDiagram
    LoadTestOrchestrator "1" --> "1" MetricsCollector
    LoadTestOrchestrator "1" --> "100" ClientTask
    LoadTestOrchestrator "1" --> "1" SystemResourceChecker
    LoadTestOrchestrator "1" --> "1" LoadTestConfig
    ClientTask "1" --> "1" ClientConfig
    ClientTask "1" --> "1" AsyncClient
    ClientTask "1..100" --> "*" MetricEvent
    MetricsCollector "1" --> "*" MetricEvent
    MetricsCollector "1" --> "1" LoadTestResult
    LoadTestResult "1" --> "1" ConnectionMetrics
    LoadTestResult "1" --> "1" SubscriptionMetrics
    LoadTestResult "1" --> "0..1" MessageMetrics
    LoadTestResult "1" --> "1" ResourceMetrics
```

---

## Data Flow

1. **Configuration**: User provides `LoadTestConfig` (CLI args or config file)
2. **Initialization**: `LoadTestOrchestrator` validates config and checks resources
3. **Task Spawning**: Orchestrator spawns 100 `ClientTask` instances, each with:
   - Unique `client_id` (0-99)
   - `AsyncClient` with unique client ID
   - 100 `TopicConfig` entries (e.g., `client-0/topic-0` through `client-0/topic-99`)
   - `metrics_tx` channel sender
4. **Metric Collection**: Each `ClientTask` emits `MetricEvent`s as operations complete
5. **Aggregation**: `MetricsCollector` aggregates events into histograms and counters
6. **Result Generation**: At test end, `LoadTestResult` is constructed with all metrics
7. **Reporting**: Results exported to console, CSV, and optional JSON

---

## Validation Rules

### LoadTestConfig Validation
```rust
impl LoadTestConfig {
    pub fn validate(&self) -> Result<(), ConfigError> {
        if self.num_clients == 0 {
            return Err(ConfigError::InvalidValue("num_clients must be >= 1"));
        }
        if self.num_clients > 1000 {
            return Err(ConfigError::InvalidValue("num_clients cannot exceed 1000"));
        }
        if self.topics_per_client == 0 {
            return Err(ConfigError::InvalidValue("topics_per_client must be >= 1"));
        }
        if self.num_clients * self.topics_per_client > 100_000 {
            return Err(ConfigError::InvalidValue("Total subscriptions cannot exceed 100,000"));
        }
        Ok(())
    }
}
```

### LoadTestResult Validation
```rust
impl LoadTestResult {
    pub fn meets_requirements(&self) -> bool {
        // Connection success rate >= 95%
        if self.connections.success_rate < 0.95 {
            return false;
        }
        // Subscription success rate >= 95%
        if self.subscriptions.success_rate < 0.95 {
            return false;
        }
        // P95 connection latency <= 500ms
        if self.connections.p95_latency_ms > 500 {
            return false;
        }
        // No memory leaks
        if self.resources.memory_leak_detected {
            return false;
        }
        true
    }
}
```

---

## Storage Strategy

All data is in-memory during test execution. Post-test:
- `LoadTestResult` serialized to JSON for archival
- Metrics exported to CSV for analysis
- Optional: Metrics pushed to Prometheus endpoint

---

## Performance Considerations

- **Channel Buffering**: `tokio::sync::mpsc` channels with buffer size 1000 to prevent blocking
- **Histogram Precision**: `hdrhistogram` with configurable precision (default: 2 significant digits)
- **Memory**: Expected usage ~2GB for 100 clients with 10,000 subscriptions
- **Concurrency**: All 100 clients run in parallel on tokio multi-threaded runtime

---

## Migration Notes

N/A - New feature, no existing data to migrate.
