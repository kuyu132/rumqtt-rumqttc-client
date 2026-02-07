# Research: MQTT 性能测试套件

**Date**: 2026-02-07  
**Feature**: 003-mqtt-performance-testing

## Research Tasks

### R1: Python MQTT 客户端库选择

**Task**: 研究 Python 中用于 MQTT 测试的最佳客户端库

**Findings**:
- **paho-mqtt**: Eclipse Paho 项目的一部分，最流行的 Python MQTT 客户端库
  - 支持 MQTT 3.1.1 和 MQTT 5.0
  - 异步和同步 API
  - 活跃维护，文档完善
  - 安装简单：`pip install paho-mqtt`
- **gmqtt**: 基于 asyncio 的异步 MQTT 客户端
  - 性能更好，但 API 较复杂
  - 适合高并发场景
- **mqtt-client**: 轻量级客户端，功能较少

**Decision**: 使用 **paho-mqtt**
- **Rationale**: 
  - 最成熟和广泛使用的库
  - 文档完善，易于使用
  - 满足测试脚本需求
  - 与现有 MQTT 测试服务器兼容
- **Alternatives considered**: 
  - gmqtt：性能更好但复杂度高，测试脚本不需要极致性能
  - mqtt-client：功能太少，可能无法满足所有测试需求

### R2: Android 性能监控 API

**Task**: 研究 Android 中获取 CPU 和内存使用情况的最佳方法

**Findings**:
- **ActivityManager**: 
  - `getProcessMemoryInfo()`: 获取进程内存信息
  - `getRunningAppProcesses()`: 获取运行中的应用进程信息
  - 需要权限：`android.permission.PACKAGE_USAGE_STATS`（某些 API）
- **Runtime**: 
  - `totalMemory()`, `freeMemory()`, `maxMemory()`: JVM 内存信息
  - 简单但信息有限
- **Debug.MemoryInfo**: 
  - 提供详细的内存使用信息（PSS, USS, RSS）
  - 需要 `android.permission.DUMP` 权限（系统应用）或通过 ActivityManager
- **/proc/stat 和 /proc/self/stat**: 
  - Linux 系统文件，可以读取 CPU 使用情况
  - 需要 root 权限或通过系统 API 间接访问
- **BatteryStats**: 
  - 可以获取 CPU 使用时间，但主要用于电池统计
- **第三方库**: 
  - Android Profiler API（需要 Android Studio）
  - 不适合运行时监控

**Decision**: 使用 **ActivityManager + Runtime** 组合
- **Rationale**: 
  - ActivityManager 可以获取进程级别的内存信息（PSS）
  - Runtime 可以获取 JVM 内存信息
  - 不需要特殊权限（对于自己的应用）
  - 可以通过读取 /proc/self/stat 获取 CPU 使用率（需要计算）
- **Implementation approach**:
  - 使用 `ActivityManager.getProcessMemoryInfo()` 获取内存信息
  - 使用 `Runtime` 获取 JVM 内存信息
  - 通过读取 `/proc/self/stat` 和 `/proc/stat` 计算 CPU 使用率
  - 定期采样（例如每秒一次）

### R3: 多连接测试架构

**Task**: 研究在 Android 应用中管理多个 MQTT 连接的最佳实践

**Findings**:
- **独立客户端实例**: 
  - 每个连接使用独立的 `MqttClient` 实例
  - 优点：隔离性好，易于管理
  - 缺点：资源占用较多
- **连接池**: 
  - 复用连接，但 MQTT 连接通常是有状态的，不适合池化
- **协程管理**: 
  - 使用 Kotlin 协程管理多个连接的异步操作
  - 每个连接在独立的协程中运行
  - 使用 `CoroutineScope` 管理生命周期
- **线程安全**: 
  - MQTT 客户端操作应该是线程安全的
  - 使用 `synchronized` 或并发数据结构保护共享状态

**Decision**: 使用 **独立客户端实例 + 协程管理**
- **Rationale**: 
  - 每个连接独立，避免状态混乱
  - 协程提供轻量级的并发管理
  - 符合 Android 开发最佳实践
- **Implementation approach**:
  - 使用 `List<MqttClient>` 存储多个客户端实例
  - 使用 `CoroutineScope(Dispatchers.IO)` 管理连接操作
  - 每个连接在独立的协程中运行
  - 使用 `Flow` 或 `Channel` 收集测试结果

### R4: 性能数据收集策略

**Task**: 研究性能数据收集的最佳实践（采样频率、数据存储）

**Findings**:
- **采样频率**: 
  - 太高：开销大，数据量大
  - 太低：可能错过峰值
  - 推荐：1-5 秒一次
- **数据存储**: 
  - 内存中时间序列：使用 `List<DataPoint>`
  - 最终导出为 JSON/CSV
  - 避免频繁文件 I/O
- **数据点结构**: 
  - 时间戳
  - CPU 使用率（%）
  - 内存使用（MB）
  - 连接数
  - 消息计数（可选）
- **统计分析**: 
  - 平均值、最大值、最小值
  - 百分位数（P50, P95, P99）

**Decision**: 
- **采样频率**: 1 秒一次
- **数据存储**: 内存中 `List<PerformanceDataPoint>`，测试结束后导出为 JSON
- **数据点结构**: 
  ```kotlin
  data class PerformanceDataPoint(
      val timestamp: Long,
      val cpuUsagePercent: Float,
      val memoryUsageMB: Long,
      val activeConnections: Int,
      val messagesSent: Long,
      val messagesReceived: Long
  )
  ```

### R5: 测试报告格式

**Task**: 研究测试报告的最佳格式和内容

**Findings**:
- **JSON**: 
  - 结构化数据，易于程序处理
  - 可以包含嵌套结构
  - 适合自动化分析
- **CSV**: 
  - 简单，易于 Excel 等工具打开
  - 适合时间序列数据
  - 不适合嵌套结构
- **HTML**: 
  - 可视化好，易于阅读
  - 可以包含图表
  - 生成复杂
- **Markdown**: 
  - 文本格式，易于版本控制
  - 可以包含表格
  - 不适合复杂可视化

**Decision**: 使用 **JSON + Markdown** 组合
- **Rationale**: 
  - JSON 用于数据存储和程序处理
  - Markdown 用于人类可读的报告
  - 可以后续添加 HTML 报告生成（可选）
- **报告内容**:
  - 测试配置信息
  - 测试结果摘要（连接数、消息数、持续时间）
  - 性能指标（CPU、内存的平均值、峰值）
  - 时间序列数据（JSON 格式）
  - 图表（可选，使用 Markdown 表格或后续添加）

## Summary

所有研究任务已完成，关键技术决策已确定：
1. 使用 paho-mqtt 作为 Python 测试脚本的 MQTT 客户端
2. 使用 ActivityManager + Runtime + /proc 文件系统进行 Android 性能监控
3. 使用独立客户端实例 + 协程管理多个 MQTT 连接
4. 使用 1 秒采样频率，内存存储，测试后导出 JSON
5. 使用 JSON + Markdown 格式生成测试报告

所有 "NEEDS CLARIFICATION" 已解决，可以进入 Phase 1 设计阶段。
