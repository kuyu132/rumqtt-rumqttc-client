# Quick Start: Load Testing Framework

**Feature**: 100 Clients × 100 Topics Load Test
**Estimated Setup Time**: 5 minutes
**Estimated Test Runtime**: 2-3 minutes (default configuration)

---

## Prerequisites

- Rust 1.64.0 or later
- Unix-like system (Linux/macOS) with file descriptor limits >= 1024
- At least 2GB available RAM
- 4+ CPU cores recommended (8+ ideal)
- MQTT broker (local or remote)

---

## Step 1: Check System Resources

Before running tests, verify your system has sufficient resources:

```bash
# Check file descriptor limit (need >= 1024)
ulimit -n

# If limit is too low, increase it:
ulimit -n 4096

# Check available memory (need >= 2GB)
free -h  # Linux
vm_stat | head -n 1 | awk '{print "Free memory: " $4 * 4 / 1024 / 1024 " GB"}'  # macOS

# Check CPU cores
nproc  # Linux
sysctl -n hw.ncpu  # macOS
```

**Expected Output**:
- File descriptors: >= 1024
- Free memory: >= 2GB
- CPU cores: >= 4

---

## Step 2: Start MQTT Broker

### Option A: Use Local Test Broker (Recommended)

The repository includes a test broker in `mqtt-test-server/`:

```bash
cd mqtt-test-server
cargo run
```

The broker will start on `127.0.0.1:1883`.

### Option B: Use Mosquitto

```bash
# Install mosquitto (macOS)
brew install mosquitto

# Install mosquitto (Linux)
sudo apt-get install mosquitto mosquitto-clients

# Start mosquitto
mosquitto -v
```

### Option C: Use Public Broker (Not Recommended for Load Tests)

```bash
# Use test.mosquitto.org (may have rate limits)
# Specify with --broker flag when running test
```

---

## Step 3: Run Default Load Test

Once broker is running, execute the default test:

```bash
# From repository root
cargo test --test load_test -- --nocapture
```

Or run as example:

```bash
cargo run --example load_test
```

**What This Does**:
- Spawns 100 MQTT clients
- Each client subscribes to 100 unique topics (10,000 total)
- Measures connection and subscription latency
- Runs steady state for 60 seconds
- Reports results to console

**Expected Runtime**: 2-3 minutes

---

## Step 4: Interpret Results

The test will output a summary like:

```
================================================================================
Load Test Results
================================================================================
Configuration:
  Clients: 100
  Topics per client: 100
  Total subscriptions: 10,000
  Broker: 127.0.0.1:1883
  MQTT version: 3.1.1

Results:
  Duration: 2m 34s
  Success: ✅

Connection Metrics:
  Attempts: 100
  Successful: 100
  Failed: 0
  Success rate: 100.0%
  Latency (p50/p95/p99): 124ms / 312ms / 487ms

Subscription Metrics:
  Total subscriptions: 10,000
  Successful: 10,000
  Failed: 0
  Success rate: 100.0%
  Latency (p50/p95/p99): 8ms / 23ms / 45ms

Resource Metrics:
  Peak memory: 1.8 GB
  Final memory: 180 MB
  Memory leak detected: ❌ No

Validation:
  Connection success rate (≥95%): ✅ 100.0%
  Subscription success rate (≥95%): ✅ 100.0%
  P95 connection latency (≤500ms): ✅ 312ms
  Memory leak detection: ✅ No leaks

Overall Result: ✅ PASSED
================================================================================
```

**Key Metrics**:
- ✅ **Success rates** should be ≥95%
- ✅ **P95 latency** should be ≤500ms for connections
- ✅ **Memory leak detected** should be "No"

---

## Step 5: Customize Test Parameters

### Reduce Test Scale (Quick Test)

```bash
cargo run --example load_test -- \
  --num-clients 10 \
  --topics-per-client 10 \
  --duration 10
```

This runs a smaller test (10 clients × 10 topics = 100 subscriptions, 10 second duration).

### Increase Test Scale (Stress Test)

```bash
cargo run --example load_test -- \
  --num-clients 200 \
  --topics-per-client 200 \
  --duration 120
```

This runs a larger test (200 clients × 200 topics = 40,000 subscriptions, 2 minute duration).

### Test MQTT 5.0

```bash
cargo run --example load_test -- --mqtt-version 500
```

### Enable Message Flood

```bash
cargo run --example load_test -- \
  --flood \
  --messages-per-second 20
```

This publishes 20 messages/second to each subscribed topic (2,000 messages/second total).

### Export Results to CSV

```bash
cargo run --example load_test -- --output results.csv
```

Results are saved to `results.csv` for further analysis.

---

## Step 6: Debug Failed Tests

If a test fails, check:

1. **Broker Connection**:
   ```bash
   # Test broker connectivity
   telnet 127.0.0.1 1883
   # Should connect successfully (blank screen)
   ```

2. **Resource Limits**:
   ```bash
   # Check for "too many open files" errors
   dmesg | grep -i "file\|limit"  # Linux

   # Check memory pressure
   htop  # or top
   ```

3. **Verbose Logging**:
   ```bash
   cargo run --example load_test -- --verbose
   ```

4. **Check Broker Logs**:
   - Look for "connection refused", "rate limit", "quota exceeded" messages

5. **Single Client Test**:
   ```bash
   # Test with one client to isolate issues
   cargo run --example load_test -- --num-clients 1 --topics-per-client 10
   ```

---

## Common Issues and Solutions

### Issue: "Too many open files"

```bash
# Increase file descriptor limit
ulimit -n 4096

# Make permanent (add to ~/.bashrc or ~/.zshrc)
echo "ulimit -n 4096" >> ~/.bashrc
```

### Issue: "Out of memory"

```bash
# Reduce test scale
cargo run --example load_test -- --num-clients 50 --topics-per-client 50

# Or close other applications to free memory
```

### Issue: Connection timeout

```bash
# Increase timeout
cargo run --example load_test -- --connection-timeout 60

# Check broker is running
netstat -an | grep 1883  # Should show LISTEN
```

### Issue: Broker rejects connections

```bash
# Check broker limits (mosquitto)
mosquitto -v 2>&1 | grep "limit"

# Increase broker limits (mosquitto.conf)
max_connections 200
max_subscriptions 20000
```

---

## Advanced Usage

### Integration Tests

Use the test harness in integration tests:

```rust
#[tokio::test]
async fn test_load_100_clients() {
    let config = LoadTestConfig::default();
    let mut orchestrator = LoadTestOrchestrator::new(config);
    let result = orchestrator.run().await.unwrap();
    assert!(result.meets_requirements());
}
```

### Automated Benchmarking

Run tests periodically and compare results:

```bash
# Run baseline test
cargo run --example load_test -- --output baseline.csv

# Run after code changes
cargo run --example load_test -- --output current.csv

# Compare results
python scripts/compare_benchmarks.py baseline.csv current.csv
```

### CI/CD Integration

Add to GitHub Actions:

```yaml
name: Load Test

on: [push, pull_request]

jobs:
  load_test:
    runs-on: ubuntu-latest
    steps:
      - uses: actions/checkout@v3
      - uses: actions-rs/toolchain@v1
        with:
          toolchain: stable
      - name: Start MQTT broker
        run: |
          docker run -d -p 1883:1883 eclipse-mosquitto:2
      - name: Run load test
        run: cargo run --example load_test
```

---

## Next Steps

- Read the full [API Contract](contracts/test-harness-api.md) for advanced usage
- Check [Data Model](data-model.md) for detailed structure definitions
- Review [Research Findings](research.md) for implementation details

---

## Getting Help

- Open an issue on GitHub for bugs or feature requests
- Check existing test results in `mqtt-performance-tests/results/`
- Review broker logs for connection/subscription errors

---

## Performance Tips

1. **Run broker locally** - Eliminates network latency
2. **Use SSD** - Faster I/O for broker message storage
3. **Disable debug logging** - `RUST_LOG=warn` for production runs
4. **Pin CPU cores** - On Linux, use `taskset` to isolate test threads
5. **Use release builds** - `cargo run --release --example load_test` for 2-3x speedup

---

## Example Test Session

```bash
# 1. Start broker in one terminal
$ mosquitto -v

# 2. Run load test in another terminal
$ cargo run --example load_test -- --verbose --num-clients 100 --topics-per-client 100

# 3. Monitor system resources in a third terminal
$ watch -n 1 'free -h && echo "---" && ulimit -n'

# 4. After test completes, view results
$ cat results.csv | column -t -s,
```

---

**Happy Testing! 🚀**
