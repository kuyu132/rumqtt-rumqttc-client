# Configuration File Format Contract

**Date**: 2026-02-06  
**Feature**: Mac MQTT 测试服务器

## mosquitto.conf Format

### File Format

- **Format**: INI-style configuration file
- **Encoding**: UTF-8
- **Comments**: Lines starting with `#` are comments
- **Sections**: Optional, not commonly used in Mosquitto
- **Key-Value Pairs**: `key value` or `key = value`

### Required Configuration Keys

```ini
# 监听端口
listener 1883

# 认证配置
allow_anonymous false
password_file /path/to/passwd
acl_file /path/to/acl

# 日志配置
log_dest file /path/to/logs/mosquitto.log
log_dest stdout
log_type all
log_timestamp true
```

### Optional Configuration Keys

```ini
# TLS 配置
listener 8883
cafile /path/to/certs/ca.crt
certfile /path/to/certs/server.crt
keyfile /path/to/certs/server.key
require_certificate false

# 持久化配置
persistence true
persistence_location /path/to/data

# 性能限制
max_connections 100
max_inflight_messages 20
max_queued_messages 1000

# 消息大小限制
message_size_limit 262144  # 256 KB
```

### Configuration Validation Rules

1. **Port Numbers**: 必须在 1-65535 范围内
2. **File Paths**: 必须存在且可读（密码文件、ACL 文件、证书文件）
3. **Directory Paths**: 必须存在且可写（日志目录、持久化目录）
4. **Boolean Values**: 必须是 `true` 或 `false`
5. **Numeric Values**: 必须是有效的整数或浮点数

---

## Password File Format

### File Format

- **Format**: Plain text, one entry per line
- **Encoding**: UTF-8
- **Structure**: `username:password_hash`

### Example

```
admin:$7$101$...
testuser:$7$101$...
sensor_user:$7$101$...
```

### Password Hash Generation

使用 `mosquitto_passwd` 工具生成：

```bash
# 创建新密码文件（-c 创建，会覆盖现有文件）
mosquitto_passwd -c /path/to/passwd username

# 添加用户到现有文件
mosquitto_passwd /path/to/passwd username

# 删除用户
mosquitto_passwd -D /path/to/passwd username
```

### Hash Algorithm

- Mosquitto 使用 PBKDF2 算法生成密码哈希
- 哈希格式：`$7$rounds$salt$hash`
- 不支持明文密码

### Validation Rules

1. 每行格式必须正确：`username:hash`
2. 用户名不能包含 `:` 字符
3. 哈希必须是有效的 Mosquitto 哈希格式
4. 用户名必须唯一

---

## ACL File Format

### File Format

- **Format**: Plain text, grouped by user
- **Encoding**: UTF-8
- **Structure**: 
  - `user username` - 开始用户规则组
  - `topic permission topic_pattern` - 定义权限规则

### Example

```
# 管理员可以访问所有主题
user admin
topic readwrite #

# 传感器用户只能读取传感器主题
user sensor_user
topic read sensor/#
topic read sensor/+/data

# 发布者只能发布到数据主题
user publisher
topic write data/#
topic write status/+
```

### Permission Types

- `read`: 允许订阅（接收消息）
- `write`: 允许发布（发送消息）
- `readwrite`: 允许订阅和发布

### Topic Patterns

- **Literal**: 完全匹配，如 `sensor/temperature`
- **Single-level wildcard `+`**: 匹配单级，如 `sensor/+` 匹配 `sensor/temperature` 但不匹配 `sensor/data/temperature`
- **Multi-level wildcard `#`**: 匹配多级，只能出现在末尾，如 `sensor/#` 匹配所有以 `sensor/` 开头的主题

### Validation Rules

1. `user` 指令后必须跟有效的用户名
2. `topic` 指令格式：`topic permission pattern`
3. 权限必须是 `read`、`write` 或 `readwrite`
4. 主题模式必须符合 MQTT 主题命名规范
5. 通配符 `#` 只能出现在主题末尾
6. 通配符 `+` 不能出现在主题开头或末尾（除非是单级主题）

### ACL Evaluation

- 按顺序匹配规则
- 第一个匹配的规则决定权限
- 如果没有匹配的规则，默认拒绝访问
- 可以使用多个规则定义不同主题的权限

---

## Certificate File Format

### File Format

- **Format**: PEM (Privacy-Enhanced Mail) format
- **Encoding**: Base64 encoded DER
- **File Extensions**: `.crt` (certificate), `.key` (private key)

### Certificate Files

1. **CA Certificate** (`ca.crt`):
   - X.509 certificate
   - 用于验证客户端证书（如果启用客户端证书认证）

2. **Server Certificate** (`server.crt`):
   - X.509 certificate
   - 由 CA 签名
   - 用于 TLS 握手

3. **Server Private Key** (`server.key`):
   - RSA or ECDSA private key
   - 必须与服务器证书匹配
   - 文件权限应该是 600（仅所有者可读）

### Certificate Validation

1. 证书文件必须是有效的 PEM 格式
2. 私钥必须与证书匹配
3. 证书必须在有效期内
4. 证书链必须完整（如果使用中间证书）

---

## Configuration File Locations

### Default Locations (Homebrew Installation)

- **Apple Silicon Mac**: `/opt/homebrew/etc/mosquitto/`
- **Intel Mac**: `/usr/local/etc/mosquitto/`

### Project Structure

```
mqtt-test-server/
├── config/
│   ├── mosquitto.conf    # 主配置文件
│   ├── passwd            # 密码文件
│   └── acl               # ACL 文件
├── certs/                # 证书目录
└── logs/                 # 日志目录
```

### Configuration File Paths

- **mosquitto.conf**: `mqtt-test-server/config/mosquitto.conf`
- **password_file**: `mqtt-test-server/config/passwd`
- **acl_file**: `mqtt-test-server/config/acl`
- **log_file**: `mqtt-test-server/logs/mosquitto.log`
- **persistence_location**: `mqtt-test-server/data/` (可选)
- **certificate files**: `mqtt-test-server/certs/`

---

## Configuration Management API

### Scripts Interface

1. **setup.sh**: 初始化配置
   - 创建配置文件目录
   - 生成默认配置文件
   - 创建必要的目录结构

2. **add_user.sh**: 添加用户
   - 参数：用户名
   - 交互式输入密码
   - 更新密码文件

3. **remove_user.sh**: 删除用户
   - 参数：用户名
   - 从密码文件删除
   - 从 ACL 文件删除相关规则

4. **add_acl.sh**: 添加 ACL 规则
   - 参数：用户名、权限、主题模式
   - 追加到 ACL 文件

5. **generate_certs.sh**: 生成 TLS 证书
   - 生成 CA 证书
   - 生成服务器证书
   - 设置正确的文件权限

### Configuration Validation

- **validate_config.sh**: 验证配置文件
  - 检查文件路径是否存在
  - 验证配置格式
  - 检查端口冲突
  - 验证证书有效性
