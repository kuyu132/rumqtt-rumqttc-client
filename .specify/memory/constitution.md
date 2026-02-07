<!--
同步影响报告：
版本变更：1.0.0 → 1.0.1（语言本地化）
修改的原则：无（仅语言翻译）
新增章节：无
移除章节：无
需要更新的模板：
  ✅ plan-template.md（Constitution Check 部分与原则保持一致）
  ✅ spec-template.md（无需更改 - 原则不影响规范结构）
  ✅ tasks-template.md（无需更改 - 原则不影响任务结构）
后续待办事项：无
-->

# Rumqtt Android SDK 项目章程

## 核心原则

### I. Rust 优先的核心实现
MQTT 客户端核心必须使用现有的 `rumqttc` 库在 Rust 中实现。所有 MQTT 协议逻辑、连接管理和消息处理必须保持在 Rust 中。Rust 核心必须是自包含的、可独立测试的，并且文档完善。理由：Rust 提供内存安全性、性能和跨平台能力，这些对于可靠的 MQTT 客户端至关重要。

### II. Android FFI/JNI 层
Rust 核心必须使用 `#[no_mangle]` extern 函数暴露 C 兼容的 FFI 接口。Android 集成必须使用 JNI（Java Native Interface）在 Java/Kotlin 和 Rust FFI 层之间建立桥梁。FFI 层必须处理所有内存管理、错误传播和线程安全问题。理由：JNI 是从 Android 应用程序调用原生代码的标准机制，确保与 Android 运行时的兼容性。

### III. 交叉编译要求
Rust 代码必须编译为所有支持的 Android 架构的 Android 兼容原生库（.so 文件）：`aarch64-linux-android`、`armv7-linux-androideabi`、`i686-linux-android`、`x86_64-linux-android`。构建配置必须使用 `cargo-ndk` 或等效工具。理由：Android 设备运行在多种 CPU 架构上；支持所有主要架构可确保广泛的设备兼容性。

### IV. Android SDK 封装层
Android SDK 必须提供高级 Java/Kotlin API，抽象掉 JNI 复杂性。SDK 必须遵循 Android 开发最佳实践：使用 Kotlin 作为主要语言，提供 Java 互操作性，支持协程进行异步操作，并与 Android 生命周期集成。SDK 不得向最终用户暴露 JNI 内部实现。理由：清晰、符合习惯的 Android API 改善了开发人员体验和采用率，同时隐藏了实现复杂性。

### V. 测试策略
测试必须在三个层面进行：（1）Rust 单元测试和集成测试，用于核心 MQTT 功能；（2）FFI/JNI 绑定测试，用于验证正确的原生接口；（3）Android 仪器测试，用于在实际设备/模拟器上验证 SDK 行为。所有测试必须在发布前通过。理由：多层测试确保 Rust→FFI→JNI→Android 堆栈的正确性，并及早发现集成问题。

### VI. 版本管理与兼容性
版本号必须遵循语义化版本控制（MAJOR.MINOR.PATCH）。Rust 核心版本和 Android SDK 版本应该同步。对 Android SDK API 的破坏性更改必须增加主版本号。Android SDK 必须在同一主版本内保持向后兼容性。理由：清晰的版本管理帮助开发人员管理依赖关系并理解兼容性期望。

## 架构约束

**技术栈**：
- 核心：Rust（使用 rumqttc crate）
- FFI：C 兼容的 extern 函数
- 原生层：JNI 绑定
- Android SDK：支持 Android SDK 的 Kotlin/Java
- 构建工具：Cargo、cargo-ndk、Android Gradle Plugin

**平台要求**：
- 最低 Android API 级别：21（Android 5.0 Lollipop）
- 支持的架构：arm64-v8a、armeabi-v7a、x86、x86_64
- Rust 版本：2021
- 最低 Rust 版本：1.64.0（匹配 rumqttc 要求）

**性能标准**：
- 原生库大小必须优化（在发布构建中使用 LTO，剥离符号）
- 内存使用必须是有界且可预测的
- 连接建立延迟在典型网络上必须 < 500ms
- 消息吞吐量必须支持每个连接至少 1000 条消息/秒

## 开发工作流

**代码审查要求**：
- 所有 Rust 代码更改必须审查内存安全性和性能影响
- 所有 FFI/JNI 代码必须审查正确的内存管理和线程安全性
- 所有 Android SDK 代码必须遵循 Kotlin 风格指南和 Android 最佳实践
- PR 必须包含覆盖更改功能的测试

**测试门禁**：
- Rust 测试必须通过：`cargo test`
- Android 单元测试必须通过：`./gradlew test`
- Android 仪器测试必须通过：`./gradlew connectedAndroidTest`
- 示例应用必须成功构建和运行

**构建与发布流程**：
- 发布构建必须使用 CI/CD 流水线创建
- 必须为所有目标架构构建原生库
- Android AAR 工件必须发布到 Maven 仓库
- 发布说明必须记录 API 更改和迁移指南

## 治理

本章程优先于所有其他开发实践和指南。所有 PR 和代码审查必须验证是否符合这些原则。任何偏离这些原则的行为必须明确说明理由并记录在案。对本章程的修订需要：

1. 记录提议的更改和理由
2. 项目维护者的审查和批准
3. 按照语义化版本控制规则更新版本号
4. 将更改传播到相关模板和文档

复杂性的增加（例如，新依赖、架构模式）必须对照简洁性原则进行论证。如有疑问，优先选择满足要求的更简单解决方案。

**版本**：1.0.1 | **批准日期**：2026-02-06 | **最后修订**：2026-02-06
