# Feature Specification: Mac MQTT 测试服务器

**Feature Branch**: `002-mqtt-test-server`  
**Created**: 2026-02-06  
**Status**: Draft  
**Input**: User description: "在mac上搭建mqtt测试服务器，用来接收和发送数据，需要有鉴权"

## Clarifications

### Session 2026-02-06

- Q: 是否需要预配置默认测试用户？ → A: 预配置一个默认测试用户（用户名：testuser，密码：testpass），便于快速开始测试
- Q: 用户管理方式是什么？ → A: 提供命令行脚本工具（add_user.sh, remove_user.sh）管理用户，同时支持手动编辑配置文件
- Q: 日志文件管理策略是什么？ → A: 日志文件自动轮转，保留最近 7 天的日志，单个文件最大 10MB
- Q: 配置热重载支持是什么？ → A: 配置更改需要重启服务器生效，但提供快速重启脚本（restart.sh）
- Q: TLS 证书生成方式是什么？ → A: 提供自动生成脚本（generate_certs.sh），同时支持使用已有证书

## User Scenarios & Testing *(mandatory)*

### User Story 1 - 搭建基础 MQTT 服务器 (Priority: P1)

开发者需要在 Mac 上快速搭建一个 MQTT 测试服务器，能够接收和发送 MQTT 消息，用于测试 Android MQTT 客户端 SDK。服务器应该能够快速启动，配置简单，并且支持标准的 MQTT 协议。

**Why this priority**: 这是测试 Android MQTT SDK 的基础设施。没有测试服务器，无法验证客户端功能是否正常工作。基础服务器功能是后续添加鉴权等高级功能的前提。

**Independent Test**: 可以通过启动服务器，使用 MQTT 客户端工具（如 mosquitto_pub/mosquitto_sub）连接到服务器，成功发布和订阅消息来验证。这个测试不依赖于鉴权功能。

**Acceptance Scenarios**:

1. **Given** Mac 系统已安装必要的依赖，**When** 执行服务器启动命令，**Then** MQTT 服务器能够成功启动并监听指定端口（默认 1883）
2. **Given** MQTT 服务器正在运行，**When** 客户端连接到服务器并发布消息到主题，**Then** 服务器能够接收消息并存储/转发
3. **Given** MQTT 服务器正在运行，**When** 客户端订阅主题并发布消息到该主题，**Then** 订阅的客户端能够接收到消息
4. **Given** MQTT 服务器正在运行，**When** 客户端断开连接，**Then** 服务器能够正确处理连接断开并清理资源

---

### User Story 2 - 实现用户鉴权功能 (Priority: P2)

开发者需要为 MQTT 测试服务器添加用户鉴权功能，支持用户名密码认证，确保只有授权的客户端能够连接和发布/订阅消息。这对于测试 Android SDK 的 TLS 和鉴权功能至关重要。

**Why this priority**: 鉴权是生产环境 MQTT 服务器的基本安全要求。Android SDK 需要测试 TLS 连接和鉴权功能，因此测试服务器必须支持这些功能。

**Independent Test**: 可以通过配置用户名密码，尝试使用正确和错误的凭据连接服务器，验证只有正确凭据能够成功连接来测试。这个测试独立于其他高级功能。

**Acceptance Scenarios**:

1. **Given** MQTT 服务器已配置用户密码文件，**When** 客户端使用正确的用户名和密码连接，**Then** 服务器允许连接
2. **Given** MQTT 服务器已配置用户密码文件，**When** 客户端使用错误的用户名或密码连接，**Then** 服务器拒绝连接并返回认证失败错误
3. **Given** MQTT 服务器已配置用户权限（ACL），**When** 用户尝试发布到未授权的主题，**Then** 服务器拒绝发布操作
4. **Given** MQTT 服务器已配置用户权限（ACL），**When** 用户尝试订阅未授权的主题，**Then** 服务器拒绝订阅操作

---

### User Story 3 - 提供便捷的配置和管理工具 (Priority: P3)

开发者需要能够方便地配置服务器参数（端口、日志级别、数据持久化等），查看服务器状态和连接信息，以及管理用户和权限。这提高了测试效率和使用体验。

**Why this priority**: 虽然基础功能更重要，但良好的配置和管理工具能够显著提高开发效率，特别是在需要频繁修改配置进行不同测试场景时。

**Independent Test**: 可以通过修改配置文件，重启服务器，验证配置生效来测试。可以通过查看日志或状态接口验证服务器运行状态。

**Acceptance Scenarios**:

1. **Given** 服务器配置文件存在，**When** 修改端口号并重启服务器，**Then** 服务器在新端口上监听
2. **Given** 服务器正在运行，**When** 查看服务器日志，**Then** 能够看到连接、消息发布/订阅等操作记录
3. **Given** 服务器正在运行，**When** 添加新用户到密码文件并重启服务器，**Then** 新用户能够成功连接并使用

---

### Edge Cases

- 当多个客户端同时连接到服务器时，服务器如何处理并发连接？
- 当客户端发送格式错误的 MQTT 消息时，服务器如何处理？
- 当服务器磁盘空间不足时，持久化消息如何处理？
- 当客户端使用无效的客户端 ID 连接时，服务器如何处理？
- 当客户端发送超大消息时，服务器如何处理（消息大小限制）？
- 当网络突然断开时，服务器如何清理断开的连接？

## Requirements *(mandatory)*

### Functional Requirements

- **FR-001**: 服务器 MUST 支持 MQTT 3.1.1 协议
- **FR-002**: 服务器 MUST 支持标准的 MQTT 消息发布和订阅功能
- **FR-003**: 服务器 MUST 支持用户名密码认证
- **FR-003a**: 服务器 MUST 预配置一个默认测试用户（用户名：testuser，密码：testpass），具有对所有主题的读写权限，便于快速开始测试
- **FR-004**: 服务器 MUST 支持访问控制列表（ACL）来控制用户对主题的访问权限
- **FR-005**: 服务器 MUST 提供配置文件来设置端口、日志级别等参数
- **FR-005a**: 服务器 MUST 提供命令行脚本工具（add_user.sh, remove_user.sh, add_acl.sh）来管理用户和权限，同时支持手动编辑配置文件
- **FR-005b**: 服务器 MUST 提供快速重启脚本（restart.sh），配置更改后需要重启服务器才能生效
- **FR-006**: 服务器 MUST 支持持久化会话（可选，用于测试持久化功能）
- **FR-007**: 服务器 MUST 记录连接、断开、消息发布/订阅等操作日志
- **FR-007a**: 日志文件 MUST 自动轮转，保留最近 7 天的日志，单个文件最大 10MB，防止日志文件无限增长
- **FR-008**: 服务器 MUST 支持 TLS/SSL 加密连接（用于测试 Android SDK 的 TLS 功能）
- **FR-008a**: 项目 MUST 提供自动生成 TLS 证书的脚本（generate_certs.sh），同时支持用户使用已有证书

### Key Entities *(include if feature involves data)*

- **MQTT 服务器**: 核心服务实体，负责处理客户端连接、消息路由、鉴权等
- **用户账户**: 包含用户名、密码哈希、权限列表
- **访问控制规则（ACL）**: 定义用户对特定主题的读写权限
- **MQTT 消息**: 包含主题、载荷、QoS、保留标志等属性
- **客户端连接**: 包含客户端 ID、连接状态、订阅的主题列表

## Success Criteria *(mandatory)*

### Measurable Outcomes

- **SC-001**: 服务器能够在 Mac 上成功启动，启动时间 < 5 秒
- **SC-002**: 服务器能够同时处理至少 100 个并发客户端连接
- **SC-003**: 服务器消息吞吐量至少达到 1000 条消息/秒
- **SC-004**: 配置用户和权限后，能够在 30 秒内完成测试客户端连接验证
- **SC-005**: 服务器日志能够清晰记录所有关键操作，便于调试和问题排查
