# Quickstart Guide: RustJNI 技术集成

**Date**: 2026-02-06  
**Feature**: RustJNI 技术集成

## 概述

本指南帮助开发者快速开始使用 RustJNI 集成的 Android MQTT SDK。

## 前置要求

### Rust 环境

1. 安装 Rust 1.64.0 或更高版本:
   ```bash
   curl --proto '=https' --tlsv1.2 -sSf https://sh.rustup.rs | sh
   ```

2. 安装 Android 交叉编译目标:
   ```bash
   rustup target add aarch64-linux-android
   rustup target add armv7-linux-androideabi
   rustup target add i686-linux-android
   rustup target add x86_64-linux-android
   ```

3. 安装 cargo-ndk:
   ```bash
   cargo install cargo-ndk
   ```

### Android 环境

1. 安装 Android Studio
2. 安装 Android NDK (r21+)
3. 配置 `ANDROID_NDK_HOME` 环境变量

## 项目结构

```
rumqtt-android/
├── rust/              # Rust JNI 绑定层
├── android/           # Android SDK 层
├── tests/             # 测试
└── examples/          # 示例应用
```

## 构建步骤

### 1. 构建 Rust 库

```bash
cd rust
cargo ndk -t arm64-v8a -t armeabi-v7a -t x86 -t x86_64 build --release
```

生成的 .so 库位于: `target/<arch>/release/librumqtt_android.so`

### 2. 复制 .so 库到 Android 项目

```bash
# 为每个架构复制库文件
cp target/aarch64-linux-android/release/librumqtt_android.so \
   android/sdk/src/main/jniLibs/arm64-v8a/
cp target/armv7-linux-androideabi/release/librumqtt_android.so \
   android/sdk/src/main/jniLibs/armeabi-v7a/
cp target/i686-linux-android/release/librumqtt_android.so \
   android/sdk/src/main/jniLibs/x86/
cp target/x86_64-linux-android/release/librumqtt_android.so \
   android/sdk/src/main/jniLibs/x86_64/
```

### 3. 构建 Android SDK

```bash
cd android
./gradlew :sdk:assembleRelease
```

## 使用示例

### Kotlin 示例

```kotlin
import io.rumqtt.android.MqttClient
import io.rumqtt.android.MqttConfig
import io.rumqtt.android.ProtocolVersion
import io.rumqtt.android.QoS

// 1. 创建客户端
val client = MqttClient()

// 2. 配置连接参数
val config = MqttConfig(
    broker = "mqtt.example.com",
    port = 1883,
    clientId = "android-client-001",
    protocolVersion = ProtocolVersion.MQTT_3_1_1
)

// 3. 设置连接回调
val connectionCallback = object : ConnectionCallback {
    override fun onConnected() {
        println("Connected to MQTT broker")
    }
    
    override fun onDisconnected() {
        println("Disconnected from MQTT broker")
    }
    
    override fun onError(error: MqttError) {
        println("Connection error: $error")
    }
}

// 4. 连接
client.connect(config, connectionCallback)

// 5. 设置消息回调并订阅
val messageCallback = object : MessageCallback {
    override fun onMessage(message: MqttMessage) {
        println("Received message on ${message.topic}: ${message.payload.decodeToString()}")
    }
}

client.subscribe("test/topic", QoS.AT_LEAST_ONCE, messageCallback)

// 6. 发布消息
client.publish(
    topic = "test/topic",
    payload = "Hello MQTT".toByteArray(),
    qos = QoS.AT_LEAST_ONCE
)

// 7. 断开连接
client.disconnect()

// 8. 释放资源
client.destroy()
```

### TLS 连接示例

```kotlin
import io.rumqtt.android.TlsConfig

val tlsConfig = TlsConfig(
    caCertPath = "assets/ca-cert.pem",
    verifyHostname = true
)

val config = MqttConfig(
    broker = "mqtt.example.com",
    port = 8883,  // TLS 端口
    clientId = "android-client-001",
    tlsConfig = tlsConfig
)

client.connect(config, connectionCallback)
```

## 测试

### Rust 层测试

```bash
cd rust
cargo test
```

### Android 单元测试

```bash
cd android
./gradlew :sdk:test
```

### Android 集成测试

```bash
cd android
./gradlew :sdk:connectedAndroidTest
```

## 常见问题

### Q: 如何调试 JNI 调用？

A: 使用 `adb logcat` 查看日志，Rust 层使用 `log` crate 输出日志。

### Q: 如何处理回调中的线程问题？

A: SDK 内部处理了线程安全，回调会在适当的线程执行。如果需要更新 UI，使用 `Handler` 或 `runOnUiThread`。

### Q: 如何配置自定义 CA 证书？

A: 将证书文件放在 `assets/` 目录，在 `TlsConfig` 中指定路径。

### Q: 支持哪些 MQTT 功能？

A: 初始版本支持:
- MQTT 3.1.1 和 5.0 协议
- TLS/SSL 连接
- QoS 0, 1, 2
- 消息发布和订阅
- 连接状态回调

## 下一步

- 查看 [API 文档](../contracts/jni-bindings.md)
- 查看 [数据模型](../data-model.md)
- 运行示例应用
