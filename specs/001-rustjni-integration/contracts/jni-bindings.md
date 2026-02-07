# JNI Bindings API Contract

**Date**: 2026-02-06  
**Feature**: RustJNI 技术集成

## 概述

本文档定义了 Rust 层通过 JNI 暴露给 Android 层的函数签名。所有函数都遵循 JNI 命名约定：`Java_<package>_<Class>_<method>`。

## 包结构

**Java/Kotlin 包名**: `io.rumqtt.android`  
**JNI 包路径**: `io/rumqtt/android`

## 核心类: MqttClient

### 构造函数

```rust
#[no_mangle]
pub extern "system" fn Java_io_rumqtt_android_MqttClient_nativeCreate(
    env: JNIEnv,
    _class: JClass,
) -> jlong
```

**功能**: 创建 MqttClient 实例  
**返回**: Rust 对象指针（jlong）  
**错误**: 返回 0 表示创建失败

---

### 销毁

```rust
#[no_mangle]
pub extern "system" fn Java_io_rumqtt_android_MqttClient_nativeDestroy(
    env: JNIEnv,
    _class: JClass,
    handle: jlong,
) -> jint
```

**功能**: 销毁 MqttClient 实例并释放资源  
**参数**: `handle` - Rust 对象指针  
**返回**: 错误码（0 表示成功）  
**错误**: 返回非零错误码

---

### 连接

```rust
#[no_mangle]
pub extern "system" fn Java_io_rumqtt_android_MqttClient_nativeConnect(
    env: JNIEnv,
    _class: JClass,
    handle: jlong,
    config: jobject,  // MqttConfig Java 对象
    connection_callback: jobject,  // ConnectionCallback Java 对象
) -> jint
```

**功能**: 连接到 MQTT 服务器  
**参数**:
- `handle`: Rust 对象指针
- `config`: MqttConfig Java 对象
- `connection_callback`: ConnectionCallback Java 对象（使用 GlobalRef 持有）

**返回**: 错误码（0 表示成功，异步操作）  
**错误**: 返回非零错误码，严重错误抛出异常

---

### 断开连接

```rust
#[no_mangle]
pub extern "system" fn Java_io_rumqtt_android_MqttClient_nativeDisconnect(
    env: JNIEnv,
    _class: JClass,
    handle: jlong,
) -> jint
```

**功能**: 断开 MQTT 连接  
**参数**: `handle` - Rust 对象指针  
**返回**: 错误码（0 表示成功）  
**错误**: 返回非零错误码

---

### 发布消息

```rust
#[no_mangle]
pub extern "system" fn Java_io_rumqtt_android_MqttClient_nativePublish(
    env: JNIEnv,
    _class: JClass,
    handle: jlong,
    topic: jstring,
    payload: jbyteArray,
    qos: jint,
    retain: jboolean,
) -> jint
```

**功能**: 发布 MQTT 消息  
**参数**:
- `handle`: Rust 对象指针
- `topic`: 主题字符串
- `payload`: 消息载荷（字节数组）
- `qos`: QoS 级别（0, 1, 2）
- `retain`: 是否保留消息

**返回**: 错误码（0 表示成功）  
**错误**: 返回非零错误码，严重错误抛出异常

---

### 订阅主题

```rust
#[no_mangle]
pub extern "system" fn Java_io_rumqtt_android_MqttClient_nativeSubscribe(
    env: JNIEnv,
    _class: JClass,
    handle: jlong,
    topic: jstring,
    qos: jint,
    message_callback: jobject,  // MessageCallback Java 对象
) -> jint
```

**功能**: 订阅 MQTT 主题  
**参数**:
- `handle`: Rust 对象指针
- `topic`: 主题字符串
- `qos`: QoS 级别（0, 1, 2）
- `message_callback`: MessageCallback Java 对象（使用 GlobalRef 持有）

**返回**: 错误码（0 表示成功）  
**错误**: 返回非零错误码，严重错误抛出异常

---

### 取消订阅

```rust
#[no_mangle]
pub extern "system" fn Java_io_rumqtt_android_MqttClient_nativeUnsubscribe(
    env: JNIEnv,
    _class: JClass,
    handle: jlong,
    topic: jstring,
) -> jint
```

**功能**: 取消订阅 MQTT 主题  
**参数**:
- `handle`: Rust 对象指针
- `topic`: 主题字符串

**返回**: 错误码（0 表示成功）  
**错误**: 返回非零错误码

---

### 获取连接状态

```rust
#[no_mangle]
pub extern "system" fn Java_io_rumqtt_android_MqttClient_nativeGetConnectionState(
    env: JNIEnv,
    _class: JClass,
    handle: jlong,
) -> jint
```

**功能**: 获取当前连接状态  
**参数**: `handle` - Rust 对象指针  
**返回**: 连接状态枚举值（0=DISCONNECTED, 1=CONNECTING, 2=CONNECTED, 3=DISCONNECTING, 4=ERROR）

---

## 辅助类: MqttConfig

### 从 Java 对象读取配置

```rust
fn read_mqtt_config(env: &JNIEnv, config_obj: JObject) -> Result<MqttConfig, jni::errors::Error>
```

**功能**: 从 Java MqttConfig 对象读取配置  
**内部函数**: 不直接暴露给 JNI  
**返回**: MqttConfig Rust 结构体

---

## 回调接口

### ConnectionCallback

**Java/Kotlin 接口**:
```kotlin
interface ConnectionCallback {
    fun onConnected()
    fun onDisconnected()
    fun onError(error: MqttError)
}
```

**调用方式**: 通过 GlobalRef 持有，在 Rust 层事件循环中调用

---

### MessageCallback

**Java/Kotlin 接口**:
```kotlin
interface MessageCallback {
    fun onMessage(message: MqttMessage)
}
```

**调用方式**: 通过 GlobalRef 持有，在 Rust 层接收到消息时调用

---

## 错误码定义

| 错误码 | 含义 |
|--------|------|
| 0 | 成功 |
| 1 | 无效配置 |
| 2 | 连接失败 |
| 3 | 网络错误 |
| 4 | 协议错误 |
| 5 | 超时 |
| 6 | 未连接 |
| 7 | 无效主题 |
| 8 | 无效 QoS |
| 9 | TLS 错误 |
| 10 | 内存错误 |

## 异常处理

- **参数验证失败**: 返回错误码
- **严重错误**（panic、连接失败、内存错误）: 抛出 Java 异常
- **Rust panic**: 捕获并转换为 `RuntimeException`

## 线程安全

- 所有 JNI 函数都可以从任意线程调用
- 回调可能在不同线程执行（tokio worker threads）
- 使用 `JavaVM::attach_current_thread` 在回调线程中获取 JNIEnv

## 内存管理

- Rust 对象通过 `Box<>` 分配，指针作为 `jlong` 传递
- Java 对象引用使用 `GlobalRef` 持有
- 字符串和字节数组通过 JNI 直接访问，避免不必要的复制
- 所有 GlobalRef 在客户端销毁时释放
