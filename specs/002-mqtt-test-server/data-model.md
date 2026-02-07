# Data Model: Mac MQTT 测试服务器

**Date**: 2026-02-06  
**Feature**: Mac MQTT 测试服务器

## Entities

### 1. MQTT Server Configuration

**Description**: MQTT 服务器的主配置实体，定义服务器的基本运行参数。

**Attributes**:
- `listener_port` (Integer): TCP 监听端口，默认 1883
- `listener_tls_port` (Integer, Optional): TLS 监听端口，默认 8883
- `allow_anonymous` (Boolean): 是否允许匿名连接，默认 false（需要认证）
- `persistence` (Boolean): 是否启用消息持久化，默认 false
- `persistence_location` (String, Optional): 持久化文件存储路径
- `log_dest` (Array[String]): 日志输出目标，可选值：["file", "stdout", "stderr"]
- `log_file` (String, Optional): 日志文件路径
- `log_type` (Array[String]): 日志级别，可选值：["error", "warning", "notice", "information", "all"]
- `max_connections` (Integer, Optional): 最大并发连接数，默认无限制
- `max_inflight_messages` (Integer, Optional): 最大飞行中消息数，默认 20
- `max_queued_messages` (Integer, Optional): 最大队列消息数，默认 1000

**Relationships**:
- 引用 `PasswordFile`: 通过 `password_file` 路径
- 引用 `ACLFile`: 通过 `acl_file` 路径
- 引用 `TLSCertificates`: 通过证书文件路径

**Validation Rules**:
- `listener_port` 必须在 1-65535 范围内
- `listener_tls_port` 如果设置，必须在 1-65535 范围内，且不能与 `listener_port` 相同
- `log_file` 如果设置，必须指向可写的文件路径

---

### 2. User Account

**Description**: MQTT 用户账户实体，包含用户名和密码哈希。

**Attributes**:
- `username` (String): 用户名，必须唯一
- `password_hash` (String): 密码哈希（由 mosquitto_passwd 生成）
- `created_at` (DateTime, Optional): 创建时间（用于审计）

**Relationships**:
- 关联多个 `ACLRule`: 一个用户可以有多个 ACL 规则

**Validation Rules**:
- `username` 不能为空，不能包含特殊字符（建议只使用字母数字和下划线）
- `password_hash` 必须是有效的 Mosquitto 密码哈希格式

**Storage**: 存储在密码文件中，格式：
```
username:password_hash
```

---

### 3. ACL Rule

**Description**: 访问控制规则，定义用户对特定主题的访问权限。

**Attributes**:
- `username` (String): 关联的用户名
- `topic_pattern` (String): 主题模式（支持通配符 # 和 +）
- `permission` (Enum): 权限类型
  - `read`: 允许订阅（接收消息）
  - `write`: 允许发布（发送消息）
  - `readwrite`: 允许订阅和发布

**Relationships**:
- 关联 `UserAccount`: 通过 `username`

**Validation Rules**:
- `topic_pattern` 必须符合 MQTT 主题命名规范
- `permission` 必须是有效的权限类型
- 通配符 `#` 只能出现在主题末尾
- 通配符 `+` 只能替代单级主题

**Storage**: 存储在 ACL 文件中，格式：
```
user username
topic readwrite topic/pattern
```

**Examples**:
```
# 用户 admin 可以访问所有主题
user admin
topic readwrite #

# 用户 sensor_user 只能读取 sensor/ 下的主题
user sensor_user
topic read sensor/#

# 用户 publisher 只能发布到 data/ 主题
user publisher
topic write data/#
```

---

### 4. TLS Certificate

**Description**: TLS/SSL 证书配置实体。

**Attributes**:
- `ca_certificate` (String): CA 证书文件路径
- `server_certificate` (String): 服务器证书文件路径
- `server_key` (String): 服务器私钥文件路径
- `require_certificate` (Boolean): 是否要求客户端证书，默认 false
- `certificate_chain` (String, Optional): 证书链文件路径

**Relationships**:
- 被 `MQTT Server Configuration` 引用

**Validation Rules**:
- 所有证书文件路径必须存在且可读
- 私钥文件必须有适当的权限保护（600）
- 证书和私钥必须匹配

---

### 5. MQTT Message

**Description**: MQTT 消息实体（运行时数据，不持久化到配置文件）。

**Attributes**:
- `topic` (String): 消息主题
- `payload` (Bytes): 消息载荷（二进制数据）
- `qos` (Integer): 服务质量等级（0, 1, 2）
- `retain` (Boolean): 是否保留消息
- `message_id` (Integer, Optional): 消息 ID（QoS > 0 时）
- `timestamp` (DateTime): 消息时间戳
- `client_id` (String): 发布消息的客户端 ID

**Relationships**:
- 关联 `UserAccount`: 通过发布消息的用户

**Validation Rules**:
- `topic` 必须符合 MQTT 主题命名规范
- `qos` 必须是 0、1 或 2
- `payload` 大小不能超过服务器配置的最大消息大小

---

### 6. Client Connection

**Description**: 客户端连接实体（运行时数据）。

**Attributes**:
- `client_id` (String): 客户端唯一标识符
- `username` (String, Optional): 连接用户名（如果使用认证）
- `connected_at` (DateTime): 连接时间
- `remote_address` (String): 客户端 IP 地址和端口
- `keep_alive` (Integer): 心跳间隔（秒）
- `clean_session` (Boolean): 是否使用干净会话
- `subscribed_topics` (Array[String]): 已订阅的主题列表

**Relationships**:
- 关联 `UserAccount`: 通过 `username`（如果使用认证）

**Validation Rules**:
- `client_id` 不能为空
- `keep_alive` 必须 > 0

---

## State Transitions

### User Account Lifecycle

```
[不存在] --创建用户--> [已创建] --添加到密码文件--> [激活] --删除用户--> [已删除]
```

### Client Connection Lifecycle

```
[断开] --连接请求--> [认证中] --认证成功--> [已连接] --订阅主题--> [已订阅]
                                                      |
                                                      --发布消息--> [发布中]
                                                      |
                                                      --断开请求--> [断开中] --清理--> [断开]
```

---

## Data Storage

### Configuration Files

1. **mosquitto.conf**: 主配置文件（INI 格式）
2. **passwd**: 用户密码文件（文本格式，每行一个用户）
3. **acl**: 访问控制列表文件（文本格式，按用户分组）

### Runtime Data

1. **连接信息**: 内存中维护，不持久化
2. **保留消息**: 如果启用持久化，存储在磁盘
3. **订阅信息**: 如果使用持久化会话，存储在磁盘

---

## Validation Summary

- 所有配置文件路径必须存在且可读
- 用户名必须唯一
- 主题模式必须符合 MQTT 规范
- 端口号必须在有效范围内
- 证书文件必须有效且匹配
