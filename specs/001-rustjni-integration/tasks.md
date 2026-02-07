# Tasks: RustJNI 技术集成

**Input**: Design documents from `/specs/001-rustjni-integration/`
**Prerequisites**: plan.md (required), spec.md (required for user stories), research.md, data-model.md, contracts/

**Tests**: Tests are not explicitly requested in the specification, so test tasks are not included. Focus is on implementation tasks.

**Organization**: Tasks are grouped by user story to enable independent implementation and testing of each story.

## Format: `[ID] [P?] [Story] Description`

- **[P]**: Can run in parallel (different files, no dependencies)
- **[Story]**: Which user story this task belongs to (e.g., US1, US2, US3)
- Include exact file paths in descriptions

## Path Conventions

- **Mobile SDK**: `rust/` for Rust JNI binding layer, `android/` for Android SDK layer
- Paths follow the structure defined in plan.md

## Phase 1: Setup (Shared Infrastructure)

**Purpose**: Project initialization and basic structure

- [x] T001 Create project structure per implementation plan in rumqtt-android/
- [x] T002 [P] Initialize Rust crate in rumqtt-android/rust/ with Cargo.toml
- [x] T003 [P] Initialize Android project in rumqtt-android/android/ with build.gradle.kts
- [x] T004 [P] Configure Android NDK and cargo-ndk setup
- [x] T005 [P] Create build.rs script in rumqtt-android/rust/build.rs for JNI header generation

---

## Phase 2: Foundational (Blocking Prerequisites)

**Purpose**: Core infrastructure that MUST be complete before ANY user story can be implemented

**⚠️ CRITICAL**: No user story work can begin until this phase is complete

- [x] T006 Create error handling module in rumqtt-android/rust/src/error.rs with MqttError enum
- [x] T007 [P] Create callback management module in rumqtt-android/rust/src/callbacks.rs with GlobalRef handling
- [x] T008 [P] Create JNI bindings module structure in rumqtt-android/rust/src/jni_bindings.rs
- [x] T009 [P] Create lib.rs entry point in rumqtt-android/rust/src/lib.rs with JNI initialization
- [x] T010 Configure Cargo.toml dependencies (jni, rumqttc, tokio) in rumqtt-android/rust/Cargo.toml
- [x] T011 Setup Android Gradle build configuration for native library integration in rumqtt-android/android/build.gradle.kts
- [x] T012 Create base Android SDK package structure io/rumqtt/android/ in rumqtt-android/android/sdk/src/main/kotlin/

**Checkpoint**: Foundation ready - user story implementation can now begin in parallel

---

## Phase 3: User Story 1 - 使用 RustJNI 生成基础 JNI 绑定 (Priority: P1) 🎯 MVP

**Goal**: 实现基础的 JNI 绑定层，能够从 Android 调用 Rust 函数并返回基本数据类型

**Independent Test**: 创建一个简单的 Rust 函数，使用 jni-rs API，编译生成 .so 库，在 Android 测试应用中成功调用该函数并验证返回值转换

### Implementation for User Story 1

- [x] T013 [US1] Create MqttClientWrapper struct in rumqtt-android/rust/src/mqtt_client.rs
- [x] T014 [US1] Implement nativeCreate JNI function in rumqtt-android/rust/src/jni_bindings.rs
- [x] T015 [US1] Implement nativeDestroy JNI function in rumqtt-android/rust/src/jni_bindings.rs
- [x] T016 [US1] Create helper function for basic type conversion (String, i32, bool) in rumqtt-android/rust/src/jni_bindings.rs
- [x] T017 [US1] Implement test JNI function returning String in rumqtt-android/rust/src/jni_bindings.rs
- [x] T018 [US1] Implement test JNI function returning i32 in rumqtt-android/rust/src/jni_bindings.rs
- [x] T019 [US1] Configure build.rs to generate JNI headers in rumqtt-android/rust/build.rs
- [x] T020 [US1] Setup cross-compilation targets for Android architectures in rumqtt-android/rust/Cargo.toml
- [x] T021 [US1] Create Android MqttClient class stub in rumqtt-android/android/sdk/src/main/kotlin/io/rumqtt/android/MqttClient.kt
- [x] T022 [US1] Implement native method declarations in MqttClient.kt
- [x] T023 [US1] Configure Android build to include .so libraries in rumqtt-android/android/sdk/src/main/jniLibs/

**Checkpoint**: At this point, User Story 1 should be fully functional - basic JNI binding works, .so library compiles and integrates with Android, simple function calls succeed

---

## Phase 4: User Story 2 - RustJNI 绑定支持 MQTT 连接管理 (Priority: P2)

**Goal**: 实现 MQTT 连接管理功能，包括建立连接、断开连接、处理连接状态变化

**Independent Test**: 创建一个 MQTT 客户端实例，调用连接方法连接到测试 MQTT 服务器，验证连接状态回调是否正确传递到 Android 层

### Implementation for User Story 2

- [x] T024 [P] [US2] Create MqttConfig data class in rumqtt-android/android/sdk/src/main/kotlin/io/rumqtt/android/MqttConfig.kt
- [x] T025 [P] [US2] Create TlsConfig data class in rumqtt-android/android/sdk/src/main/kotlin/io/rumqtt/android/TlsConfig.kt
- [x] T026 [P] [US2] Create ProtocolVersion enum in rumqtt-android/android/sdk/src/main/kotlin/io/rumqtt/android/ProtocolVersion.kt
- [x] T027 [P] [US2] Create ConnectionCallback interface in rumqtt-android/android/sdk/src/main/kotlin/io/rumqtt/android/callbacks/ConnectionCallback.kt
- [x] T028 [P] [US2] Create ConnectionState enum in rumqtt-android/android/sdk/src/main/kotlin/io/rumqtt/android/ConnectionState.kt
- [x] T029 [US2] Create MqttConfig Rust struct in rumqtt-android/rust/src/mqtt_client.rs
- [x] T030 [US2] Create TlsConfig Rust struct in rumqtt-android/rust/src/mqtt_client.rs
- [x] T031 [US2] Implement read_mqtt_config helper function in rumqtt-android/rust/src/jni_bindings.rs
- [x] T032 [US2] Implement read_tls_config helper function in rumqtt-android/rust/src/jni_bindings.rs
- [x] T033 [US2] Integrate rumqttc Client and EventLoop in MqttClientWrapper in rumqtt-android/rust/src/mqtt_client.rs
- [x] T034 [US2] Implement nativeConnect JNI function in rumqtt-android/rust/src/jni_bindings.rs
- [x] T035 [US2] Implement connection state management in rumqtt-android/rust/src/mqtt_client.rs
- [x] T036 [US2] Implement connection callback invocation using GlobalRef in rumqtt-android/rust/src/callbacks.rs
- [x] T037 [US2] Implement nativeDisconnect JNI function in rumqtt-android/rust/src/jni_bindings.rs
- [x] T038 [US2] Implement nativeGetConnectionState JNI function in rumqtt-android/rust/src/jni_bindings.rs
- [x] T039 [US2] Implement TLS configuration handling in rumqtt-android/rust/src/mqtt_client.rs
- [x] T040 [US2] Implement event loop handling for connection state changes in rumqtt-android/rust/src/mqtt_client.rs
- [x] T041 [US2] Implement connect method in Android MqttClient.kt
- [x] T042 [US2] Implement disconnect method in Android MqttClient.kt
- [x] T043 [US2] Implement getConnectionState method in Android MqttClient.kt

**Checkpoint**: At this point, User Stories 1 AND 2 should both work independently - MQTT connection can be established, disconnected, and connection state callbacks work correctly

---

## Phase 5: User Story 3 - RustJNI 绑定支持消息发布和订阅 (Priority: P3)

**Goal**: 实现消息发布和订阅功能，包括发布消息到指定主题、订阅主题接收消息、处理接收到的消息

**Independent Test**: 建立连接后，发布一条测试消息到主题，然后订阅同一主题，验证是否能够接收到自己发布的消息

### Implementation for User Story 3

- [x] T044 [P] [US3] Create MqttMessage data class in rumqtt-android/android/sdk/src/main/kotlin/io/rumqtt/android/MqttMessage.kt
- [x] T045 [P] [US3] Create QoS enum in rumqtt-android/android/sdk/src/main/kotlin/io/rumqtt/android/QoS.kt
- [x] T046 [P] [US3] Create MessageCallback interface in rumqtt-android/android/sdk/src/main/kotlin/io/rumqtt/android/callbacks/MessageCallback.kt
- [x] T047 [US3] Implement nativePublish JNI function in rumqtt-android/rust/src/jni_bindings.rs
- [x] T048 [US3] Implement nativeSubscribe JNI function in rumqtt-android/rust/src/jni_bindings.rs
- [x] T049 [US3] Implement nativeUnsubscribe JNI function in rumqtt-android/rust/src/jni_bindings.rs
- [x] T050 [US3] Implement message publishing logic using rumqttc Client in rumqtt-android/rust/src/mqtt_client.rs
- [x] T051 [US3] Implement message subscription logic using rumqttc Client in rumqtt-android/rust/src/mqtt_client.rs
- [x] T052 [US3] Implement message callback invocation using GlobalRef in rumqtt-android/rust/src/callbacks.rs
- [x] T053 [US3] Implement message receiving from event loop in rumqtt-android/rust/src/mqtt_client.rs
- [x] T054 [US3] Implement MqttMessage conversion from rumqttc::Publish in rumqtt-android/rust/src/jni_bindings.rs
- [x] T055 [US3] Implement publish method in Android MqttClient.kt
- [x] T056 [US3] Implement subscribe method in Android MqttClient.kt
- [x] T057 [US3] Implement unsubscribe method in Android MqttClient.kt

**Checkpoint**: All user stories should now be independently functional - MQTT client can connect, publish messages, subscribe to topics, and receive messages through callbacks

---

## Phase 6: Polish & Cross-Cutting Concerns

**Purpose**: Improvements that affect multiple user stories

- [ ] T058 [P] Add comprehensive error handling and validation in rumqtt-android/rust/src/error.rs
- [ ] T059 [P] Implement panic catching and conversion to Java exceptions in rumqtt-android/rust/src/jni_bindings.rs
- [ ] T060 [P] Add parameter validation (null checks, range checks) in rumqtt-android/rust/src/jni_bindings.rs
- [ ] T061 [P] Implement thread safety using JavaVM::attach_current_thread in rumqtt-android/rust/src/callbacks.rs
- [ ] T062 [P] Optimize native library size (LTO, strip symbols) in rumqtt-android/rust/Cargo.toml release profile
- [ ] T063 [P] Add logging support using log crate in rumqtt-android/rust/src/lib.rs
- [x] T064 [P] Create MqttError sealed class in rumqtt-android/android/sdk/src/main/kotlin/io/rumqtt/android/MqttError.kt
- [x] T065 [P] Add documentation comments to all public APIs in rumqtt-android/android/sdk/src/main/kotlin/
- [x] T066 [P] Create example Android application in rumqtt-android/examples/android-app/
- [x] T067 [P] Update README.md with build and usage instructions
- [ ] T068 [P] Validate quickstart.md examples work correctly

---

## Dependencies & Execution Order

### Phase Dependencies

- **Setup (Phase 1)**: No dependencies - can start immediately
- **Foundational (Phase 2)**: Depends on Setup completion - BLOCKS all user stories
- **User Stories (Phase 3+)**: All depend on Foundational phase completion
  - User stories can then proceed sequentially in priority order (P1 → P2 → P3)
  - P2 depends on P1 (needs basic JNI binding)
  - P3 depends on P2 (needs connection management)
- **Polish (Final Phase)**: Depends on all desired user stories being complete

### User Story Dependencies

- **User Story 1 (P1)**: Can start after Foundational (Phase 2) - No dependencies on other stories
- **User Story 2 (P2)**: Depends on User Story 1 completion - Needs basic JNI binding infrastructure
- **User Story 3 (P3)**: Depends on User Story 2 completion - Needs connection management to publish/subscribe

### Within Each User Story

- Models/data classes before JNI bindings
- JNI bindings before Android SDK methods
- Core implementation before integration
- Story complete before moving to next priority

### Parallel Opportunities

- All Setup tasks marked [P] can run in parallel (T002-T005)
- Foundational tasks marked [P] can run in parallel (T007-T009, T012)
- Within User Story 2: Data classes can be created in parallel (T024-T028)
- Within User Story 3: Data classes can be created in parallel (T044-T046)
- Polish phase tasks marked [P] can run in parallel (T058-T068)

---

## Parallel Example: User Story 2

```bash
# Launch all data class creation tasks together:
Task: "Create MqttConfig data class in android/sdk/src/main/kotlin/io/rumqtt/android/MqttConfig.kt"
Task: "Create TlsConfig data class in android/sdk/src/main/kotlin/io/rumqtt/android/TlsConfig.kt"
Task: "Create ProtocolVersion enum in android/sdk/src/main/kotlin/io/rumqtt/android/ProtocolVersion.kt"
Task: "Create ConnectionCallback interface in android/sdk/src/main/kotlin/io/rumqtt/android/callbacks/ConnectionCallback.kt"
Task: "Create ConnectionState enum in android/sdk/src/main/kotlin/io/rumqtt/android/ConnectionState.kt"
```

---

## Implementation Strategy

### MVP First (User Story 1 Only)

1. Complete Phase 1: Setup
2. Complete Phase 2: Foundational (CRITICAL - blocks all stories)
3. Complete Phase 3: User Story 1
4. **STOP and VALIDATE**: Test User Story 1 independently - verify basic JNI binding works
5. Build and test .so library integration with Android

### Incremental Delivery

1. Complete Setup + Foundational → Foundation ready
2. Add User Story 1 → Test independently → Build .so library → Integrate with Android (MVP!)
3. Add User Story 2 → Test independently → Verify connection management works
4. Add User Story 3 → Test independently → Verify publish/subscribe works
5. Each story adds value without breaking previous stories

### Sequential Strategy (Recommended for this project)

Due to dependencies between user stories:
1. Team completes Setup + Foundational together
2. Complete User Story 1 (basic JNI binding)
3. Complete User Story 2 (connection management)
4. Complete User Story 3 (publish/subscribe)
5. Polish and optimization

---

## Notes

- [P] tasks = different files, no dependencies
- [Story] label maps task to specific user story for traceability
- Each user story should be independently completable and testable
- Commit after each task or logical group
- Stop at any checkpoint to validate story independently
- Avoid: vague tasks, same file conflicts, cross-story dependencies that break independence
- Focus on getting basic JNI binding working first (User Story 1) before adding MQTT functionality
- Ensure .so library compiles for all target architectures before proceeding to next story
