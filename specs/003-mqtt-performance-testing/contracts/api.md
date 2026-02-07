# API Contracts: MQTT 性能测试套件

**Date**: 2026-02-07  
**Feature**: 003-mqtt-performance-testing

## Python 测试脚本 API

### mqtt_test_client.py

#### run_test(config: TestConfig) -> TestResult

运行一次完整的 MQTT 性能测试。

**Parameters**:
- `config` (TestConfig): 测试配置对象

**Returns**:
- `TestResult`: 测试结果对象

**Raises**:
- `ConnectionError`: 无法连接到 MQTT 服务器
- `ValueError`: 配置参数无效
- `RuntimeError`: 测试执行失败

**Example**:
```python
from mqtt_test_client import run_test, TestConfig

config = TestConfig(
    brokerHost="192.168.1.35",
    brokerPort=1883,
    connectionCount=10,
    messagesPerConnection=100
)

result = run_test(config)
print(f"Test completed: {result.summary.totalMessagesSent} messages sent")
```

### performance_analyzer.py

#### analyze_performance(data_points: List[PerformanceDataPoint]) -> PerformanceSummary

分析性能数据点，生成统计摘要。

**Parameters**:
- `data_points` (List[PerformanceDataPoint]): 性能数据点列表

**Returns**:
- `PerformanceSummary`: 性能摘要对象

**Example**:
```python
from performance_analyzer import analyze_performance

summary = analyze_performance(result.performanceDataPoints)
print(f"Average CPU: {summary.avgCpuUsagePercent}%")
print(f"Peak Memory: {summary.maxMemoryUsageMB}MB")
```

### report_generator.py

#### generate_report(result: TestResult, format: ReportFormat) -> TestReport

生成测试报告。

**Parameters**:
- `result` (TestResult): 测试结果对象
- `format` (ReportFormat): 报告格式（JSON, MARKDOWN, CSV）

**Returns**:
- `TestReport`: 测试报告对象

**Example**:
```python
from report_generator import generate_report, ReportFormat

report = generate_report(result, ReportFormat.MARKDOWN)
with open("report.md", "w") as f:
    f.write(report.content)
```

## Android 测试应用 API

### PerformanceMonitor

#### startMonitoring(intervalMs: Long): Unit

开始性能监控。

**Parameters**:
- `intervalMs` (Long): 采样间隔（毫秒）

**Throws**:
- `IllegalStateException`: 监控已启动

**Example**:
```kotlin
val monitor = PerformanceMonitor(context)
monitor.startMonitoring(1000) // 每秒采样一次
```

#### stopMonitoring(): Unit

停止性能监控。

**Throws**:
- `IllegalStateException`: 监控未启动

**Example**:
```kotlin
monitor.stopMonitoring()
```

#### getCurrentPerformanceData(): PerformanceDataPoint?

获取当前性能数据。

**Returns**:
- `PerformanceDataPoint?`: 当前性能数据点，如果监控未启动则返回 null

**Example**:
```kotlin
val data = monitor.getCurrentPerformanceData()
data?.let {
    println("CPU: ${it.cpuUsagePercent}%")
    println("Memory: ${it.memoryUsageMB}MB")
}
```

#### getPerformanceHistory(): List<PerformanceDataPoint>

获取性能历史数据。

**Returns**:
- `List<PerformanceDataPoint>`: 性能数据点列表（按时间排序）

**Example**:
```kotlin
val history = monitor.getPerformanceHistory()
history.forEach { point ->
    println("${point.timestamp}: CPU=${point.cpuUsagePercent}%")
}
```

### TestRunner

#### runTest(config: TestConfig, callback: TestCallback): Unit

运行性能测试。

**Parameters**:
- `config` (TestConfig): 测试配置
- `callback` (TestCallback): 测试回调接口

**Throws**:
- `IllegalStateException`: 测试已在运行

**Example**:
```kotlin
val runner = TestRunner(context)
val config = TestConfig(
    brokerHost = "192.168.1.35",
    brokerPort = 1883,
    connectionCount = 10,
    messagesPerConnection = 100
)

runner.runTest(config, object : TestCallback {
    override fun onProgress(progress: Int) {
        println("Progress: $progress%")
    }
    
    override fun onDataPoint(point: PerformanceDataPoint) {
        // 处理性能数据点
    }
    
    override fun onComplete(result: TestResult) {
        println("Test completed: ${result.summary.totalMessagesSent} messages")
    }
    
    override fun onError(error: Throwable) {
        println("Test failed: ${error.message}")
    }
})
```

#### stopTest(): Unit

停止正在运行的测试。

**Throws**:
- `IllegalStateException`: 测试未运行

**Example**:
```kotlin
runner.stopTest()
```

### MultiConnectionTest

#### createConnections(count: Int, config: MqttConfig): List<MqttClient>

创建多个 MQTT 连接。

**Parameters**:
- `count` (Int): 连接数量
- `config` (MqttConfig): MQTT 配置

**Returns**:
- `List<MqttClient>`: MQTT 客户端列表

**Throws**:
- `IllegalArgumentException`: count <= 0
- `ConnectionError`: 连接失败

**Example**:
```kotlin
val test = MultiConnectionTest()
val mqttConfig = MqttConfig(
    broker = "192.168.1.35",
    port = 1883,
    clientId = "test-client"
)

val clients = test.createConnections(10, mqttConfig)
println("Created ${clients.size} connections")
```

#### sendMessages(clients: List<MqttClient>, topic: String, count: Int, intervalMs: Long): Flow<MessageResult>

向多个连接发送消息。

**Parameters**:
- `clients` (List<MqttClient>): MQTT 客户端列表
- `topic` (String): 消息主题
- `count` (Int): 每个连接发送的消息数
- `intervalMs` (Long): 消息发送间隔（毫秒）

**Returns**:
- `Flow<MessageResult>`: 消息发送结果流

**Example**:
```kotlin
test.sendMessages(clients, "test/topic", 100, 100)
    .collect { result ->
        when (result) {
            is MessageResult.Success -> println("Sent: ${result.messageId}")
            is MessageResult.Error -> println("Error: ${result.error}")
        }
    }
```

## 数据契约

### TestConfig (JSON Schema)

```json
{
  "type": "object",
  "required": ["brokerHost", "brokerPort", "connectionCount"],
  "properties": {
    "brokerHost": {
      "type": "string",
      "pattern": "^[a-zA-Z0-9.-]+$"
    },
    "brokerPort": {
      "type": "integer",
      "minimum": 1,
      "maximum": 65535
    },
    "username": {
      "type": "string"
    },
    "password": {
      "type": "string"
    },
    "topicPrefix": {
      "type": "string",
      "default": "test/perf"
    },
    "connectionCount": {
      "type": "integer",
      "minimum": 1,
      "maximum": 100
    },
    "messagesPerConnection": {
      "type": "integer",
      "minimum": 0,
      "default": 100
    },
    "messageIntervalMs": {
      "type": "integer",
      "minimum": 0,
      "default": 100
    },
    "testDurationSeconds": {
      "type": "integer",
      "minimum": 1,
      "default": 60
    },
    "samplingIntervalMs": {
      "type": "integer",
      "minimum": 100,
      "default": 1000
    }
  }
}
```

### TestResult (JSON Schema)

```json
{
  "type": "object",
  "required": ["testId", "testConfig", "startTime", "endTime", "summary"],
  "properties": {
    "testId": {
      "type": "string",
      "format": "uuid"
    },
    "testConfig": {
      "$ref": "#/definitions/TestConfig"
    },
    "startTime": {
      "type": "integer",
      "minimum": 0
    },
    "endTime": {
      "type": "integer",
      "minimum": 0
    },
    "durationMs": {
      "type": "integer",
      "minimum": 0
    },
    "performanceDataPoints": {
      "type": "array",
      "items": {
        "$ref": "#/definitions/PerformanceDataPoint"
      }
    },
    "summary": {
      "$ref": "#/definitions/PerformanceSummary"
    },
    "connectionResults": {
      "type": "array",
      "items": {
        "$ref": "#/definitions/ConnectionResult"
      }
    }
  }
}
```

## 错误处理

### 错误代码

| Code | Description |
|------|-------------|
| `CONNECTION_FAILED` | 无法连接到 MQTT 服务器 |
| `AUTHENTICATION_FAILED` | 认证失败 |
| `INVALID_CONFIG` | 配置参数无效 |
| `TEST_TIMEOUT` | 测试超时 |
| `PERFORMANCE_MONITOR_ERROR` | 性能监控错误 |
| `MEMORY_ERROR` | 内存不足 |

### 异常处理

所有 API 方法应该：
1. 抛出明确的异常类型
2. 包含详细的错误消息
3. 记录错误日志
4. 提供恢复建议（如果可能）
