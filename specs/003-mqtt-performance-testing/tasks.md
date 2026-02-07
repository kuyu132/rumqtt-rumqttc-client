# Tasks: MQTT 性能测试套件

**Input**: Design documents from `/specs/003-mqtt-performance-testing/`
**Prerequisites**: plan.md ✅, spec.md ✅, research.md ✅, data-model.md ✅, contracts/ ✅, quickstart.md ✅

**Tests**: Tests are OPTIONAL - only include manual validation tasks where appropriate.

**Organization**: Tasks are grouped by user story to enable independent implementation and testing of each story.

## Format: `[ID] [P?] [Story] Description`

- **[P]**: Can run in parallel (different files, no dependencies)
- **[Story]**: Which user story this task belongs to (e.g., US1, US2, US3, US4)
- Include exact file paths in descriptions

## Path Conventions

- **Python scripts**: `mqtt-performance-tests/scripts/`
- **Android app**: `rumqtt-android/examples/performance-test-app/`
- **Config files**: `mqtt-performance-tests/config/`
- **Results**: `mqtt-performance-tests/results/`

---

## Phase 1: Setup (Shared Infrastructure)

**Purpose**: Project initialization and basic structure

- [ ] T001 Create Python test scripts directory structure in mqtt-performance-tests/
- [ ] T002 Create Android performance test app directory structure in rumqtt-android/examples/performance-test-app/
- [ ] T003 [P] Create requirements.txt with paho-mqtt dependency in mqtt-performance-tests/requirements.txt
- [ ] T004 [P] Create README.md for test scripts in mqtt-performance-tests/README.md
- [ ] T005 [P] Create README.md for Android test app in rumqtt-android/examples/performance-test-app/README.md
- [ ] T006 Create results directory structure (results/reports, results/data) in mqtt-performance-tests/results/
- [ ] T007 Create config directory in mqtt-performance-tests/config/

---

## Phase 2: Foundational (Blocking Prerequisites)

**Purpose**: Core data models and configuration that MUST be complete before ANY user story can be implemented

**⚠️ CRITICAL**: No user story work can begin until this phase is complete

- [ ] T008 [P] Create TestConfig data class in mqtt-performance-tests/scripts/models.py
- [ ] T009 [P] Create PerformanceDataPoint data class in mqtt-performance-tests/scripts/models.py
- [ ] T010 [P] Create TestResult data class in mqtt-performance-tests/scripts/models.py
- [ ] T011 [P] Create PerformanceSummary data class in mqtt-performance-tests/scripts/models.py
- [ ] T012 [P] Create ConnectionResult data class in mqtt-performance-tests/scripts/models.py
- [ ] T013 [P] Create TestReport data class in mqtt-performance-tests/scripts/models.py
- [ ] T014 [P] Create TestConfig data class in rumqtt-android/examples/performance-test-app/app/src/main/java/io/rumqtt/android/performance/TestConfig.kt
- [ ] T015 [P] Create PerformanceDataPoint data class in rumqtt-android/examples/performance-test-app/app/src/main/java/io/rumqtt/android/performance/PerformanceDataPoint.kt
- [ ] T016 [P] Create TestResult data class in rumqtt-android/examples/performance-test-app/app/src/main/java/io/rumqtt/android/performance/TestResult.kt
- [ ] T017 [P] Create PerformanceSummary data class in rumqtt-android/examples/performance-test-app/app/src/main/java/io/rumqtt/android/performance/PerformanceSummary.kt
- [ ] T018 [P] Create ConnectionResult data class in rumqtt-android/examples/performance-test-app/app/src/main/java/io/rumqtt/android/performance/ConnectionResult.kt
- [ ] T019 Create default test configuration file in mqtt-performance-tests/config/test_config.json
- [ ] T020 Create JSON schema validation for TestConfig in mqtt-performance-tests/scripts/config_validator.py

**Checkpoint**: Foundation ready - user story implementation can now begin in parallel

---

## Phase 3: User Story 1 - 自动化消息收发测试 (Priority: P1) 🎯 MVP

**Goal**: 实现 Python 测试脚本，可以自动连接到 MQTT 服务器，发送和接收消息，验证消息完整性

**Independent Test**: 运行 `python scripts/mqtt_test_client.py --config config/test_config.json`，验证脚本可以成功连接、发送消息、接收消息并生成基本报告

### Implementation for User Story 1

- [ ] T021 [US1] Implement MQTT connection logic in mqtt-performance-tests/scripts/mqtt_test_client.py
- [ ] T022 [US1] Implement message sending functionality in mqtt-performance-tests/scripts/mqtt_test_client.py
- [ ] T023 [US1] Implement message subscription and receiving functionality in mqtt-performance-tests/scripts/mqtt_test_client.py
- [ ] T024 [US1] Implement message validation (integrity check) in mqtt-performance-tests/scripts/mqtt_test_client.py
- [ ] T025 [US1] Implement test execution orchestration (run_test function) in mqtt-performance-tests/scripts/mqtt_test_client.py
- [ ] T026 [US1] Add command-line argument parsing in mqtt-performance-tests/scripts/mqtt_test_client.py
- [ ] T027 [US1] Add error handling for connection failures and timeouts in mqtt-performance-tests/scripts/mqtt_test_client.py
- [ ] T028 [US1] Create Shell wrapper script in mqtt-performance-tests/scripts/run_tests.sh
- [ ] T029 [US1] Add basic logging to test script in mqtt-performance-tests/scripts/mqtt_test_client.py

**Checkpoint**: At this point, User Story 1 should be fully functional - Python script can connect, send/receive messages, and validate them independently

---

## Phase 4: User Story 2 - 多连接并发测试 (Priority: P2)

**Goal**: 在 Android 应用中实现多连接管理，支持同时创建和管理多个 MQTT 客户端实例

**Independent Test**: 在 Android 应用中配置 10 个并发连接，验证所有连接可以成功建立，每个连接可以独立发送和接收消息

### Implementation for User Story 2

- [X] T030 [US2] Create MultiConnectionTest class in rumqtt-android/examples/performance-test-app/app/src/main/java/io/rumqtt/android/performance/MultiConnectionTest.kt
- [X] T031 [US2] Implement createConnections method in rumqtt-android/examples/performance-test-app/app/src/main/java/io/rumqtt/android/performance/MultiConnectionTest.kt
- [X] T032 [US2] Implement connection state tracking for multiple clients in rumqtt-android/examples/performance-test-app/app/src/main/java/io/rumqtt/android/performance/MultiConnectionTest.kt
- [X] T033 [US2] Implement sendMessages method with Flow support in rumqtt-android/examples/performance-test-app/app/src/main/java/io/rumqtt/android/performance/MultiConnectionTest.kt
- [X] T034 [US2] Implement message statistics tracking per connection in rumqtt-android/examples/performance-test-app/app/src/main/java/io/rumqtt/android/performance/MultiConnectionTest.kt
- [X] T035 [US2] Add coroutine-based connection management in rumqtt-android/examples/performance-test-app/app/src/main/java/io/rumqtt/android/performance/MultiConnectionTest.kt
- [X] T036 [US2] Implement connection cleanup and resource management in rumqtt-android/examples/performance-test-app/app/src/main/java/io/rumqtt/android/performance/MultiConnectionTest.kt
- [X] T037 [US2] Add UI controls for configuring connection count in rumqtt-android/examples/performance-test-app/app/src/main/res/layout/activity_performance_test.xml
- [X] T038 [US2] Integrate MultiConnectionTest into MainActivity in rumqtt-android/examples/performance-test-app/app/src/main/java/io/rumqtt/android/performance/MainActivity.kt

**Checkpoint**: At this point, User Story 2 should be fully functional - Android app can create and manage multiple MQTT connections independently

---

## Phase 5: User Story 3 - 性能指标收集 (Priority: P2)

**Goal**: 实现 Android 性能监控功能，收集 CPU 和内存占用数据

**Independent Test**: 启动性能监控，运行测试，验证可以收集到 CPU 和内存数据，数据点包含时间戳、CPU 使用率、内存使用量

### Implementation for User Story 3

- [X] T039 [US3] Create PerformanceMonitor class in rumqtt-android/examples/performance-test-app/app/src/main/java/io/rumqtt/android/performance/PerformanceMonitor.kt
- [X] T040 [US3] Implement CPU usage monitoring using /proc/self/stat in rumqtt-android/examples/performance-test-app/app/src/main/java/io/rumqtt/android/performance/PerformanceMonitor.kt
- [X] T041 [US3] Implement memory usage monitoring using ActivityManager in rumqtt-android/examples/performance-test-app/app/src/main/java/io/rumqtt/android/performance/PerformanceMonitor.kt
- [X] T042 [US3] Implement periodic sampling with configurable interval in rumqtt-android/examples/performance-test-app/app/src/main/java/io/rumqtt/android/performance/PerformanceMonitor.kt
- [X] T043 [US3] Implement performance data history storage in rumqtt-android/examples/performance-test-app/app/src/main/java/io/rumqtt/android/performance/PerformanceMonitor.kt
- [X] T044 [US3] Add startMonitoring and stopMonitoring methods in rumqtt-android/examples/performance-test-app/app/src/main/java/io/rumqtt/android/performance/PerformanceMonitor.kt
- [X] T045 [US3] Add getCurrentPerformanceData and getPerformanceHistory methods in rumqtt-android/examples/performance-test-app/app/src/main/java/io/rumqtt/android/performance/PerformanceMonitor.kt
- [X] T046 [US3] Integrate PerformanceMonitor into TestRunner in rumqtt-android/examples/performance-test-app/app/src/main/java/io/rumqtt/android/performance/TestRunner.kt
- [X] T047 [US3] Add performance data collection during test execution in rumqtt-android/examples/performance-test-app/app/src/main/java/io/rumqtt/android/performance/TestRunner.kt

**Checkpoint**: At this point, User Story 3 should be fully functional - Performance monitoring can collect CPU and memory data during tests independently

---

## Phase 6: User Story 4 - 性能测试报告 (Priority: P3)

**Goal**: 实现测试报告生成功能，包含性能指标、统计摘要和导出功能

**Independent Test**: 运行测试后生成报告，验证报告包含吞吐量、延迟、CPU/内存占用、连接时间等所有必需指标，可以导出为 JSON 和 Markdown 格式

### Implementation for User Story 4

- [ ] T048 [US4] Create performance_analyzer.py with analyze_performance function in mqtt-performance-tests/scripts/performance_analyzer.py
- [ ] T049 [US4] Implement PerformanceSummary calculation (avg, max, min) in mqtt-performance-tests/scripts/performance_analyzer.py
- [ ] T050 [US4] Implement message throughput calculation in mqtt-performance-tests/scripts/performance_analyzer.py
- [ ] T051 [US4] Create report_generator.py with generate_report function in mqtt-performance-tests/scripts/report_generator.py
- [ ] T052 [US4] Implement JSON report generation in mqtt-performance-tests/scripts/report_generator.py
- [ ] T053 [US4] Implement Markdown report generation in mqtt-performance-tests/scripts/report_generator.py
- [ ] T054 [US4] Implement CSV report generation in mqtt-performance-tests/scripts/report_generator.py
- [ ] T055 [US4] Add report generation to test script in mqtt-performance-tests/scripts/mqtt_test_client.py
- [ ] T056 [US4] Create TestRunner class in rumqtt-android/examples/performance-test-app/app/src/main/java/io/rumqtt/android/performance/TestRunner.kt
- [ ] T057 [US4] Implement TestCallback interface in rumqtt-android/examples/performance-test-app/app/src/main/java/io/rumqtt/android/performance/TestCallback.kt
- [ ] T058 [US4] Implement runTest method with callback support in rumqtt-android/examples/performance-test-app/app/src/main/java/io/rumqtt/android/performance/TestRunner.kt
- [ ] T059 [US4] Implement PerformanceSummary calculation in TestRunner in rumqtt-android/examples/performance-test-app/app/src/main/java/io/rumqtt/android/performance/TestRunner.kt
- [ ] T060 [US4] Add report display UI in MainActivity in rumqtt-android/examples/performance-test-app/app/src/main/java/io/rumqtt/android/performance/MainActivity.kt
- [ ] T061 [US4] Add report export functionality (JSON) in rumqtt-android/examples/performance-test-app/app/src/main/java/io/rumqtt/android/performance/MainActivity.kt

**Checkpoint**: At this point, User Story 4 should be fully functional - Reports can be generated with all required metrics and exported in multiple formats independently

---

## Phase 7: Polish & Cross-Cutting Concerns

**Purpose**: Improvements that affect multiple user stories

- [ ] T062 [P] Update quickstart.md with actual usage examples in specs/003-mqtt-performance-testing/quickstart.md
- [ ] T063 [P] Add error handling improvements across all Python scripts in mqtt-performance-tests/scripts/
- [ ] T064 [P] Add error handling improvements across Android app in rumqtt-android/examples/performance-test-app/
- [ ] T065 [P] Add comprehensive logging throughout Python scripts in mqtt-performance-tests/scripts/
- [ ] T066 [P] Add comprehensive logging throughout Android app in rumqtt-android/examples/performance-test-app/
- [ ] T067 Add performance optimization for large-scale tests (50+ connections) in rumqtt-android/examples/performance-test-app/app/src/main/java/io/rumqtt/android/performance/MultiConnectionTest.kt
- [ ] T068 Add configuration validation and helpful error messages in mqtt-performance-tests/scripts/config_validator.py
- [ ] T069 Add configuration validation in Android app in rumqtt-android/examples/performance-test-app/app/src/main/java/io/rumqtt/android/performance/TestConfig.kt
- [ ] T070 [P] Add unit tests for Python models (if requested) in mqtt-performance-tests/tests/test_models.py
- [ ] T071 [P] Add unit tests for performance analyzer (if requested) in mqtt-performance-tests/tests/test_analyzer.py
- [ ] T072 [P] Add Android instrumented tests for PerformanceMonitor (if requested) in rumqtt-android/examples/performance-test-app/app/src/androidTest/java/io/rumqtt/android/performance/PerformanceMonitorTest.kt
- [ ] T073 Run quickstart.md validation - verify all examples work in specs/003-mqtt-performance-testing/quickstart.md
- [ ] T074 Add documentation for test scenarios and expected results in mqtt-performance-tests/README.md

---

## Dependencies & Execution Order

### Phase Dependencies

- **Setup (Phase 1)**: No dependencies - can start immediately
- **Foundational (Phase 2)**: Depends on Setup completion - BLOCKS all user stories
- **User Stories (Phase 3-6)**: All depend on Foundational phase completion
  - User stories can then proceed in parallel (if staffed)
  - Or sequentially in priority order (US1 → US2/US3 → US4)
- **Polish (Phase 7)**: Depends on all desired user stories being complete

### User Story Dependencies

- **User Story 1 (P1)**: Can start after Foundational (Phase 2) - No dependencies on other stories
- **User Story 2 (P2)**: Can start after Foundational (Phase 2) - No dependencies on other stories
- **User Story 3 (P2)**: Can start after Foundational (Phase 2) - Can work in parallel with US2
- **User Story 4 (P3)**: Depends on US1, US2, US3 completion - Needs test results to generate reports

### Within Each User Story

- Models before services/implementations
- Core functionality before integration
- Error handling and logging throughout
- Story complete before moving to next priority

### Parallel Opportunities

- **Phase 1**: All setup tasks marked [P] can run in parallel
- **Phase 2**: All data model tasks marked [P] can run in parallel (Python and Android models)
- **Phase 3-6**: Once Foundational phase completes:
  - US1 (Python scripts) and US2/US3 (Android app) can run in parallel
  - US2 and US3 can run in parallel (different components)
- **Phase 7**: All polish tasks marked [P] can run in parallel

---

## Parallel Example: User Story 1

```bash
# Launch all model creation tasks together:
Task T008: Create TestConfig data class in mqtt-performance-tests/scripts/models.py
Task T009: Create PerformanceDataPoint data class in mqtt-performance-tests/scripts/models.py
Task T010: Create TestResult data class in mqtt-performance-tests/scripts/models.py
Task T011: Create PerformanceSummary data class in mqtt-performance-tests/scripts/models.py
Task T012: Create ConnectionResult data class in mqtt-performance-tests/scripts/models.py
Task T013: Create TestReport data class in mqtt-performance-tests/scripts/models.py

# Launch implementation tasks in order:
Task T021: Implement MQTT connection logic
Task T022: Implement message sending functionality
Task T023: Implement message subscription and receiving functionality
```

## Parallel Example: User Story 2 & 3

```bash
# US2 and US3 can run in parallel (different components):
# Developer A: User Story 2
Task T030: Create MultiConnectionTest class
Task T031: Implement createConnections method
...

# Developer B: User Story 3
Task T039: Create PerformanceMonitor class
Task T040: Implement CPU usage monitoring
Task T041: Implement memory usage monitoring
...
```

---

## Implementation Strategy

### MVP First (User Story 1 Only)

1. Complete Phase 1: Setup
2. Complete Phase 2: Foundational (CRITICAL - blocks all stories)
3. Complete Phase 3: User Story 1 (Python test script)
4. **STOP and VALIDATE**: Run Python script, verify it can connect, send/receive messages, and generate basic report
5. Deploy/demo if ready

### Incremental Delivery

1. Complete Setup + Foundational → Foundation ready
2. Add User Story 1 → Test independently → Deploy/Demo (MVP!)
3. Add User Story 2 → Test independently → Deploy/Demo
4. Add User Story 3 → Test independently → Deploy/Demo
5. Add User Story 4 → Test independently → Deploy/Demo
6. Each story adds value without breaking previous stories

### Parallel Team Strategy

With multiple developers:

1. Team completes Setup + Foundational together
2. Once Foundational is done:
   - Developer A: User Story 1 (Python scripts)
   - Developer B: User Story 2 (Multi-connection)
   - Developer C: User Story 3 (Performance monitoring)
3. After US1, US2, US3 complete:
   - Developer A: User Story 4 (Report generation for Python)
   - Developer B: User Story 4 (Report generation for Android)
4. Stories complete and integrate independently

---

## Task Summary

- **Total Tasks**: 74
- **Phase 1 (Setup)**: 7 tasks
- **Phase 2 (Foundational)**: 13 tasks
- **Phase 3 (US1 - Python Scripts)**: 9 tasks
- **Phase 4 (US2 - Multi-Connection)**: 9 tasks
- **Phase 5 (US3 - Performance Monitoring)**: 9 tasks
- **Phase 6 (US4 - Reports)**: 14 tasks
- **Phase 7 (Polish)**: 13 tasks

### Task Count per User Story

- **US1**: 9 tasks (Python test script)
- **US2**: 9 tasks (Multi-connection Android)
- **US3**: 9 tasks (Performance monitoring Android)
- **US4**: 14 tasks (Report generation - both Python and Android)

### Parallel Opportunities Identified

- **Phase 1**: 4 parallel tasks
- **Phase 2**: 12 parallel tasks (all data models)
- **Phase 3-6**: US1, US2, US3 can run in parallel after foundational
- **Phase 7**: 8 parallel tasks

### Independent Test Criteria

- **US1**: Run Python script with config, verify connection, message send/receive, basic report
- **US2**: Create 10 connections in Android app, verify all connect and can send/receive independently
- **US3**: Start performance monitor, run test, verify CPU/memory data collection
- **US4**: Run test, generate report, verify all metrics present, export JSON/Markdown

### Suggested MVP Scope

**MVP = Phase 1 + Phase 2 + Phase 3 (US1 only)**

This delivers a working Python test script that can:
- Connect to MQTT server
- Send and receive messages automatically
- Validate message integrity
- Generate basic test report

This provides immediate value and can be extended with Android app features in subsequent iterations.

---

## Notes

- [P] tasks = different files, no dependencies
- [Story] label maps task to specific user story for traceability
- Each user story should be independently completable and testable
- Commit after each task or logical group
- Stop at any checkpoint to validate story independently
- Avoid: vague tasks, same file conflicts, cross-story dependencies that break independence
- Python scripts and Android app can be developed in parallel after foundational phase
- US2 and US3 can be developed in parallel (different components)
- US4 depends on US1, US2, US3 but can be partially implemented for each platform independently
