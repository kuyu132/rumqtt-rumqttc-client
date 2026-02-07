# Tasks: Mac MQTT 测试服务器

**Input**: Design documents from `/specs/002-mqtt-test-server/`
**Prerequisites**: plan.md (required), spec.md (required for user stories), research.md, data-model.md, contracts/

**Tests**: 本项目主要使用手动测试（mosquitto_pub/mosquitto_sub），不包含自动化测试任务。

**Organization**: Tasks are grouped by user story to enable independent implementation and testing of each story.

## Format: `[ID] [P?] [Story] Description`

- **[P]**: Can run in parallel (different files, no dependencies)
- **[Story]**: Which user story this task belongs to (e.g., US1, US2, US3)
- Include exact file paths in descriptions

## Path Conventions

项目结构位于仓库根目录：
- `mqtt-test-server/` - 主项目目录
- `mqtt-test-server/config/` - 配置文件目录
- `mqtt-test-server/certs/` - TLS 证书目录
- `mqtt-test-server/logs/` - 日志目录

---

## Phase 1: Setup (Project Initialization)

**Purpose**: 创建项目目录结构和基础文件

- [x] T001 Create project directory structure mqtt-test-server/ with subdirectories config/, certs/, logs/
- [x] T002 Create README.md in mqtt-test-server/ with project overview and usage instructions
- [x] T003 [P] Create .gitignore in mqtt-test-server/ to exclude logs/, certs/*.key, and temporary files

**Checkpoint**: Project structure ready for implementation

---

## Phase 2: Foundational (Blocking Prerequisites)

**Purpose**: 核心基础设施，必须在任何用户故事之前完成

**⚠️ CRITICAL**: 所有用户故事都依赖于本阶段完成

- [x] T004 Create install.sh script in mqtt-test-server/ to check and install Mosquitto via Homebrew
- [x] T005 Create setup.sh script in mqtt-test-server/ to initialize configuration files and directories
- [x] T006 [P] Create config/ directory structure validation in setup.sh
- [x] T007 [P] Create logs/ directory with proper permissions in setup.sh

**Checkpoint**: Foundation ready - user story implementation can now begin

---

## Phase 3: User Story 1 - 搭建基础 MQTT 服务器 (Priority: P1) 🎯 MVP

**Goal**: 搭建一个能够接收和发送 MQTT 消息的基础服务器，支持标准的 MQTT 协议

**Independent Test**: 启动服务器后，使用 mosquitto_pub 发布消息，使用 mosquitto_sub 订阅消息，验证消息能够正常收发

### Implementation for User Story 1

- [x] T008 [US1] Create mosquitto.conf configuration file template in mqtt-test-server/config/mosquitto.conf with basic settings (listener port 1883, persistence false, log settings)
- [x] T009 [US1] Implement start.sh script in mqtt-test-server/ to start Mosquitto server with config file
- [x] T010 [US1] Implement stop.sh script in mqtt-test-server/ to stop Mosquitto server gracefully
- [x] T011 [US1] Add port conflict detection in start.sh to check if port 1883 is already in use
- [x] T012 [US1] Configure log output to both file and stdout in mqtt-test-server/config/mosquitto.conf
- [x] T013 [US1] Set log file path to mqtt-test-server/logs/mosquitto.log in mosquitto.conf
- [x] T014 [US1] Configure log types (error, warning, notice, information) in mosquitto.conf
- [x] T015 [US1] Add log timestamp configuration in mosquitto.conf
- [ ] T016 [US1] Test basic server startup and message publish/subscribe functionality

**Checkpoint**: At this point, User Story 1 should be fully functional - server can start, receive and forward MQTT messages

---

## Phase 4: User Story 2 - 实现用户鉴权功能 (Priority: P2)

**Goal**: 添加用户名密码认证和 ACL 访问控制，确保只有授权的客户端能够连接和发布/订阅消息

**Independent Test**: 配置用户密码后，使用正确凭据连接成功，使用错误凭据连接失败；配置 ACL 后，用户只能访问授权的主题

### Implementation for User Story 2

- [x] T017 [US2] Configure allow_anonymous false in mqtt-test-server/config/mosquitto.conf to require authentication
- [x] T018 [US2] Create password file template in mqtt-test-server/config/passwd (empty initially)
- [x] T019 [US2] Configure password_file path in mqtt-test-server/config/mosquitto.conf to point to config/passwd
- [x] T020 [US2] Create default test user (testuser/testpass) using mosquitto_passwd in setup.sh
- [x] T021 [US2] Create ACL file template in mqtt-test-server/config/acl with default user permissions
- [x] T022 [US2] Configure acl_file path in mqtt-test-server/config/mosquitto.conf to point to config/acl
- [x] T023 [US2] Add default ACL rule for testuser with readwrite access to all topics (#) in config/acl
- [ ] T024 [US2] Test authentication with correct credentials (should succeed)
- [ ] T025 [US2] Test authentication with incorrect credentials (should fail)
- [ ] T026 [US2] Test ACL restrictions by creating restricted user and verifying topic access

**Checkpoint**: At this point, User Stories 1 AND 2 should both work - server supports authentication and ACL

---

## Phase 5: User Story 3 - 提供便捷的配置和管理工具 (Priority: P3)

**Goal**: 提供命令行脚本工具来管理用户、权限和配置，以及 TLS 证书生成工具

**Independent Test**: 使用脚本添加用户后重启服务器，新用户能够成功连接；使用脚本生成 TLS 证书后，能够使用 TLS 连接

### Implementation for User Story 3

- [x] T027 [US3] Create add_user.sh script in mqtt-test-server/ to add users to password file interactively
- [x] T028 [US3] Create remove_user.sh script in mqtt-test-server/ to remove users from password file
- [x] T029 [US3] Create add_acl.sh script in mqtt-test-server/ to add ACL rules for users
- [x] T030 [US3] Create restart.sh script in mqtt-test-server/ to stop and start server (for config reload)
- [x] T031 [US3] Create generate_certs.sh script in mqtt-test-server/ to generate self-signed TLS certificates
- [x] T032 [US3] Configure TLS listener (port 8883) in mqtt-test-server/config/mosquitto.conf (commented by default)
- [x] T033 [US3] Add TLS certificate paths configuration in mosquitto.conf (cafile, certfile, keyfile)
- [x] T034 [US3] Set require_certificate false in mosquitto.conf for testing environment
- [x] T035 [US3] Update setup.sh to optionally generate TLS certificates if certs/ directory is empty
- [x] T036 [US3] Add certificate file permission setting (600 for private key) in generate_certs.sh
- [ ] T037 [US3] Test user management scripts (add, remove users)
- [ ] T038 [US3] Test ACL management script (add ACL rules)
- [ ] T039 [US3] Test TLS certificate generation and TLS connection

**Checkpoint**: All user stories should now be independently functional - server has full authentication, ACL, and management tools

---

## Phase 6: Polish & Cross-Cutting Concerns

**Purpose**: 完善文档、优化配置、添加验证工具

- [x] T040 [P] Update README.md in mqtt-test-server/ with complete usage instructions and examples
- [ ] T041 [P] Add configuration validation script validate_config.sh in mqtt-test-server/ to check config file syntax
- [ ] T042 [P] Add port check utility in start.sh to detect and report port conflicts
- [ ] T043 [P] Configure log rotation settings in mosquitto.conf (retain 7 days, max file size 10MB)
- [ ] T044 [P] Add error handling and user-friendly error messages to all shell scripts
- [ ] T045 [P] Add script usage help messages (--help flag) to all management scripts
- [ ] T046 [P] Create example configuration comments in mosquitto.conf explaining each setting
- [ ] T047 [P] Add quickstart validation test script to verify server setup works correctly
- [ ] T048 [P] Update quickstart.md examples to match actual implementation
- [ ] T049 [P] Add troubleshooting section to README.md with common issues and solutions

**Checkpoint**: All polish tasks complete - project is production-ready for testing use

---

## Dependencies & Execution Order

### Phase Dependencies

- **Setup (Phase 1)**: No dependencies - can start immediately
- **Foundational (Phase 2)**: Depends on Setup completion - BLOCKS all user stories
- **User Stories (Phase 3+)**: All depend on Foundational phase completion
  - User stories can proceed sequentially in priority order (P1 → P2 → P3)
  - US2 depends on US1 (needs basic server running to test auth)
  - US3 can be partially parallel with US2 (management scripts independent of auth testing)
- **Polish (Phase 6)**: Depends on all desired user stories being complete

### User Story Dependencies

- **User Story 1 (P1)**: Can start after Foundational (Phase 2) - No dependencies on other stories
- **User Story 2 (P2)**: Depends on US1 completion (needs working server to test authentication)
- **User Story 3 (P3)**: Can start after US1, partially parallel with US2 (scripts can be written while testing US2)

### Within Each User Story

- Configuration files before scripts
- Basic scripts before advanced features
- Core functionality before management tools
- Story complete before moving to next priority

### Parallel Opportunities

- **Phase 1**: T002 and T003 can run in parallel
- **Phase 2**: T006 and T007 can run in parallel
- **Phase 3 (US1)**: T012, T013, T014, T015 can run in parallel (all config file edits)
- **Phase 4 (US2)**: T017, T018, T021 can run in parallel (all config file creation)
- **Phase 5 (US3)**: T027, T028, T029, T030, T031 can run in parallel (all script creation)
- **Phase 6**: All tasks marked [P] can run in parallel

---

## Parallel Example: User Story 1

```bash
# Launch all configuration tasks for User Story 1 together:
Task: "Configure log output to both file and stdout in mqtt-test-server/config/mosquitto.conf"
Task: "Set log file path to mqtt-test-server/logs/mosquitto.log in mosquitto.conf"
Task: "Configure log types (error, warning, notice, information) in mosquitto.conf"
Task: "Add log timestamp configuration in mosquitto.conf"
```

---

## Parallel Example: User Story 3

```bash
# Launch all management script creation tasks together:
Task: "Create add_user.sh script in mqtt-test-server/"
Task: "Create remove_user.sh script in mqtt-test-server/"
Task: "Create add_acl.sh script in mqtt-test-server/"
Task: "Create restart.sh script in mqtt-test-server/"
Task: "Create generate_certs.sh script in mqtt-test-server/"
```

---

## Implementation Strategy

### MVP First (User Story 1 Only)

1. Complete Phase 1: Setup (T001-T003)
2. Complete Phase 2: Foundational (T004-T007) - CRITICAL - blocks all stories
3. Complete Phase 3: User Story 1 (T008-T016)
4. **STOP and VALIDATE**: Test basic MQTT server functionality
   - Start server: `./start.sh`
   - Test publish: `mosquitto_pub -h localhost -p 1883 -t test/topic -m "Hello"`
   - Test subscribe: `mosquitto_sub -h localhost -p 1883 -t test/topic`
5. Deploy/demo if ready

### Incremental Delivery

1. Complete Setup + Foundational → Foundation ready
2. Add User Story 1 → Test independently → Deploy/Demo (MVP!)
3. Add User Story 2 → Test independently → Deploy/Demo (with authentication)
4. Add User Story 3 → Test independently → Deploy/Demo (with management tools)
5. Add Polish → Final validation → Complete

### Sequential Strategy (Recommended for Single Developer)

With a single developer, sequential execution is recommended:

1. Complete Setup + Foundational together
2. Complete User Story 1 fully before moving to US2
3. Complete User Story 2 fully before moving to US3
4. Complete User Story 3 fully before Polish phase
5. Each story adds value and can be tested independently

---

## Task Summary

### Total Tasks: 49

- **Phase 1 (Setup)**: 3 tasks
- **Phase 2 (Foundational)**: 4 tasks
- **Phase 3 (User Story 1)**: 9 tasks
- **Phase 4 (User Story 2)**: 10 tasks
- **Phase 5 (User Story 3)**: 13 tasks
- **Phase 6 (Polish)**: 10 tasks

### Parallel Opportunities

- **Phase 1**: 1 parallel task (T003)
- **Phase 2**: 2 parallel tasks (T006, T007)
- **Phase 3**: 4 parallel tasks (T012-T015)
- **Phase 4**: 3 parallel tasks (T017, T018, T021)
- **Phase 5**: 5 parallel tasks (T027-T031)
- **Phase 6**: 10 parallel tasks (all marked [P])

### Independent Test Criteria

- **User Story 1**: Server starts, accepts connections, forwards messages between publisher and subscriber
- **User Story 2**: Authentication works (correct credentials succeed, wrong credentials fail), ACL restricts topic access
- **User Story 3**: Management scripts work (add/remove users, add ACL rules), TLS certificates can be generated and used

### Suggested MVP Scope

**MVP = Phase 1 + Phase 2 + Phase 3 (User Story 1)**

This delivers a working MQTT test server that can:
- Start and stop reliably
- Accept MQTT connections
- Forward messages between publishers and subscribers
- Log all operations

This is sufficient for basic Android SDK testing without authentication.

---

## Notes

- [P] tasks = different files, no dependencies
- [Story] label maps task to specific user story for traceability
- Each user story should be independently completable and testable
- Manual testing using mosquitto_pub/mosquitto_sub tools
- Commit after each task or logical group
- Stop at any checkpoint to validate story independently
- Scripts should include error handling and user-friendly messages
- All scripts should be executable (chmod +x)
