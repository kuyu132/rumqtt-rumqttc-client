# Rumqtt Android SDK

Android MQTT 客户端 SDK，底层使用 Rust 实现，通过 JNI 暴露给 Android 应用。

## 项目结构

```
rumqtt-android/
├── rust/              # Rust JNI 绑定层
├── android/           # Android SDK 层
├── tests/             # 测试
└── examples/          # 示例应用
```

## 当前进度

### ✅ Phase 1: Setup - 完成
- 项目结构已创建
- Rust crate 已初始化
- Android 项目已初始化
- 构建配置已设置

### ✅ Phase 2: Foundational - 完成
- 错误处理模块已创建
- 回调管理模块已创建
- JNI 绑定模块结构已创建
- lib.rs 入口点已创建

### ✅ Phase 3: User Story 1 (MVP) - 完成
- 基础 JNI 绑定已实现
- 基本数据类型转换已实现
- 测试函数已实现（String 和 i32）
- Android MqttClient 类已创建

### ✅ Phase 4: User Story 2 - 完成
- MQTT 连接管理功能已实现
- 连接、断开连接、状态查询已实现
- 连接状态回调已实现
- TLS 配置支持已实现

### ✅ Phase 5: User Story 3 - 完成
- 消息发布和订阅功能已实现
- 消息接收和回调处理已实现
- QoS 支持已实现

## 构建说明

### 前置要求

1. Rust 1.64.0+
2. Android NDK r21+
3. cargo-ndk: `cargo install cargo-ndk`
4. Android SDK 和 Gradle

### 构建 Rust 库

设置 NDK 路径（根据你的 NDK 安装位置）：
```bash
export NDK_HOME=/path/to/your/ndk
```

构建所有 Android 架构：
```bash
cd rust
cargo ndk --target aarch64-linux-android --platform 21 build --release
cargo ndk --target armv7-linux-androideabi --platform 21 build --release
cargo ndk --target x86_64-linux-android --platform 21 build --release
cargo ndk --target i686-linux-android --platform 21 build --release
```

或者使用循环构建所有架构：
```bash
for target in aarch64-linux-android armv7-linux-androideabi x86_64-linux-android i686-linux-android; do
  cargo ndk --target $target --platform 21 build --release
done
```

生成的 .so 库位于 `target/<arch>/release/librumqtt_android.so`

**编译测试结果**（2026-02-06）：
- ✅ aarch64-linux-android: 4.2M
- ✅ armv7-linux-androideabi: 2.6M
- ✅ x86_64-linux-android: 5.3M
- ✅ i686-linux-android: 4.0M

所有架构编译成功，.so 文件已生成。

### 复制 .so 库到 Android 项目

```bash
# 为每个架构复制库文件
cp target/aarch64-linux-android/release/librumqtt_android.so \
   ../android/sdk/src/main/jniLibs/arm64-v8a/
cp target/armv7-linux-androideabi/release/librumqtt_android.so \
   ../android/sdk/src/main/jniLibs/armeabi-v7a/
cp target/i686-linux-android/release/librumqtt_android.so \
   ../android/sdk/src/main/jniLibs/x86/
cp target/x86_64-linux-android/release/librumqtt_android.so \
   ../android/sdk/src/main/jniLibs/x86_64/
```

**注意**: .so 文件已自动复制到 `android/sdk/src/main/jniLibs/` 目录，可以直接使用。

### 构建 Android SDK

```bash
cd android
./gradlew :sdk:assembleRelease
```

### 运行示例应用

示例应用位于 `examples/android-app/` 目录：

```bash
cd examples/android-app
./gradlew :app:installDebug
```

或者使用 Android Studio 打开 `examples/android-app/` 目录并运行。

示例应用功能：
- 连接到 MQTT Broker
- 发布消息到指定主题
- 订阅主题并接收消息
- 实时显示连接状态和日志

## 使用示例

### 基础使用

```kotlin
import io.rumqtt.android.*
import io.rumqtt.android.callbacks.*

val client = MqttClient()

// 创建连接配置
val config = MqttConfig(
    broker = "test.mosquitto.org",
    port = 1883,
    clientId = "android-client-001",
    protocolVersion = ProtocolVersion.MQTT_3_1_1
)

// 创建连接回调
val connectionCallback = object : ConnectionCallback {
    override fun onConnected() {
        println("Connected!")
    }
    
    override fun onDisconnected() {
        println("Disconnected!")
    }
    
    override fun onError(error: MqttError) {
        println("Error: $error")
    }
}

// 连接
val result = client.connect(config, connectionCallback)
if (result == 0) {
    println("Connection initiated")
}

// 发布消息
client.publish("test/topic", "Hello MQTT".toByteArray(), QoS.AT_LEAST_ONCE)

// 订阅主题
val messageCallback = object : MessageCallback {
    override fun onMessage(message: MqttMessage) {
        println("Received: ${String(message.payload)}")
    }
}
client.subscribe("test/topic", QoS.AT_LEAST_ONCE, messageCallback)

// 清理
client.destroy()
```

## 示例应用

完整的示例应用位于 `examples/android-app/` 目录，包含：

- **MainActivity**: 演示连接、发布、订阅的完整流程
- **UI 界面**: 提供 Broker 配置、主题、消息输入和日志显示
- **回调处理**: 展示如何使用 ConnectionCallback 和 MessageCallback

### 快速开始示例应用

1. 确保已构建并复制了 .so 文件（见上方构建说明）
2. 使用 Android Studio 打开 `examples/android-app/` 目录
3. 连接 Android 设备或启动模拟器
4. 运行应用，输入 MQTT Broker 地址（如 `test.mosquitto.org`）和端口（如 `1883`）
5. 点击"连接"按钮
6. 输入主题和消息，测试发布和订阅功能

## 下一步

1. ✅ 实现 MQTT 连接管理（User Story 2）- 已完成
2. ✅ 实现消息发布和订阅（User Story 3）- 已完成
3. ✅ 创建示例 Android 应用 - 已完成
4. ⏳ 完善 TLS 配置实现
5. ⏳ 添加单元测试和集成测试
6. ⏳ 性能优化和文档完善
7. ⏳ 添加错误处理和参数验证
8. ⏳ 优化库大小（LTO、符号剥离）
