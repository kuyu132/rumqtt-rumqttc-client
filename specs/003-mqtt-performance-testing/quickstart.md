# Quick Start: MQTT 性能测试套件

**Date**: 2026-02-07  
**Feature**: 003-mqtt-performance-testing

## 概述

MQTT 性能测试套件包括两部分：
1. **测试脚本**（Mac/Linux）：用于服务器端测试和自动化测试
2. **Android 测试应用**：用于客户端性能测试和资源监控

## 前置要求

### 测试脚本
- Python 3.8+
- pip
- MQTT 测试服务器运行中（002-mqtt-test-server）

### Android 测试应用
- Android Studio
- Android SDK (API 21+)
- 已连接的 Android 设备或模拟器
- Rumqtt Android SDK 已构建

## 快速开始

### 1. 安装测试脚本依赖

```bash
cd mqtt-performance-tests
pip install -r requirements.txt
```

### 2. 配置测试参数

编辑 `config/test_config.json`:

```json
{
  "brokerHost": "192.168.1.35",
  "brokerPort": 1883,
  "username": "testuser",
  "password": "testpass",
  "topicPrefix": "test/perf",
  "connectionCount": 10,
  "messagesPerConnection": 100,
  "messageIntervalMs": 100,
  "testDurationSeconds": 60,
  "samplingIntervalMs": 1000
}
```

### 3. 运行测试脚本

```bash
./scripts/run_tests.sh
```

或者直接使用 Python：

```bash
python scripts/mqtt_test_client.py --config config/test_config.json
```

### 4. 查看测试结果

测试结果保存在 `results/` 目录：
- `results/data/test_<timestamp>.json`: 原始测试数据
- `results/reports/test_<timestamp>.md`: Markdown 格式报告
- `results/reports/test_<timestamp>.json`: JSON 格式报告

### 5. 运行 Android 测试应用

#### 5.1 构建应用

```bash
cd rumqtt-android/examples/performance-test-app
./gradlew assembleDebug
```

#### 5.2 安装到设备

```bash
./gradlew installDebug
```

#### 5.3 启动应用

```bash
adb shell am start -n io.rumqtt.android.performance/.MainActivity
```

#### 5.4 配置并运行测试

1. 在应用中输入 MQTT Broker 地址和端口
2. 输入用户名和密码（如果需要）
3. 设置并发连接数（例如：10）
4. 设置每个连接发送的消息数（例如：100）
5. 点击"开始测试"按钮
6. 等待测试完成
7. 查看测试结果和性能图表

## 测试场景示例

### 场景 1: 单连接消息吞吐量测试

**目标**: 测试单个连接的消息发送和接收性能

**配置**:
- `connectionCount`: 1
- `messagesPerConnection`: 1000
- `messageIntervalMs`: 10
- `testDurationSeconds`: 30

**预期结果**:
- 消息吞吐量 > 50 消息/秒
- CPU 使用率 < 10%
- 内存使用 < 50MB

### 场景 2: 多连接并发测试

**目标**: 测试多个并发连接的性能

**配置**:
- `connectionCount`: 20
- `messagesPerConnection`: 100
- `messageIntervalMs`: 100
- `testDurationSeconds`: 60

**预期结果**:
- 所有连接成功建立
- 总消息吞吐量 > 1000 消息/秒
- CPU 使用率 < 30%
- 内存使用 < 200MB

### 场景 3: 长时间稳定性测试

**目标**: 测试长时间运行的稳定性

**配置**:
- `connectionCount`: 10
- `messagesPerConnection`: 0（持续发送）
- `messageIntervalMs`: 1000
- `testDurationSeconds`: 300（5分钟）

**预期结果**:
- 无连接断开
- 无内存泄漏（内存使用稳定）
- CPU 使用率稳定

## 命令行选项

### Python 测试脚本

```bash
python scripts/mqtt_test_client.py [OPTIONS]

Options:
  --config FILE         配置文件路径（默认: config/test_config.json）
  --broker HOST         MQTT Broker 地址
  --port PORT           MQTT Broker 端口
  --connections N       并发连接数
  --messages N          每个连接的消息数
  --duration SECONDS    测试持续时间（秒）
  --output DIR          结果输出目录（默认: results/）
  --format FORMAT       报告格式（json, markdown, csv，默认: json）
  --help                显示帮助信息
```

### Shell 测试脚本

```bash
./scripts/run_tests.sh [OPTIONS]

Options:
  -c, --config FILE     配置文件路径
  -o, --output DIR      结果输出目录
  -v, --verbose         详细输出
  -h, --help            显示帮助信息
```

## 性能指标说明

### CPU 使用率
- **单位**: 百分比（0-100%）
- **含义**: 应用进程的 CPU 使用率
- **采集方式**: 通过读取 `/proc/self/stat` 和 `/proc/stat` 计算

### 内存使用
- **单位**: MB（兆字节）
- **含义**: 应用进程的内存使用量（PSS - Proportional Set Size）
- **采集方式**: 通过 `ActivityManager.getProcessMemoryInfo()` 获取

### 消息吞吐量
- **单位**: 消息/秒
- **含义**: 每秒发送或接收的消息数量
- **计算方式**: 消息总数 / 测试持续时间

### 连接建立时间
- **单位**: 毫秒
- **含义**: 从发起连接到收到 CONNACK 的时间
- **采集方式**: 记录连接开始和完成的时间戳

## 故障排除

### 问题 1: 测试脚本无法连接到 MQTT 服务器

**可能原因**:
- MQTT 服务器未运行
- 网络连接问题
- 防火墙阻止连接

**解决方法**:
1. 检查 MQTT 服务器是否运行：`ps aux | grep mosquitto`
2. 检查服务器地址和端口是否正确
3. 检查网络连接：`ping <broker_host>`
4. 检查防火墙设置

### 问题 2: Android 应用无法获取性能数据

**可能原因**:
- 权限不足
- 设备不支持性能监控 API

**解决方法**:
1. 确保应用有必要的权限
2. 检查设备 Android 版本（需要 API 21+）
3. 查看 logcat 日志：`adb logcat | grep PerformanceMonitor`

### 问题 3: 多连接测试时应用崩溃

**可能原因**:
- 内存不足
- 连接数过多
- SDK 问题

**解决方法**:
1. 减少并发连接数
2. 检查设备可用内存
3. 查看崩溃日志：`adb logcat | grep -E "FATAL|AndroidRuntime"`

## 下一步

- 查看 [data-model.md](./data-model.md) 了解数据模型
- 查看 [contracts/](./contracts/) 了解 API 契约
- 运行更多测试场景，建立性能基准
