# Data Model: MQTT 性能测试套件

**Date**: 2026-02-07  
**Feature**: 003-mqtt-performance-testing

## Entities

### TestConfig (测试配置)

**描述**: 测试运行时的配置参数

**Fields**:
- `brokerHost` (String): MQTT Broker 地址
- `brokerPort` (Int): MQTT Broker 端口
- `username` (String?): 用户名（可选）
- `password` (String?): 密码（可选）
- `topicPrefix` (String): 主题前缀（用于区分不同测试）
- `connectionCount` (Int): 并发连接数
- `messagesPerConnection` (Int): 每个连接发送的消息数
- `messageIntervalMs` (Long): 消息发送间隔（毫秒）
- `testDurationSeconds` (Int): 测试持续时间（秒）
- `samplingIntervalMs` (Long): 性能数据采样间隔（毫秒）

**Validation Rules**:
- `brokerHost` 不能为空
- `brokerPort` 必须在 1-65535 范围内
- `connectionCount` 必须 > 0 且 <= 100
- `messagesPerConnection` 必须 >= 0
- `messageIntervalMs` 必须 >= 0
- `testDurationSeconds` 必须 > 0
- `samplingIntervalMs` 必须 >= 100（最小 100ms）

### PerformanceDataPoint (性能数据点)

**描述**: 单个时间点的性能指标快照

**Fields**:
- `timestamp` (Long): 时间戳（Unix 时间，毫秒）
- `cpuUsagePercent` (Float): CPU 使用率（百分比，0-100）
- `memoryUsageMB` (Long): 内存使用量（MB）
- `activeConnections` (Int): 活跃连接数
- `messagesSent` (Long): 已发送消息总数
- `messagesReceived` (Long): 已接收消息总数
- `messagesSentPerSecond` (Float): 消息发送速率（消息/秒）
- `messagesReceivedPerSecond` (Float): 消息接收速率（消息/秒）

**Relationships**:
- 属于 `TestResult`（多个数据点组成一个测试结果）

### TestResult (测试结果)

**描述**: 一次完整测试的结果

**Fields**:
- `testId` (String): 测试 ID（UUID）
- `testConfig` (TestConfig): 测试配置
- `startTime` (Long): 测试开始时间（Unix 时间，毫秒）
- `endTime` (Long): 测试结束时间（Unix 时间，毫秒）
- `durationMs` (Long): 测试持续时间（毫秒）
- `performanceDataPoints` (List<PerformanceDataPoint>): 性能数据点列表
- `summary` (PerformanceSummary): 性能摘要统计
- `connectionResults` (List<ConnectionResult>): 每个连接的结果

**Relationships**:
- 包含多个 `PerformanceDataPoint`
- 包含多个 `ConnectionResult`
- 包含一个 `PerformanceSummary`

### PerformanceSummary (性能摘要)

**描述**: 测试结果的统计摘要

**Fields**:
- `avgCpuUsagePercent` (Float): 平均 CPU 使用率
- `maxCpuUsagePercent` (Float): 峰值 CPU 使用率
- `avgMemoryUsageMB` (Long): 平均内存使用量
- `maxMemoryUsageMB` (Long): 峰值内存使用量
- `totalMessagesSent` (Long): 总发送消息数
- `totalMessagesReceived` (Long): 总接收消息数
- `avgMessagesPerSecond` (Float): 平均消息吞吐量（消息/秒）
- `peakMessagesPerSecond` (Float): 峰值消息吞吐量（消息/秒）
- `connectionSuccessCount` (Int): 成功连接数
- `connectionFailureCount` (Int): 失败连接数
- `avgConnectionTimeMs` (Long): 平均连接建立时间（毫秒）

### ConnectionResult (连接结果)

**描述**: 单个 MQTT 连接的结果

**Fields**:
- `connectionId` (String): 连接 ID
- `clientId` (String): MQTT 客户端 ID
- `connected` (Boolean): 是否成功连接
- `connectionTimeMs` (Long): 连接建立时间（毫秒）
- `messagesSent` (Int): 发送的消息数
- `messagesReceived` (Int): 接收的消息数
- `errors` (List<String>): 错误列表
- `disconnected` (Boolean): 是否已断开连接
- `disconnectTimeMs` (Long?): 断开连接时间（可选）

**Relationships**:
- 属于 `TestResult`（多个连接结果组成一个测试结果）

### TestReport (测试报告)

**描述**: 可导出的测试报告

**Fields**:
- `testResult` (TestResult): 测试结果
- `generatedAt` (Long): 报告生成时间
- `format` (ReportFormat): 报告格式（JSON, MARKDOWN, CSV）
- `content` (String): 报告内容（格式化的字符串）

**Enums**:
- `ReportFormat`: JSON, MARKDOWN, CSV

## State Transitions

### TestRunner State Machine

```
IDLE -> CONFIGURING -> RUNNING -> COLLECTING -> COMPLETED
  |         |            |            |            |
  |         |            |            |            v
  |         |            |            |        GENERATING_REPORT
  |         |            |            |            |
  |         |            |            |            v
  |         |            |            |        FINISHED
  |         |            |            |
  |         |            |            v
  |         |            |        ERROR
  |         |            |
  |         |            v
  |         |        ERROR
  |         |
  |         v
  |     ERROR
  |
  v
ERROR
```

**States**:
- `IDLE`: 初始状态，未开始测试
- `CONFIGURING`: 正在配置测试参数
- `RUNNING`: 测试正在运行
- `COLLECTING`: 正在收集性能数据
- `COMPLETED`: 测试完成，数据收集完成
- `GENERATING_REPORT`: 正在生成报告
- `FINISHED`: 测试完全结束
- `ERROR`: 错误状态

## Validation Rules

### TestConfig Validation
- 所有必需字段必须提供
- 数值字段必须在有效范围内
- 字符串字段不能为空（如果必需）

### PerformanceDataPoint Validation
- `timestamp` 必须 >= 0
- `cpuUsagePercent` 必须在 0-100 范围内
- `memoryUsageMB` 必须 >= 0
- `activeConnections` 必须 >= 0
- `messagesSent` 和 `messagesReceived` 必须 >= 0

### TestResult Validation
- `endTime` 必须 >= `startTime`
- `durationMs` 必须等于 `endTime - startTime`
- `performanceDataPoints` 必须按时间戳排序
- `summary` 必须与 `performanceDataPoints` 一致

## Data Flow

1. **测试配置** → `TestConfig` 对象
2. **测试执行** → 创建 `TestResult`，开始收集 `PerformanceDataPoint`
3. **性能监控** → 定期采样，创建 `PerformanceDataPoint` 并添加到 `TestResult`
4. **连接管理** → 为每个连接创建 `ConnectionResult`
5. **测试完成** → 计算 `PerformanceSummary`，生成 `TestReport`
