# Test Harness API Contract

**Feature Branch**: `001-rustjni-integration`
**Contract Version**: 1.0.0
**Date**: 2026-02-14

## Overview

This contract defines the public API for the load testing harness. The harness is designed to be used as a standalone test binary or integrated into the test suite.

---

## Module: `load_test`

**File**: `rumqttc/tests/load_test.rs` or `examples/load_test.rs`

### Structs

#### `LoadTestConfig`

```rust
pub struct LoadTestConfig {
    pub num_clients: usize,
    pub topics_per_client: usize,
    pub broker_addr: String,
    pub mqtt_version: MqttVersion,
    pub max_subscriptions_per_second: u32,
    pub connection_timeout_secs: u64,
    pub steady_state_duration_secs: u64,
    pub keep_alive_secs: u64,
    pub client_id_prefix: String,
    pub qos: QoS,
    pub enable_message_flood: bool,
    pub messages_per_second: u32,
    pub phases: TestPhases,
}
```

**Constructor**:
```rust
impl LoadTestConfig {
    /// Creates a default configuration suitable for the 100 clients × 100 topics test
    pub fn default() -> Self;

    /// Creates configuration from CLI arguments
    pub fn from_args(args: CliArgs) -> Result<Self, ConfigError>;

    /// Validates the configuration
    pub fn validate(&self) -> Result<(), ConfigError>;
}
```

**CLI Integration**:
```rust
#[derive(Parser, Debug)]
#[command(author, version, about, long_about = None)]
pub struct CliArgs {
    /// Number of concurrent clients (default: 100)
    #[arg(short, long, default_value = "100")]
    num_clients: usize,

    /// Topics each client subscribes to (default: 100)
    #[arg(short = 't', long, default_value = "100")]
    topics_per_client: usize,

    /// Broker address (default: "127.0.0.1:1883")
    #[arg(short, long, default_value = "127.0.0.1:1883")]
    broker: String,

    /// MQTT version: 311 or 500 (default: 311)
    #[arg(short, long, default_value = "311")]
    mqtt_version: u16,

    /// Maximum subscriptions per second (default: 500)
    #[arg(short = 'r', long, default_value = "500")]
    rate: u32,

    /// Steady state duration in seconds (default: 60)
    #[arg(short, long, default_value = "60")]
    duration: u64,

    /// Enable message flood test
    #[arg(short, long, default_value = "false")]
    flood: bool,

    /// Export results to CSV file
    #[arg(short, long, value_name = "FILE")]
    output: Option<PathBuf>,

    /// Verbose output
    #[arg(short, long)]
    verbose: bool,
}
```

---

#### `LoadTestOrchestrator`

```rust
pub struct LoadTestOrchestrator {
    config: LoadTestConfig,
}
```

**API Methods**:
```rust
impl LoadTestOrchestrator {
    /// Creates a new orchestrator with the given configuration
    pub fn new(config: LoadTestConfig) -> Self;

    /// Runs the complete load test suite
    ///
    /// Returns aggregated test results or error
    pub async fn run(&mut self) -> Result<LoadTestResult, TestError>;

    /// Runs only the connection surge phase
    pub async fn run_connection_surge(&mut self) -> Result<ConnectionMetrics, TestError>;

    /// Runs only the subscription storm phase
    pub async fn run_subscription_storm(&mut self) -> Result<SubscriptionMetrics, TestError>;

    /// Runs only the steady state phase
    pub async fn run_steady_state(&mut self) -> Result<Option<MessageMetrics>, TestError>;

    /// Cancels the currently running test
    pub fn cancel(&self);
}
```

---

#### `LoadTestResult`

```rust
pub struct LoadTestResult {
    pub config: LoadTestConfig,
    pub start_time: Instant,
    pub end_time: Instant,
    pub duration: Duration,
    pub success: bool,
    pub connections: ConnectionMetrics,
    pub subscriptions: SubscriptionMetrics,
    pub messages: Option<MessageMetrics>,
    pub resources: ResourceMetrics,
    pub errors: ErrorSummary,
}
```

**API Methods**:
```rust
impl LoadTestResult {
    /// Check if results meet all performance requirements
    pub fn meets_requirements(&self) -> bool;

    /// Generate a human-readable summary
    pub fn summary(&self) -> String;

    /// Export results to CSV format
    pub fn to_csv(&self) -> String;

    /// Serialize to JSON
    pub fn to_json(&self) -> Result<String, serde_json::Error>;

    /// Write results to file
    pub fn write_to_file(&self, path: &Path) -> Result<(), io::Error>;
}
```

---

### Enums

#### `MqttVersion`

```rust
pub enum MqttVersion {
    MQTT_3_1_1,
    MQTT_5_0,
}

impl From<u16> for MqttVersion {
    fn from(v: u16) -> Self {
        match v {
            311 => MqttVersion::MQTT_3_1_1,
            500 => MqttVersion::MQTT_5_0,
            _ => panic!("Invalid MQTT version: {}", v),
        }
    }
}
```

---

#### `TestError`

```rust
pub enum TestError {
    Configuration(ConfigError),
    SystemResource(ResourceError),
    BrokerConnection(String),
    Timeout(Duration),
    Internal(String),
}

impl std::fmt::Display for TestError { /* ... */ }
impl std::error::Error for TestError { /* ... */ }
```

---

#### `ConfigError`

```rust
pub enum ConfigError {
    InvalidValue(String),
    MissingField(String),
    ValidationFailed(String),
}

impl std::fmt::Display for ConfigError { /* ... */ }
impl std::error::Error for ConfigError { /* ... */ }
```

---

### Traits

#### `Exportable`

```rust
pub trait Exportable {
    /// Export data to CSV format
    fn to_csv(&self) -> String;

    /// Export data to JSON format
    fn to_json(&self) -> Result<String, serde_json::Error>;
}
```

**Implemented by**:
- `LoadTestResult`
- `ConnectionMetrics`
- `SubscriptionMetrics`
- `MessageMetrics`
- `ResourceMetrics`

---

## Usage Examples

### Basic Usage

```rust
use rumqttc::load_test::{LoadTestOrchestrator, LoadTestConfig};

#[tokio::main]
async fn main() -> Result<(), Box<dyn std::error::Error>> {
    // Create default configuration (100 clients × 100 topics)
    let config = LoadTestConfig::default();

    // Run the test
    let mut orchestrator = LoadTestOrchestrator::new(config);
    let result = orchestrator.run().await?;

    // Print summary
    println!("{}", result.summary());

    // Check if requirements met
    if result.meets_requirements() {
        println!("✅ Test passed all requirements");
    } else {
        println!("❌ Test failed some requirements");
        std::process::exit(1);
    }

    Ok(())
}
```

### CLI Usage

```bash
# Run default test (100 clients × 100 topics)
cargo run --example load_test

# Custom test: 50 clients, 200 topics each
cargo run --example load_test -- --num-clients 50 --topics-per-client 200

# Run with custom broker
cargo run --example load_test -- --broker localhost:1883 --mqtt-version 500

# Enable message flood test with CSV export
cargo run --example load_test -- --flood --output results.csv --verbose

# Test only connection phase (short duration)
cargo run --example load_test -- --duration 10 --phases connection
```

### Custom Configuration

```rust
use rumqttc::load_test::{LoadTestConfig, LoadTestOrchestrator, TestPhases};

let config = LoadTestConfig {
    num_clients: 200,
    topics_per_client: 50,
    broker_addr: "192.168.1.100:1883".to_string(),
    mqtt_version: MqttVersion::MQTT_5_0,
    max_subscriptions_per_second: 1000,
    connection_timeout_secs: 60,
    steady_state_duration_secs: 120,
    keep_alive_secs: 30,
    client_id_prefix: "custom-test".to_string(),
    qos: QoS::ExactlyOnce,
    enable_message_flood: true,
    messages_per_second: 20,
    phases: TestPhases {
        connection_surge: true,
        subscription_storm: true,
        steady_state: true,
        graceful_shutdown: false,
    },
};

config.validate()?;
let mut orchestrator = LoadTestOrchestrator::new(config);
let result = orchestrator.run().await?;
```

---

## Error Handling

All public functions return `Result<T, E>` where:
- `T` is the success type
- `E` is an error type implementing `std::error::Error`

Error types are hierarchical:
- `TestError` - Top-level test errors
  - `ConfigError` - Configuration validation errors
  - `ResourceError` - System resource availability errors

Example error handling:
```rust
match orchestrator.run().await {
    Ok(result) => {
        println!("Test completed successfully");
        println!("{}", result.summary());
    }
    Err(TestError::Configuration(err)) => {
        eprintln!("Configuration error: {}", err);
        eprintln!("Run with --help for usage information");
        std::process::exit(2);
    }
    Err(TestError::SystemResource(err)) => {
        eprintln!("System resource error: {}", err);
        eprintln!("Please ensure sufficient file descriptors and memory are available");
        std::process::exit(3);
    }
    Err(err) => {
        eprintln!("Test failed: {}", err);
        std::process::exit(1);
    }
}
```

---

## Performance Guarantees

The test harness itself is designed to have minimal overhead:
- Metric collection latency: <1ms per event
- Memory overhead: <100MB for orchestrator (excluding client memory)
- No blocking operations in the hot path

---

## Thread Safety

- `LoadTestConfig` is `Clone + Send + Sync` (read-only after creation)
- `LoadTestResult` is `Send` (can be moved across threads)
- Orchestrator methods must be called from the tokio runtime

---

## Versioning

API follows semantic versioning:
- `1.0.0` - Initial release with 100 clients × 100 topics support
- Breaking changes will increment major version
- Additions (new features) increment minor version
- Bug fixes increment patch version

---

## Future Extensions

Planned API additions (non-breaking):
- `run_with_progress(callback)` - Real-time progress updates
- `run_async_stream()` - Stream results as they arrive
- `compare_results(other)` - Compare two test results
- `baseline()` - Compare against known good baseline

These will be added in future versions without breaking existing API.
