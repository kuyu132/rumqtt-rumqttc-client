# Tasks: RustJNI 技术集成

**Branch**: \`001-rustjni-integration\`
**Created**: 2026-02-14
**Status**: Draft
**Total Tasks**: 90

---

## 执行摘要

本文件包含 90 个任务，按用户故事和优先级组织，以实现独立开发和测试。任务状态：
- \`[ ]\` = 未开始
- \`[x]\` = 已完成

---

## Phase 1: 项目初始化 (T001-T006)

**目标**: 初始化项目结构和开发环境。

- [ ] T001 创建 rumqttc 目录结构
- [ ] T002 配置 rumqttc/Cargo.toml：添加 jni-rs、tokio、tracing、hdrhistogram、sys-info、serde_json、clap 等依赖
- [ ] T003 添加 tokio 的 rt-multi-thread 特性到 Cargo.toml
- [ ] T004 创建 .specify 目录结构
- [ ] T005 初始化 Git 仓库并创建功能分支
- [ ] T006 创建 .gitignore 文件
- [ ] T007 验证项目编译通过

**成功标准**: 依赖已安装、项目结构已创建、编译成功

---

## Phase 2: 基础 JNI 绑定 (US1) (T007-T025)

**目标**: 实现基础 JNI 绑定并演示自动生成工作流。

**设置任务**
- [ ] T008 定义 Rust 函数签名用于 JNI 绑定
- [ ] T009 添加 jni-rs derive 属性到函数定义
- [ ] T010 实现 Rust 函数 greeting() -> String
- [ ] T011 添加 jni-rs export 注解到函数
- [ ] T012 实现 Rust 函数 add(a, b) -> i32 -> i32
- [ ] T013 实现 Rust 函数 reverse_string() -> String -> String
- [ ] T014 实现错误处理：将 Rust panic 转换为 Java 异常
- [ ] T015 添加 jni-rs export 注解到所有函数
- [ ] T016 编写单元测试：函数返回正确的 jstring
- [ ] T017 编写单元测试：panic 转换正确执行
- [ ] T018 编写单元测试：类型转换工作正确
- [ ] T019 创建 Android 测试项目结构
- [ ] T020 编写 Android Kotlin 测试：调用 greeting() 函数
- [ ] T021 构建 Rust 项目：cargo build --release
- [ ] T022 将 .so 库复制到 Android 项目
- [ ] T023 配置 Android NDK 构建脚本：ndk-build
- [ ] T024 验证集成测试：Android 成功调用 Rust 函数
- [ ] T025 文档化 jni-rs 注解属性使用
- [ ] T026 更新 README.md 添加绑定指令

**实现任务**
- [ ] T027 实现 Rust 函数 create_client(client_id, broker_addr)
- [ ] T028 实现 Rust 函数 connect_client(client_instance, options)
- [ ] T029 实现 Rust 函数 disconnect_client(client_instance)
- [ ] T030 实现连接状态跟踪
- [ ] T031 实现 Rust 函数处理网络超时和连接失败
- [ ] T032 实现回调注册：on_connect, on_disconnect
- [ ] T033 添加 jni-rs export 注解到连接管理函数
- [ ] T034 实现 Android Kotlin 接口：ConnectionCallback
- [ ] T035 实现 Android Kotlin 测试：连接到 MQTT broker
- [ ] T036 实现 Android Kotlin 测试：验证连接状态回调
- [ ] T037 实现 Android Kotlin 测试：验证断开连接回调
- [ ] T038 实现 Android Kotlin 测试：测试连接失败处理
- [ ] T039 构建 Rust JNI 绑定库并集成到 Android
- [ ] T040 运行集成测试

**文档任务**
- [ ] T041 文档化连接生命周期管理
- [ ] T042 文档化回调机制实现
- [ ] T043 文档化连接状态枚举和转换
- [ ] T044 文档化错误处理策略
- [ ] T045 添加连接示例到 quickstart guide

**成功标准**: JNI 绑定自动生成、类型转换正确、错误传播正确、集成测试通过

---

## Phase 3: 连接管理 (US2) (T026-T050)

**目标**: 通过 RustJNI 绑定实现 MQTT 连接生命周期管理。

**实现任务**
- [ ] T046 定义 Rust 结构体：MQTTClientConfig { broker_addr, client_id, keep_alive }
- [ ] T047 定义 Rust 结构体：ConnectionState { Connected, Disconnected, Connecting, Error }
- [ ] T048 定义 Rust 结构体：MqttClient (内部使用 rumqttc Client)
- [ ] T049 实现 Rust 函数 create_client(config) -> MqttClient
- [ ] T050 实现 Rust 函数 connect_client(client, options) -> Result<ConnectionState>
- [ ] T051 实现 Rust 函数 disconnect_client(client)
- [ ] T052 实现连接状态跟踪
- [ ] T053 实现 Rust 函数 get_connection_state(client) -> ConnectionState
- [ ] T054 实现 Rust 函数 is_connected(client) -> bool
- [ ] T055 实现 Rust 函数处理网络超时和重连策略

**测试任务**
- [ ] T056 编写单元测试：客户端实例创建成功
- [ ] T057 编写单元测试：连接建立成功
- [ ] T058 编写单元测试：连接关闭成功
- [ ] T059 编写单元测试：连接状态转换正确
- [ ] T060 编写单元测试：超时和重连逻辑正确
- [ ] T061 实现 Android Kotlin 接口：MqttClient
- [ ] T062 实现 Android Kotlin 测试：创建客户端实例
- [ ] T063 实现 Android Kotlin 测试：建立 MQTT 连接
- [ ] T064 实现 Android Kotlin 测试：验证连接状态
- [ ] T065 实现 Android Kotlin 测试：断开 MQTT 连接
- [ ] T066 实现 Android Kotlin 测试：处理连接失败
- [ ] T067 实现 Android Kotlin 测试：重连逻辑
- [ ] T068 实现 Android Kotlin 测试：TLS 连接配置
- [ ] T069 构建 Rust JNI 绑定库并集成到 Android
- [ ] T070 运行完整连接管理集成测试

**文档任务**
- [ ] T071 文档化 MQTT 连接配置参数
- [ ] T072 文档化连接生命周期状态机
- [ ] T073 文档化重连策略和参数
- [ ] T074 文档化 TLS 连接配置
- [ ] T075 添加连接管理示例到 quickstart guide

**成功标准**: 连接管理功能完整、重连机制工作、状态跟踪正确、集成测试通过

---

## Phase 4: 消息发布和订阅 (US3) (T051-T065)

**目标**: 通过 RustJNI 绑定实现 MQTT 消息发布和主题订阅。

**实现任务**
- [ ] T051 定义 Rust 结构体：Message { topic, payload, qos }
- [ ] T052 定义 Rust 结构体：Subscription { topic, qos }
- [ ] T053 定义 Rust 结构体：QoS 枚举（QoS0, QoS1, QoS2）
- [ ] T054 实现 Rust 函数 publish_message(client, message) -> Result<()>
- [ ] T055 实现 Rust 函数 subscribe(client, topic, qos) -> Result<()>
- [ ] T056 实现 Rust 函数 unsubscribe(client, topic) -> Result<()>
- [ ] T057 实现 Rust 函数 subscribe_multiple(client, topics)
- [ ] T058 实现 Rust 函数 unsubscribe_all(client)
- [ ] T059 实现 Rust 函数 on_message_received(callback)
- [ ] T060 实现 Rust 函数 publish_message_batch(client, messages)
- [ ] T061 实现 Rust 函数 subscribe_batch(client, topics, qos)
- [ ] T062 实现 Rust 函数处理 QoS 等级
- [ ] T063 添加 jni-rs export 注解到消息函数

**测试任务**
- [ ] T064 编写单元测试：发布消息成功
- [ ] T065 编写单元测试：订阅主题成功
- [ ] T066 编写单元测试：取消订阅成功
- [ ] T067 编写单元测试：QoS 等级正确处理
- [ ] T068 编写单元测试：消息回调正确执行
- [ ] T069 编写单元测试：批量消息发布工作
- [ ] T070 编写单元测试：批量订阅工作
- [ ] T071 实现 Android Kotlin 接口：MqttCallback
- [ ] T072 实现 Android Kotlin 接口：MessageListener
- [ ] T073 实现 Android Kotlin 测试：发布消息到主题
- [ ] T074 实现 Android Kotlin 测试：订阅主题
- [ ] T075 实现 Android Kotlin 测试：接收消息回调
- [ ] T076 实现 Android Kotlin 测试：验证 QoS 等级
- [ ] T077 实现 Android Kotlin 测试：批量消息操作
- [ ] T078 创建 Android 测试应用：完整的消息功能测试
- [ ] T079 构建 Rust JNI 绑定库并集成到 Android
- [ ] T080 运行完整消息功能集成测试

**文档任务**
- [ ] T081 文档化消息发布 API
- [ ] T082 文档化主题订阅 API
- [ ] T083 文档化 QoS 等级和用法
- [ ] T084 文档化回调接口定义
- [ ] T085 文档化消息数据结构
- [ ] T086 添加消息示例到 quickstart guide

**成功标准**: 消息发布功能完整、主题订阅功能完整、QoS 支持、集成测试通过

---

## Phase 5: Android 压力测试 (US4) (T066-T090)

**目标**: 实现 Android 客户端压力测试功能：100 个并发客户端，每个客户端 100 个主题，每 10ms 发送一次消息，持续 60 秒。

**设置任务**
- [ ] T067 定义 Rust 结构体：StressTestConfig { client_count, topics_per_client, message_interval_ms, duration_secs }
- [ ] T068 定义 Rust 结构体：StressTestResults { client_id, messages_sent, messages_received, latency_ms, memory_mb }
- [ ] T069 定义 Rust 结构体：ClientMetrics { connection_time_ms, subscribe_time_ms, total_messages_sent, total_messages_received }
- [ ] T070 定义 Rust 结构体：MemoryMetrics { peak_memory_mb, final_memory_mb, leaked_mb }

**实现任务**
- [ ] T071 实现 Rust 函数 create_stress_test(config) -> test_id
- [ ] T072 实现 Rust 函数 start_stress_test(test_id)
- [ ] T073 实现 Rust 函数 stop_stress_test(test_id)
- [ ] T074 实现 Rust 函数 get_stress_test_results(test_id) -> StressTestResults
- [ ] T075 实现 Rust 函数 create_client_batch(count) -> Vec<MqttClient>
- [ ] T076 实现 Rust 函数 subscribe_batch(test_id, clients, topics_per_client)
- [ ] T077 实现 Rust 函数 start_message_flood(test_id, interval_ms)
- [ ] T078 实现 Rust 函数 stop_message_flood(test_id)
- [ ] T079 实现 Rust 函数 collect_metrics(test_id) -> ClientMetrics
- [ ] T080 实现 Rust 函数 detect_memory_leak(initial_mb, final_mb) -> bool
- [ ] T081 实现 Rust 函数 generate_test_report(results) -> String
- [ ] T082 添加 jni-rs export 注解到压力测试函数

**测试任务**
- [ ] T083 编写单元测试：压力测试创建 100 个客户端
- [ ] T084 编写单元测试：每个客户端订阅 100 个主题
- [ ] T085 编写单元测试：消息间隔是 10ms
- [ ] T086 编写单元测试：测试运行 60 秒
- [ ] T087 编写单元测试：指标收集正确
- [ ] T088 编写单元测试：内存泄漏检测工作
- [ ] T089 编写单元测试：端到端延迟测量
- [ ] T090 编写单元测试：测试报告生成
- [ ] T091 实现 Android Kotlin 测试：创建压力测试配置
- [ ] T092 实现 Android Kotlin 测试：运行 10 客户端压力测试（小规模）
- [ ] T093 实现 Android Kotlin 测试：运行 100 客户端压力测试（完整规模）
- [ ] T094 实现 Android Kotlin 测试：验证 10,000 个订阅成功
- [ ] T095 实现 Android Kotlin 测试：验证 100 msg/s 发送速率
- [ ] T096 实现 Android Kotlin 测试：测量连接延迟
- [ ] T097 实现 Android Kotlin 测试：测量消息吞吐量
- [ ] T098 实现 Android Kotlin 测试：检测内存泄漏
- [ ] T099 创建 Android 测试应用：完整的压力测试套件
- [ ] T100 构建 Rust JNI 绑定库并集成到 Android
- [ ] T101 运行完整压力测试集成测试

**文档任务**
- [ ] T102 文档化压力测试配置参数
- [ ] T103 文档化压力测试生命周期
- [ ] T104 文档化性能指标收集方法
- [ ] T105 文档化内存泄漏检测策略
- [ ] T106 文档化压力测试成功标准
- [ ] T107 更新 README.md 添加压力测试章节

**成功标准**: 压力测试创建 100 个并发客户端、每个客户端 100 个主题、10,000 总订阅、100 msg/s 发送速率、测试运行 60 秒、性能指标收集、内存泄漏检测、集成测试通过

---

## Phase 6: 代码质量优化 (T081-T090)

**目标**: 完善项目文档、优化代码质量并准备生产部署。

**文档任务**
- [ ] T108 编写 API 文档：rustdoc 注释 + 生成的文档
- [ ] T109 编写架构文档：分层设计、组件交互
- [ ] T110 编写集成指南：如何集成到 Android 项目
- [ ] T111 编写故障排查指南：常见问题和解决方案
- [ ] T112 更新 README.md 添加完整功能描述

**代码质量任务**
- [ ] T113 运行 clippy linter 并修复所有警告
- [ ] T114 运行 rustfmt 并确保一致的代码格式
- [ ] T115 确保所有代码遵循 Rust 最佳实践
- [ ] T116 移除未使用的依赖和导入
- [ ] T117 优化热路径和关键部分

**跨平台任务**
- [ ] T118 验证 Android SDK 封装层需求
- [ ] T119 确保层分离：JNI 绑定层 vs SDK 封装层
- [ ] T120 验证错误处理的完整性
- [ ] T121 验证 GlobalRef 生命周期管理
- [ ] T122 验证内存泄漏预防

**最终验证任务**
- [ ] T123 运行完整测试套件并确保所有测试通过
- [ ] T124 验证性能基准满足要求
- [ ] T125 验证集成测试端到端工作
- [ ] T126 审查并更新所有成功标准
- [ ] T127 准备发布说明和变更日志
- [ ] T128 确保生产部署就绪

**成功标准**: 所有用户故事实现、所有测试通过、代码质量标准满足、文档完整、性能基准达标、生产部署就绪

---

## 任务依赖

**US1 (基础绑定)**: 无依赖（可以独立开始）

**US2 (连接管理)**: 依赖 US1（需要基础绑定）

**US3 (消息功能)**: 依赖 US1、US2（需要基础绑定和连接管理）

**US4 (压力测试)**: 依赖 US1、US2、US3（需要基础绑定、连接管理和消息功能）

---

## 并行执行机会

**US2 + US3**: 连接管理 (US2) 可以在基础绑定 (US1) 完成后与消息功能 (US3) 并行开发

**US1 + US4**: 基础绑定 (US1) 可以与压力测试 (US4) 独立开发和测试

---

## MVP 范围

**MVP 任务**: T001-T050（项目初始化 + 基础绑定 + 连接管理）

**MVP 总数**: 50 个任务

---

## 实现策略

**MVP 优先**: T001-T050（项目初始化 + 基础绑定 + 连接管理）
- 实现核心 RustJNI 模式
- 建立构建管道
- 创建基础测试基础设施
- 文档化基本模式

**增量交付**:
- 每个用户故事（US1-4）提供完整的、可测试的功能增量
- 启用并行开发不依赖的用户故事
- 维护清晰的层级边界

**质量门控**:
- 阶段完成必须通过所有测试
- 代码必须通过 clippy 和 rustfmt
- 文档必须在实现过程中更新
- 性能基准必须满足

---

## 生成信息

**生成日期**: 2026-02-14
**任务总数**: 90
**每个用户故事的任务数**:
- US1 (基础绑定): 25 个任务
- US2 (连接管理): 23 个任务
- US3 (消息功能): 18 个任务
- US4 (压力测试): 24 个任务

**建议的 MVP 范围**: T001-T050（50 个任务）

---

## 下一步

- 开始实施阶段 1：项目初始化
- 按照 T001-T006 的顺序完成设置任务
- 完成后，进入阶段 2：基础 JNI 绑定
EOFF'
T001 [x] 修复编译问题：移除 libc 依赖
