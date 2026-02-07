# Research: RustJNI 技术集成

**Date**: 2026-02-06  
**Feature**: RustJNI 技术集成  
**Purpose**: 研究技术选型和实现模式，解决实施中的关键技术问题

## 技术选型研究

### 1. jni-rs 库使用研究

**Decision**: 使用 `jni-rs` crate 版本 0.21+ 实现 JNI 绑定

**Rationale**:
- `jni-rs` 是 Rust 生态中最成熟和广泛使用的 JNI 绑定库
- 提供类型安全的 Java 对象操作 API
- 支持自动内存管理（GlobalRef, LocalRef）
- 活跃的社区支持和完善的文档
- 与 Android 开发工具链良好集成

**Alternatives considered**:
- `rustjni`: 较少使用，社区支持不足
- 手动编写 JNI 代码: 错误率高，维护成本大
- `jni-sys`: 底层绑定，需要更多手动工作

**Key Findings**:
- `jni-rs` 使用 `JNIEnv` 结构体作为主要接口
- 支持从 Rust 调用 Java 方法和访问 Java 对象
- 提供 `JavaVM` 用于跨线程 JNI 调用
- GlobalRef 用于持有 Java 对象引用，避免被 GC
- 需要正确处理 JNI 异常（通过 `ExceptionCheck`）

**Implementation Pattern**:
```rust
use jni::JNIEnv;
use jni::objects::{JClass, JString, JObject, GlobalRef};

#[no_mangle]
pub extern "system" fn Java_package_Class_method(
    env: JNIEnv,
    _class: JClass,
    // 参数...
) -> jni::sys::jobject {
    // 实现
}
```

### 2. rumqttc 库集成研究

**Decision**: 使用 `rumqttc` 0.25.1 作为 MQTT 客户端核心

**Rationale**:
- 项目已包含 rumqttc 库，无需额外集成
- 支持 MQTT 3.1.1 和 MQTT 5.0
- 支持 TLS/SSL 连接
- 异步 API 基于 tokio
- 内存安全，性能优秀

**Key Findings**:
- rumqttc 使用 `tokio` 异步运行时
- 客户端创建需要 `MqttOptions` 配置
- 连接管理通过 `Client` 和 `EventLoop` 分离
- 消息通过 `flume` channel 传递
- 支持同步和异步两种使用模式

**Integration Approach**:
- 在 Rust 层创建 rumqttc 客户端实例
- 使用 tokio runtime 处理异步操作
- 通过 JNI 暴露客户端控制接口
- 使用回调机制将事件传递到 Android 层

### 3. Android NDK 交叉编译研究

**Decision**: 使用 `cargo-ndk` 工具进行 Android 交叉编译

**Rationale**:
- `cargo-ndk` 是专门为 Android 交叉编译设计的工具
- 自动处理 NDK 路径和工具链配置
- 支持多架构并行编译
- 与 Cargo 构建系统良好集成

**Alternatives considered**:
- 手动配置交叉编译工具链: 复杂且容易出错
- `cross` crate: 主要用于 Linux 交叉编译，Android 支持有限

**Key Findings**:
- 需要 Android NDK r21+ 版本
- 目标架构: `aarch64-linux-android`, `armv7-linux-androideabi`, `i686-linux-android`, `x86_64-linux-android`
- 需要在 `Cargo.toml` 中配置 `[target.*.linker]`
- 使用 `build.rs` 脚本处理 JNI 头文件生成
- 编译后的 .so 库需要放在 `android/sdk/src/main/jniLibs/<arch>/` 目录

**Build Configuration**:
```toml
[target.aarch64-linux-android]
linker = "aarch64-linux-android-clang"

[dependencies]
jni = { version = "0.21", default-features = false }
rumqttc = { path = "../../rumqttc" }
tokio = { version = "1.36", features = ["rt", "macros"] }
```

### 4. JNI GlobalRef 回调模式研究

**Decision**: 使用 JNI GlobalRef 持有回调对象，在客户端销毁时释放

**Rationale**:
- GlobalRef 确保 Java 对象不会被 GC 回收
- 可以在不同线程间安全使用
- 生命周期明确，易于管理
- 符合 Android 开发最佳实践

**Alternatives considered**:
- LocalRef: 仅在当前 JNI 调用有效，不适合回调场景
- WeakGlobalRef: 可能被 GC，需要频繁检查有效性
- 每次查找对象: 性能开销大

**Key Findings**:
- GlobalRef 创建: `env.new_global_ref(object)`
- GlobalRef 释放: `env.delete_global_ref(global_ref)`
- 必须在客户端销毁时释放，避免内存泄漏
- 回调调用时需要使用 `attach_current_thread` 获取 JNIEnv
- 需要处理回调对象可能已被 GC 的情况（虽然 GlobalRef 防止了这种情况）

**Implementation Pattern**:
```rust
struct MqttClientWrapper {
    client: Client,
    connection_callback: Option<GlobalRef>,
    message_callback: Option<GlobalRef>,
    // ...
}

impl Drop for MqttClientWrapper {
    fn drop(&mut self) {
        // 释放所有 GlobalRef
    }
}
```

### 5. 错误处理模式研究

**Decision**: 常规错误通过 Result 返回错误码，严重错误（panic、连接失败）抛出 Java 异常

**Rationale**:
- Result 类型性能开销小，适合频繁调用的场景
- Java 异常符合 Android 开发习惯，适合严重错误
- 平衡性能和错误信息丰富度
- 符合 jni-rs 的错误处理模式

**Key Findings**:
- `jni-rs` 提供 `throw_new` 方法抛出 Java 异常
- Rust panic 需要通过 `catch_unwind` 捕获并转换为异常
- 错误码可以定义为枚举，映射到 Java 错误类
- 网络错误、连接失败等应作为异常抛出
- 参数验证错误可以通过 Result 返回

**Implementation Pattern**:
```rust
// 常规错误
pub fn connect(env: JNIEnv, config: JObject) -> Result<i32, ErrorCode> {
    // 返回错误码
}

// 严重错误
pub fn connect(env: JNIEnv, config: JObject) -> jni::errors::Result<()> {
    match inner_connect() {
        Ok(_) => Ok(()),
        Err(e) => {
            env.throw_new("java/lang/RuntimeException", &e.to_string())?;
            Ok(())
        }
    }
}
```

### 6. TLS/SSL 配置研究

**Decision**: 使用 rumqttc 的 TLS 支持，通过 JNI 传递证书配置

**Rationale**:
- rumqttc 已支持 TLS，无需额外实现
- 支持 rustls 和 native-tls 两种后端
- Android 可以通过 AssetManager 访问证书文件
- 支持自定义 CA 证书和客户端证书

**Key Findings**:
- rumqttc 使用 `MqttOptions` 的 `set_transport` 方法配置 TLS
- 需要将 Android 的证书文件路径传递给 Rust 层
- 或者将证书内容作为字节数组传递
- TLS 配置包括: CA 证书、客户端证书、客户端私钥、服务器名称验证

**Implementation Approach**:
- Android 层提供证书文件路径或内容
- Rust 层读取证书并配置 rumqttc
- 支持系统 CA 证书和自定义 CA 证书
- 错误处理: TLS 握手失败应抛出异常

### 7. 线程安全研究

**Decision**: 使用 `JavaVM::attach_current_thread` 在回调线程中获取 JNIEnv

**Rationale**:
- JNIEnv 不能跨线程使用
- JavaVM 可以跨线程使用
- 回调可能在不同线程执行（tokio worker threads）
- 需要为每个回调线程 attach JNI 环境

**Key Findings**:
- 保存 `JavaVM` 实例（通过 `env.get_java_vm()`）
- 在回调线程中调用 `java_vm.attach_current_thread()`
- 使用完毕后调用 `detach_current_thread()`（可选，JVM 会自动处理）
- 确保线程安全的数据结构（使用 `Arc<Mutex<>>` 等）

**Implementation Pattern**:
```rust
struct CallbackContext {
    java_vm: JavaVM,
    callback: GlobalRef,
}

fn invoke_callback(context: &CallbackContext) {
    let env = context.java_vm.attach_current_thread().unwrap();
    // 调用回调
}
```

## 实施建议

1. **分阶段实施**:
   - Phase 1: 基础 JNI 绑定和类型转换
   - Phase 2: MQTT 连接管理
   - Phase 3: 消息发布和订阅

2. **测试策略**:
   - 每个阶段都有独立的测试
   - Rust 层测试使用 mock JNI 环境
   - Android 层测试使用真实设备/模拟器

3. **性能优化**:
   - 减少 JNI 调用次数（批量操作）
   - 使用对象池减少对象创建
   - 优化字符串转换（避免不必要的 UTF-8 转换）

4. **错误处理**:
   - 定义清晰的错误码枚举
   - 创建自定义 Java 异常类
   - 提供详细的错误消息

## 参考资料

- jni-rs 文档: https://docs.rs/jni/
- rumqttc 文档: https://docs.rs/rumqttc/
- Android NDK 文档: https://developer.android.com/ndk
- cargo-ndk: https://github.com/bbqsrc/cargo-ndk
