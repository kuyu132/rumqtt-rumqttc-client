# Feature Specification: RustJNI 技术集成

**Feature Branch**: `001-rustjni-integration`  
**Created**: 2026-02-06  
**Status**: Draft  
**Input**: User description: "使用rustjni技术"

## Clarifications

### Session 2026-02-06

- Q: 选择哪个 RustJNI 库？ → A: `jni-rs`（最常用的 Rust JNI 库，文档完善，社区活跃）
- Q: MQTT 协议版本支持范围？ → A: 同时支持 MQTT 3.1.1 和 MQTT 5.0（提供最大兼容性和功能）
- Q: 回调机制实现方式？ → A: 使用 JNI GlobalRef 持有回调对象，在客户端销毁时释放（更安全，避免悬空引用）
- Q: 错误处理策略？ → A: 使用 Result 类型返回错误码，严重错误（如 panic、连接失败）抛出 Java 异常
- Q: TLS/安全连接支持？ → A: 初始版本支持 TLS 连接（满足生产环境需求）

## User Scenarios & Testing *(mandatory)*

### User Story 1 - 使用 RustJNI 生成基础 JNI 绑定 (Priority: P1)

Android 开发者需要能够通过 RustJNI 库自动生成 JNI 绑定代码，将 Rust MQTT 客户端核心功能暴露给 Android 平台。开发者应该能够通过简单的 Rust 代码注解和配置，自动生成所需的 JNI 接口，而无需手动编写复杂的 JNI 代码。

**Why this priority**: 这是整个 Android SDK 的基础。没有 JNI 绑定层，Android 应用无法调用 Rust 实现的 MQTT 功能。RustJNI 提供了类型安全和自动代码生成，减少了手动编写 JNI 代码的错误风险。

**Independent Test**: 可以通过创建一个简单的 Rust 函数，使用 RustJNI 注解，编译生成 .so 库，并在 Android 测试应用中成功调用该函数来验证。这个测试不依赖于完整的 MQTT 功能，只需要验证 JNI 绑定机制正常工作。

**Acceptance Scenarios**:

1. **Given** 项目已配置 `jni-rs` 依赖和 Android NDK，**When** 开发者编写使用 `jni-rs` API 的 Rust 函数，**Then** 构建系统能够成功编译 JNI 绑定代码并生成 .so 库
2. **Given** 已编译的 .so 库已集成到 Android 项目，**When** Android 应用调用生成的 Java/Kotlin 方法，**Then** 调用能够成功传递到 Rust 层并返回结果
3. **Given** Rust 函数返回基本数据类型（如 String、i32），**When** Android 应用调用该函数，**Then** 返回值能够正确转换并在 Android 层使用

---

### User Story 2 - RustJNI 绑定支持 MQTT 连接管理 (Priority: P2)

Android 开发者需要能够通过 RustJNI 生成的绑定来创建和管理 MQTT 连接。这包括建立连接、断开连接、处理连接状态变化等功能。

**Why this priority**: MQTT 连接管理是客户端最核心的功能。在基础绑定（P1）完成后，连接管理是第一个需要实现的业务功能，其他功能（发布、订阅）都依赖于连接。

**Independent Test**: 可以通过创建一个 MQTT 客户端实例，调用连接方法连接到测试 MQTT 服务器，验证连接状态回调是否正确传递到 Android 层来测试。这个测试独立于发布/订阅功能。

**Acceptance Scenarios**:

1. **Given** Android 应用已初始化 MQTT 客户端，**When** 调用连接方法并提供服务器地址、凭据、协议版本（MQTT 3.1.1 或 5.0）和 TLS 配置，**Then** Rust 层能够成功建立对应版本和加密方式的 MQTT 连接，连接状态通过回调传递到 Android 层
2. **Given** Android 应用配置了 TLS 连接，**When** 调用连接方法并提供有效的 TLS 证书配置，**Then** Rust 层能够成功建立 TLS 加密的 MQTT 连接
3. **Given** MQTT 连接已建立，**When** 调用断开连接方法，**Then** Rust 层能够正确关闭连接，Android 层收到断开连接回调
4. **Given** 网络连接中断，**When** Rust 层检测到连接丢失，**Then** 连接状态变化能够通过回调通知 Android 层

---

### User Story 3 - RustJNI 绑定支持消息发布和订阅 (Priority: P3)
### User Story 3 - RustJNI 绑定支持消息发布和订阅 (Priority: P3)

### User Story 4 - Android 端压力测试功能 (Priority: P2)

Android 开发者需要能够测试 Android 客户端在高并发场景下的性能和稳定性。在当前的并发配置下，每个 client 订阅 100 个 topic，每个 topic 每隔 10ms 从 Android 发送一次数据给 server，并从服务端接受数据。测试 Android 客户端在高并发订阅和消息发送场景下的稳定性和性能，验证内存使用保持稳定，无内存泄漏。n
**Why this priority**: 压力测试是验证 Android SDK 性能和稳定性的关键测试场景。在高并发和消息发送频率下，需要确保客户端能够稳定运行，不出现内存泄漏、资源耗尽或崩溃。这对于生产环境部署至关重要。n
**Independent Test**: 可以通过创建一个测试配置，启动 100 个并发 MQTT 客户端实例，每个客户端订阅 100 个主题，然后以每 10ms 的间隔发送消息，持续 60 秒。测量内存使用、消息吞吐量、连接稳定性等性能指标。测试验证 Android 客户端在高负载下能够稳定运行并正确处理回调。n
**Acceptance Scenarios**:n
1. **Given** 测试配置参数（客户端数、主题数、消息间隔、持续时间），**When** 测试应用启动压力测试，**Then** Android 层创建 100 个并发 MQTT 客户端实例，每个实例独立管理连接n
2. **Given** 每个客户端需要订阅 100 个主题，**When** 客户端连接建立后，**Then** 每个客户端订阅其分配的 100 个主题（使用全局速率限制控制订阅速率）n
3. **Given** 每个客户端需要每 10ms 发送一次消息，**When** 订阅完成后，**Then** 每个客户端启动定时器，以 10ms 间隔向其订阅的主题发送消息n
4. **Given** 持续时间 60 秒，**When** 测试运行，**Then** 所有客户端持续发送和接收消息并记录性能指标（发送速率、接收速率、延迟）n
5. **Given** 需要记录详细的性能数据，**When** 每个客户端发送和接收消息时，**Then** 所有性能指标（延迟、吞吐量、错误率）都通过回调传递到 Android 测试框架进行聚合和分析n
6. **Given** 需要验证内存稳定性，**When** 测试过程中和结束后，**Then** 测试框架记录内存峰值、最终内存，并检测内存泄漏n
7. **Given** 需要测量端到端延迟，**When** 客户端发送消息到服务端并从服务端接收消息，**Then** 测量从 Android 发送到服务端的延迟和从服务端发送到 Android 的延迟，确保端到端延迟在合理范围内n

Android 开发者需要能够通过 RustJNI 生成的绑定来发布 MQTT 消息和订阅主题。这包括发布消息到指定主题、订阅主题接收消息、处理接收到的消息等功能。

**Why this priority**: 发布和订阅是 MQTT 的核心功能，但依赖于连接管理（P2）。这些功能可以在连接管理完成后独立实现和测试。

**Independent Test**: 可以通过建立连接后，发布一条测试消息到主题，然后订阅同一主题，验证是否能够接收到自己发布的消息来测试。这个测试可以独立验证发布和订阅功能。

**Acceptance Scenarios**:

1. **Given** MQTT 连接已建立，**When** Android 应用调用发布方法并提供主题和消息内容，**Then** Rust 层能够成功将消息发布到 MQTT 服务器
2. **Given** MQTT 连接已建立，**When** Android 应用调用订阅方法并提供主题，**Then** Rust 层能够成功订阅主题，接收到的消息通过回调传递到 Android 层
3. **Given** 已订阅的主题收到新消息，**When** Rust 层接收到消息，**Then** 消息内容、主题和 QoS 信息能够正确传递到 Android 层的回调函数

---

### Edge Cases

- 当 Rust 层发生 panic 时，`jni-rs` 绑定必须捕获 panic，将其转换为 Java 异常并抛出，确保 Android 层能够安全处理
- 当 Android 层传递空指针或无效参数时，RustJNI 绑定如何验证并返回错误？
- 当多个线程同时调用 JNI 方法时，RustJNI 如何保证线程安全？
- 当 Android 应用在回调执行过程中被销毁时，使用 JNI GlobalRef 确保回调对象在客户端生命周期内保持有效，客户端销毁时自动释放 GlobalRef，避免内存泄漏和悬空指针
- 当网络超时或连接失败时，这些严重错误必须通过抛出 Java 异常传递到 Android 层，包含详细的错误信息（错误类型、错误消息）
- **Android 端压力测试场景**：在当前的并发配置下，每个 client 订阅 100 个 topic，每个 topic 每隔 10ms 从 Android 发送一次数据给 server 并从服务端接受数据。测试 Android 客户端在高并发订阅和消息发送场景下的稳定性和性能，验证内存使用保持稳定，无内存泄漏

## Requirements *(mandatory)*

### Functional Requirements

- **FR-001**: 系统必须使用 `jni-rs` 库来实现 JNI 绑定代码，而不是手动编写 JNI 代码
- **FR-002**: `jni-rs` 绑定必须支持基本数据类型的自动转换（String、整数、布尔值等）
- **FR-003**: `jni-rs` 绑定必须支持 Rust 结构体到 Java/Kotlin 对象的映射
- **FR-004**: `jni-rs` 绑定必须正确处理内存管理，确保 Rust 分配的内存能够正确释放
- **FR-005**: `jni-rs` 绑定必须支持错误传播。常规错误通过 Result 类型返回错误码，严重错误（如 panic、连接失败、内存错误）必须抛出 Java 异常
- **FR-006**: `jni-rs` 绑定必须支持回调函数，允许 Rust 层异步通知 Android 层。回调对象必须使用 JNI GlobalRef 持有，在客户端销毁时正确释放，避免内存泄漏和悬空引用
- **FR-007**: `jni-rs` 绑定必须保证线程安全，支持从 Android 主线程和后台线程调用
- **FR-008**: 构建系统必须能够为所有支持的 Android 架构（arm64-v8a、armeabi-v7a、x86、x86_64）生成 .so 库
- **FR-009**: `jni-rs` 生成的绑定代码必须能够与现有的 rumqttc Rust 库集成
- **FR-010**: `jni-rs` 绑定必须支持 MQTT 客户端生命周期管理（创建、配置、销毁）
- **FR-011**: `jni-rs` 绑定必须同时支持 MQTT 3.1.1 和 MQTT 5.0 协议版本，允许开发者在连接时选择协议版本
- **FR-012**: `jni-rs` 绑定必须支持 TLS/SSL 安全连接，允许开发者配置 TLS 选项（证书验证、自定义 CA 等）

### Key Entities

- **MQTT 客户端实例**: 表示一个 MQTT 客户端连接，包含连接配置、状态和消息处理回调。在 Rust 层由 rumqttc 的 Client 结构表示，在 Android 层由 Java/Kotlin 对象表示
- **连接配置**: 包含服务器地址、端口、客户端 ID、用户名、密码、MQTT 协议版本（3.1.1 或 5.0）、TLS 配置（是否启用、证书选项）等连接参数。在 Rust 层和 Android 层之间通过 `jni-rs` 自动转换
- **消息**: 表示 MQTT 消息，包含主题、载荷、QoS 级别等属性。在 Rust 层由 rumqttc 的 Publish 结构表示，在 Android 层由 Java/Kotlin 对象表示
- **回调接口**: 定义 Android 层需要实现的接口，用于接收连接状态变化、消息到达等事件通知

## Success Criteria *(mandatory)*

### Measurable Outcomes

- **SC-001**: 开发者能够使用 `jni-rs` API 在 10 分钟内创建一个简单的 JNI 绑定函数，并在 Android 应用中成功调用
- **SC-002**: 生成的 JNI 绑定代码能够正确处理所有基本数据类型（String、i32、i64、bool、Vec<T>）的转换，转换成功率达到 100%
- **SC-003**: RustJNI 绑定在内存压力测试中（1000 次连续调用）不出现内存泄漏，内存使用保持稳定
- **SC-004**: 通过 RustJNI 绑定的 MQTT 连接建立延迟不超过 600ms（包含 JNI 调用开销），相比手动 JNI 实现性能损失不超过 10%
- **SC-005**: 生成的绑定代码编译错误率为 0%，所有支持的 Android 架构都能成功编译
- **SC-006**: 90% 的常见 MQTT 操作（连接、发布、订阅）可以通过 RustJNI 绑定实现，无需手动编写 JNI 代码
