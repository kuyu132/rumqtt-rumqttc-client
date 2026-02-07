# Rumqtt Android SDK 示例应用

这是一个完整的 Android 示例应用，演示如何使用 Rumqtt Android SDK 进行 MQTT 连接、消息发布和订阅。

## 功能特性

- ✅ MQTT 连接管理（连接/断开）
- ✅ 消息发布到指定主题
- ✅ 订阅主题并接收消息
- ✅ 实时连接状态显示
- ✅ 日志输出

## 快速开始

### 前置要求

1. Android Studio Arctic Fox 或更高版本
2. Android SDK API 21+
3. 已构建的 Rumqtt Android SDK（包含 .so 文件）

### 运行步骤

1. **确保 SDK 已构建**
   ```bash
   cd ../../rust
   # 构建所有架构的 .so 文件（如果尚未构建）
   export NDK_HOME=/path/to/your/ndk
   for target in aarch64-linux-android armv7-linux-androideabi x86_64-linux-android i686-linux-android; do
     cargo ndk --target $target --platform 21 build --release
   done
   ```

2. **复制 .so 文件到 SDK**
   ```bash
   # .so 文件应该已经在 android/sdk/src/main/jniLibs/ 目录中
   ```

3. **打开项目**
   - 使用 Android Studio 打开 `examples/android-app/` 目录

4. **运行应用**
   - 连接 Android 设备或启动模拟器
   - 点击 Run 按钮

## 使用说明

1. **配置连接**
   - 输入 MQTT Broker 地址（例如：`test.mosquitto.org`）
   - 输入端口（例如：`1883`）
   - 输入客户端 ID（例如：`android-example-001`）

2. **连接**
   - 点击"连接"按钮
   - 等待连接成功（状态显示"已连接"）

3. **发布消息**
   - 输入主题（例如：`test/topic`）
   - 输入消息内容（例如：`Hello MQTT`）
   - 点击"发布"按钮

4. **订阅主题**
   - 输入要订阅的主题（例如：`test/topic`）
   - 点击"订阅"按钮
   - 当有消息发布到该主题时，会在日志中显示

5. **断开连接**
   - 点击"断开"按钮

## 代码示例

### 创建客户端

```kotlin
val client = MqttClient()
```

### 连接配置

```kotlin
val config = MqttConfig(
    broker = "test.mosquitto.org",
    port = 1883,
    clientId = "android-example-001",
    protocolVersion = ProtocolVersion.MQTT_3_1_1
)
```

### 连接回调

```kotlin
val callback = object : ConnectionCallback {
    override fun onConnected() {
        // 连接成功
    }
    
    override fun onDisconnected() {
        // 连接断开
    }
    
    override fun onError(error: MqttError) {
        // 连接错误
    }
}
```

### 发布消息

```kotlin
client.publish("test/topic", "Hello MQTT".toByteArray(), QoS.AT_LEAST_ONCE)
```

### 订阅主题

```kotlin
val messageCallback = object : MessageCallback {
    override fun onMessage(message: MqttMessage) {
        val payload = String(message.payload)
        // 处理接收到的消息
    }
}
client.subscribe("test/topic", QoS.AT_LEAST_ONCE, messageCallback)
```

## 项目结构

```
android-app/
├── app/
│   ├── src/main/
│   │   ├── java/io/rumqtt/android/example/
│   │   │   └── MainActivity.kt      # 主 Activity
│   │   ├── res/
│   │   │   ├── layout/
│   │   │   │   └── activity_main.xml
│   │   │   └── values/
│   │   │       └── strings.xml
│   │   └── AndroidManifest.xml
│   └── build.gradle.kts
├── build.gradle.kts
├── settings.gradle.kts
└── gradle.properties
```

## 注意事项

- 确保应用有网络权限（已在 AndroidManifest.xml 中声明）
- 示例使用公共 MQTT Broker `test.mosquitto.org`，仅用于测试
- 生产环境请使用自己的 MQTT Broker 并配置 TLS

## 故障排除

### 应用崩溃：无法加载库

- 确保 .so 文件已正确复制到 `android/sdk/src/main/jniLibs/` 目录
- 检查设备架构是否匹配（arm64-v8a, armeabi-v7a, x86, x86_64）

### 连接失败

- 检查网络连接
- 验证 Broker 地址和端口是否正确
- 检查防火墙设置

### 消息未收到

- 确保已成功订阅主题
- 验证发布和订阅的主题名称完全一致
- 检查 QoS 级别设置
