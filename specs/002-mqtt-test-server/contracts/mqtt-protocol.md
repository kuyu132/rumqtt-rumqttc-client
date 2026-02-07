# MQTT Protocol Contract

**Date**: 2026-02-06  
**Feature**: Mac MQTT 测试服务器

## Protocol Version Support

### Supported Versions

- **MQTT 3.1.1** (Primary): 完全支持
- **MQTT 5.0** (Secondary): 支持（Mosquitto 2.0+ 默认支持）

### Protocol Negotiation

- 客户端连接时通过 CONNECT 消息指定协议版本
- 服务器根据客户端请求的版本响应
- 如果客户端请求不支持的版本，服务器发送 CONNACK 拒绝连接

---

## Connection Contract

### CONNECT Message

**Client → Server**

**Required Fields**:
- `protocol_name`: "MQTT" (MQTT 3.1.1) 或 "MQTT" (MQTT 5.0)
- `protocol_version`: 4 (MQTT 3.1.1) 或 5 (MQTT 5.0)
- `client_id`: 客户端唯一标识符（1-23 字符，MQTT 3.1.1）
- `clean_session`: 是否使用干净会话

**Optional Fields**:
- `username`: 用户名（如果启用认证）
- `password`: 密码（如果启用认证）
- `will_topic`: 遗嘱主题
- `will_message`: 遗嘱消息
- `will_qos`: 遗嘱 QoS
- `will_retain`: 遗嘱保留标志
- `keep_alive`: 心跳间隔（秒）

**Authentication**:
- 如果 `allow_anonymous false`，必须提供有效的 `username` 和 `password`
- 密码必须匹配密码文件中的哈希值
- 认证失败返回 CONNACK with return code 4 (Bad username or password)

### CONNACK Message

**Server → Client**

**Response Codes** (MQTT 3.1.1):
- `0`: Connection Accepted
- `1`: Connection Refused, unacceptable protocol version
- `2`: Connection Refused, identifier rejected
- `3`: Connection Refused, server unavailable
- `4`: Connection Refused, bad user name or password
- `5`: Connection Refused, not authorized

---

## Publish/Subscribe Contract

### PUBLISH Message

**Client → Server** (Publish)  
**Server → Client** (Forward)

**Fields**:
- `topic`: 消息主题（必须符合 ACL 规则）
- `payload`: 消息载荷（二进制数据）
- `qos`: 服务质量等级 (0, 1, 2)
- `retain`: 保留标志
- `message_id`: 消息 ID（QoS > 0 时必需）

**ACL Validation**:
- 发布前检查用户是否有 `write` 或 `readwrite` 权限
- 无权限返回错误，不发送消息

**QoS Handling**:
- **QoS 0**: 最多一次，不保证送达
- **QoS 1**: 至少一次，保证送达，可能重复
- **QoS 2**: 恰好一次，保证送达且不重复

### PUBACK Message (QoS 1)

**Server → Client** (响应 PUBLISH)

**Fields**:
- `message_id`: 对应的 PUBLISH 消息 ID

### PUBREC/PUBREL/PUBCOMP Messages (QoS 2)

**QoS 2 四步握手**:
1. Client → Server: PUBLISH (QoS 2)
2. Server → Client: PUBREC
3. Client → Server: PUBREL
4. Server → Client: PUBCOMP

### SUBSCRIBE Message

**Client → Server**

**Fields**:
- `message_id`: 消息 ID（必需）
- `topic_filters`: 主题过滤器列表，每个包含：
  - `topic`: 主题模式（支持通配符）
  - `qos`: 请求的 QoS 等级

**ACL Validation**:
- 订阅前检查用户是否有 `read` 或 `readwrite` 权限
- 无权限的主题过滤器被拒绝

**Topic Filters**:
- 支持单级通配符 `+`: 匹配单级主题
- 支持多级通配符 `#`: 匹配多级主题（只能出现在末尾）

**Examples**:
- `sensor/+`: 匹配 `sensor/temperature`, `sensor/humidity`，不匹配 `sensor/data/temperature`
- `sensor/#`: 匹配 `sensor/temperature`, `sensor/data/temperature` 等所有以 `sensor/` 开头的主题

### SUBACK Message

**Server → Client**

**Fields**:
- `message_id`: 对应的 SUBSCRIBE 消息 ID
- `return_codes`: 每个主题过滤器的返回码
  - `0-2`: 授予的 QoS 等级（可能低于请求的 QoS）
  - `128`: 订阅失败（通常由于 ACL 拒绝）

### UNSUBSCRIBE Message

**Client → Server**

**Fields**:
- `message_id`: 消息 ID
- `topic_filters`: 要取消订阅的主题过滤器列表

### UNSUBACK Message

**Server → Client**

**Fields**:
- `message_id`: 对应的 UNSUBSCRIBE 消息 ID

---

## Disconnect Contract

### DISCONNECT Message

**Client → Server**  
**Server → Client**

**Behavior**:
- 客户端发送 DISCONNECT 后立即关闭连接
- 服务器检测到连接断开后清理资源：
  - 清理会话（如果 clean_session = true）
  - 发送遗嘱消息（如果配置了遗嘱）
  - 通知其他客户端（如果适用）

---

## Error Handling

### Protocol Errors

- **格式错误**: 断开连接，不发送响应
- **协议版本不匹配**: CONNACK with return code 1
- **认证失败**: CONNACK with return code 4
- **授权失败**: 
  - 发布: 不发送消息，可能断开连接
  - 订阅: SUBACK with return code 128

### Network Errors

- **连接超时**: 如果 keep_alive 时间内无活动，断开连接
- **意外断开**: 清理资源，发送遗嘱（如果配置）

---

## Retained Messages

### Behavior

- 当消息的 `retain` 标志为 `true` 时，服务器保存该消息
- 新客户端订阅主题时，如果存在保留消息，立即接收
- 新的保留消息替换旧的保留消息
- 发送空载荷的保留消息可以清除保留消息

### Storage

- 如果 `persistence false`: 仅内存存储，服务器重启后丢失
- 如果 `persistence true`: 持久化到磁盘，服务器重启后保留

---

## Session Management

### Clean Session = true

- 连接断开后，服务器删除所有会话信息
- 包括订阅、未确认的消息等

### Clean Session = false

- 连接断开后，服务器保留会话信息
- 包括订阅、QoS 1/2 的未确认消息
- 客户端重连后恢复会话
- 需要 `persistence true` 才能跨服务器重启保留

---

## Performance Limits

### Default Limits

- **最大消息大小**: 默认无限制（可通过配置限制）
- **最大连接数**: 默认无限制（可通过 `max_connections` 配置）
- **最大飞行中消息**: 默认 20（可通过 `max_inflight_messages` 配置）
- **最大队列消息**: 默认 1000（可通过 `max_queued_messages` 配置）

### Recommended Limits for Testing

- **最大消息大小**: 256 KB（足够测试）
- **最大连接数**: 100（测试环境足够）
- **最大飞行中消息**: 20（默认值）
- **最大队列消息**: 1000（默认值）
