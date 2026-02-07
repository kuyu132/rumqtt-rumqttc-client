# Data Model: RustJNI 技术集成

**Date**: 2026-02-06  
**Feature**: RustJNI 技术集成

## 实体定义

### MqttClient (MQTT 客户端实例)

**描述**: 表示一个 MQTT 客户端连接，管理连接状态、配置和消息处理。

**Rust 层表示**:
```rust
struct MqttClientWrapper {
    client: Option<rumqttc::Client>,
    event_loop: Option<rumqttc::EventLoop>,
    config: MqttConfig,
    connection_callback: Option<GlobalRef>,
    message_callback: Option<GlobalRef>,
    java_vm: JavaVM,
}
```

**Android 层表示**:
```kotlin
class MqttClient {
    private val nativeHandle: Long  // Rust 对象指针
    
    fun connect(config: MqttConfig): Result<Unit, MqttError>
    fun disconnect(): Result<Unit, MqttError>
    fun publish(topic: String, payload: ByteArray, qos: Int): Result<Unit, MqttError>
    fun subscribe(topic: String, qos: Int): Result<Unit, MqttError>
    fun unsubscribe(topic: String): Result<Unit, MqttError>
}
```

**字段**:
- `nativeHandle` (Long): Rust 层对象指针，用于 JNI 调用
- `client`: rumqttc Client 实例（Rust 层）
- `event_loop`: rumqttc EventLoop 实例（Rust 层）
- `config`: 连接配置
- `callbacks`: 回调对象引用

**生命周期**:
1. **创建**: Android 层调用构造函数，Rust 层创建包装对象
2. **配置**: 设置连接参数和回调
3. **连接**: 建立 MQTT 连接
4. **使用**: 发布/订阅消息
5. **断开**: 关闭连接
6. **销毁**: 释放资源，删除 GlobalRef

**状态转换**:
- `DISCONNECTED` → `CONNECTING` → `CONNECTED` → `DISCONNECTED`
- `CONNECTED` → `DISCONNECTING` → `DISCONNECTED`
- `CONNECTING` → `ERROR` → `DISCONNECTED`
- `CONNECTED` → `ERROR` → `DISCONNECTED`

### MqttConfig (连接配置)

**描述**: 包含 MQTT 连接所需的所有配置参数。

**Rust 层表示**:
```rust
struct MqttConfig {
    broker: String,
    port: u16,
    client_id: String,
    username: Option<String>,
    password: Option<String>,
    protocol_version: ProtocolVersion,  // MQTT_3_1_1 或 MQTT_5
    tls_config: Option<TlsConfig>,
    keep_alive: u16,
    clean_session: bool,
}
```

**Android 层表示**:
```kotlin
data class MqttConfig(
    val broker: String,
    val port: Int = 1883,
    val clientId: String,
    val username: String? = null,
    val password: String? = null,
    val protocolVersion: ProtocolVersion = ProtocolVersion.MQTT_3_1_1,
    val tlsConfig: TlsConfig? = null,
    val keepAlive: Int = 60,
    val cleanSession: Boolean = true
)
```

**字段**:
- `broker` (String): MQTT 服务器地址
- `port` (Int): 服务器端口（1883 非 TLS，8883 TLS）
- `clientId` (String): 客户端标识符，必须唯一
- `username` (String?): 可选用户名
- `password` (String?): 可选密码
- `protocolVersion` (ProtocolVersion): MQTT 3.1.1 或 5.0
- `tlsConfig` (TlsConfig?): TLS 配置，null 表示不使用 TLS
- `keepAlive` (Int): 心跳间隔（秒）
- `cleanSession` (Boolean): 是否使用干净会话

**验证规则**:
- `broker` 不能为空
- `port` 必须在 1-65535 范围内
- `clientId` 不能为空，长度不超过 23 字符（MQTT 3.1.1）
- 如果提供 `username`，`password` 也应该提供（可选但推荐）

### TlsConfig (TLS 配置)

**描述**: TLS/SSL 连接配置。

**Rust 层表示**:
```rust
struct TlsConfig {
    ca_cert_path: Option<String>,
    ca_cert_data: Option<Vec<u8>>,
    client_cert_path: Option<String>,
    client_cert_data: Option<Vec<u8>>,
    client_key_path: Option<String>,
    client_key_data: Option<Vec<u8>>,
    server_name: Option<String>,  // SNI
    verify_hostname: bool,
}
```

**Android 层表示**:
```kotlin
data class TlsConfig(
    val caCertPath: String? = null,
    val caCertData: ByteArray? = null,
    val clientCertPath: String? = null,
    val clientCertData: ByteArray? = null,
    val clientKeyPath: String? = null,
    val clientKeyData: ByteArray? = null,
    val serverName: String? = null,
    val verifyHostname: Boolean = true
)
```

**字段**:
- `caCertPath` / `caCertData`: CA 证书（路径或内容）
- `clientCertPath` / `clientCertData`: 客户端证书（路径或内容）
- `clientKeyPath` / `clientKeyData`: 客户端私钥（路径或内容）
- `serverName`: 服务器名称（SNI）
- `verifyHostname`: 是否验证主机名

**验证规则**:
- 至少提供 CA 证书（路径或数据）
- 如果提供客户端证书，必须同时提供私钥
- 证书格式必须是 PEM 或 DER

### MqttMessage (MQTT 消息)

**描述**: 表示一条 MQTT 消息。

**Rust 层表示**:
```rust
// 使用 rumqttc::Publish
struct MqttMessage {
    topic: String,
    payload: Vec<u8>,
    qos: QoS,
    retain: bool,
    packet_id: Option<u16>,
}
```

**Android 层表示**:
```kotlin
data class MqttMessage(
    val topic: String,
    val payload: ByteArray,
    val qos: QoS = QoS.AT_MOST_ONCE,
    val retain: Boolean = false,
    val packetId: Int? = null
)
```

**字段**:
- `topic` (String): 消息主题
- `payload` (ByteArray): 消息载荷
- `qos` (QoS): 服务质量级别（0, 1, 2）
- `retain` (Boolean): 是否保留消息
- `packetId` (Int?): 数据包 ID（QoS > 0 时使用）

**验证规则**:
- `topic` 不能为空，符合 MQTT 主题规范
- `payload` 可以为空
- `qos` 必须在 0-2 范围内

### ProtocolVersion (协议版本)

**描述**: MQTT 协议版本枚举。

**值**:
- `MQTT_3_1_1`: MQTT 3.1.1 协议
- `MQTT_5`: MQTT 5.0 协议

### QoS (服务质量)

**描述**: MQTT 服务质量级别。

**值**:
- `AT_MOST_ONCE` (0): 最多一次
- `AT_LEAST_ONCE` (1): 至少一次
- `EXACTLY_ONCE` (2): 恰好一次

### ConnectionState (连接状态)

**描述**: MQTT 连接状态。

**值**:
- `DISCONNECTED`: 未连接
- `CONNECTING`: 连接中
- `CONNECTED`: 已连接
- `DISCONNECTING`: 断开中
- `ERROR`: 错误状态

### MqttError (错误类型)

**描述**: MQTT 操作错误。

**Rust 层表示**:
```rust
enum MqttError {
    InvalidConfig(String),
    ConnectionFailed(String),
    NetworkError(String),
    ProtocolError(String),
    Timeout,
    NotConnected,
    InvalidTopic(String),
    InvalidQoS,
    // ...
}
```

**Android 层表示**:
```kotlin
sealed class MqttError {
    data class InvalidConfig(val message: String) : MqttError()
    data class ConnectionFailed(val message: String) : MqttError()
    data class NetworkError(val message: String) : MqttError()
    data class ProtocolError(val message: String) : MqttError()
    object Timeout : MqttError()
    object NotConnected : MqttError()
    data class InvalidTopic(val message: String) : MqttError()
    object InvalidQoS : MqttError()
}
```

## 关系

- `MqttClient` **has one** `MqttConfig` (配置)
- `MqttConfig` **may have one** `TlsConfig` (可选 TLS 配置)
- `MqttClient` **publishes** `MqttMessage` (发布消息)
- `MqttClient` **receives** `MqttMessage` (接收消息)
- `MqttClient` **has state** `ConnectionState` (连接状态)

## 数据转换

### Rust → Android

- `String` → `String` (UTF-8 编码)
- `Vec<u8>` → `ByteArray`
- `i32` → `Int`
- `bool` → `Boolean`
- `Option<T>` → `T?` (Kotlin nullable)
- `rumqttc::Publish` → `MqttMessage`
- `rumqttc::QoS` → `QoS` (枚举映射)

### Android → Rust

- `String` → `String` (UTF-8 解码)
- `ByteArray` → `Vec<u8>`
- `Int` → `i32`
- `Boolean` → `bool`
- `T?` → `Option<T>`
- `MqttConfig` → `rumqttc::MqttOptions`
- `TlsConfig` → `rumqttc::Transport::Tls`

## 内存管理

- **Rust 对象**: 使用 `Box<>` 分配，通过 `nativeHandle` (Long) 传递给 Android
- **Java 对象引用**: 使用 `GlobalRef` 持有，在客户端销毁时释放
- **字符串**: JNI 字符串自动管理，但需要注意 UTF-8 编码/解码
- **字节数组**: 通过 JNI 直接访问，避免不必要的复制
