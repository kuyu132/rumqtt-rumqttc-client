# Research: Mac MQTT 测试服务器

**Date**: 2026-02-06  
**Feature**: Mac MQTT 测试服务器  
**Status**: Complete

## Research Questions & Answers

### Q1: Mosquitto 安装方式

**Question**: 在 Mac 上安装 Mosquitto 的最佳方式是什么？

**Decision**: 使用 Homebrew 安装 Mosquitto

**Rationale**:
- Homebrew 是 Mac 上最流行的包管理器，安装简单
- 提供预编译的二进制包，无需编译
- 自动处理依赖关系（OpenSSL、libwebsockets 等）
- 当前稳定版本：2.0.22
- 支持 Apple Silicon 和 Intel Mac

**Alternatives Considered**:
- 源码编译：需要手动处理依赖，编译时间长，不推荐
- Docker：增加了复杂性，对于本地测试服务器不必要

**Installation Command**:
```bash
brew install mosquitto
```

**Configuration Location**:
- 配置文件：`/opt/homebrew/etc/mosquitto/mosquitto.conf` (Apple Silicon) 或 `/usr/local/etc/mosquitto/mosquitto.conf` (Intel)
- 可执行文件：`/opt/homebrew/opt/mosquitto/sbin/mosquitto`

---

### Q2: MQTT 协议版本支持

**Question**: 是否需要支持 MQTT 5.0？还是仅支持 MQTT 3.1.1？

**Decision**: 主要支持 MQTT 3.1.1，Mosquitto 2.0+ 默认支持 MQTT 5.0（向后兼容）

**Rationale**:
- Android SDK 当前主要支持 MQTT 3.1.1
- Mosquitto 2.0+ 同时支持 MQTT 3.1.1 和 MQTT 5.0，向后兼容
- 测试服务器应该支持两个版本，以便未来测试 MQTT 5.0 功能
- 默认配置即可同时支持两个版本

**Configuration**:
- 无需特殊配置，Mosquitto 2.0+ 默认同时支持 MQTT 3.1.1 和 MQTT 5.0
- 客户端连接时自动协商协议版本

---

### Q3: 消息持久化

**Question**: 是否需要持久化消息存储？还是仅内存存储？

**Decision**: 支持可选的消息持久化，默认使用内存存储（适合测试）

**Rationale**:
- 测试服务器主要用于功能测试，不需要长期存储消息
- 内存存储性能更好，适合高频测试
- 但保留消息（retained messages）应该持久化，这是 MQTT 标准行为
- 提供配置选项，允许用户选择是否启用持久化

**Configuration**:
- `persistence false`: 仅内存存储（默认，适合测试）
- `persistence true`: 启用文件持久化（适合需要保留消息的场景）
- `persistence_location`: 指定持久化文件位置

---

### Q4: WebSocket 支持

**Question**: 是否需要 WebSocket 支持？还是仅 TCP 连接？

**Decision**: 仅支持 TCP 连接（标准 MQTT），不启用 WebSocket

**Rationale**:
- Android SDK 使用标准 TCP MQTT 连接
- WebSocket 主要用于 Web 应用，测试服务器不需要
- 减少配置复杂性
- 如果未来需要，可以轻松添加 WebSocket 监听器

**Configuration**:
- 仅配置标准 TCP 端口（1883）
- 不配置 WebSocket 端口（通常 9001）

---

### Q5: 集群/高可用

**Question**: 是否需要集群/高可用？还是单机即可？

**Decision**: 单机部署即可

**Rationale**:
- 测试服务器主要用于本地开发和测试
- 单机部署简单，易于配置和维护
- 性能足够满足测试需求（100+ 并发连接）
- 如果未来需要高可用，可以基于当前配置扩展

---

### Q6: 用户认证配置

**Question**: 如何配置用户名密码认证和 ACL？

**Decision**: 使用密码文件和 ACL 文件

**Rationale**:
- Mosquitto 标准认证方式
- 配置简单，易于管理
- 支持密码哈希（使用 mosquitto_passwd 工具）
- ACL 文件支持主题级别的权限控制

**Configuration Steps**:

1. **创建密码文件**:
```bash
mosquitto_passwd -c /path/to/passwd username
# 输入密码，会生成哈希
```

2. **添加更多用户**:
```bash
mosquitto_passwd /path/to/passwd another_user
```

3. **创建 ACL 文件** (`/path/to/acl`):
```
# 用户 username 可以读写所有主题
user username
topic readwrite #

# 用户 another_user 只能读取 sensor/ 主题
user another_user
topic read sensor/#
```

4. **在 mosquitto.conf 中配置**:
```
allow_anonymous false
password_file /path/to/passwd
acl_file /path/to/acl
```

---

### Q7: TLS/SSL 配置

**Question**: 如何配置 TLS/SSL 加密连接？

**Decision**: 支持 TLS，使用自签名证书（适合测试）

**Rationale**:
- Android SDK 需要测试 TLS 连接功能
- 自签名证书足够用于测试环境
- 可以使用 OpenSSL 生成证书
- 生产环境可以使用 CA 签名的证书

**Certificate Generation**:
```bash
# 生成 CA 私钥
openssl genrsa -out ca.key 2048

# 生成 CA 证书
openssl req -new -x509 -days 3650 -key ca.key -out ca.crt

# 生成服务器私钥
openssl genrsa -out server.key 2048

# 生成服务器证书请求
openssl req -new -out server.csr -key server.key

# 生成服务器证书
openssl x509 -req -in server.csr -CA ca.crt -CAkey ca.key -CAcreateserial -out server.crt -days 3650
```

**Configuration**:
```
listener 8883
cafile /path/to/ca.crt
certfile /path/to/server.crt
keyfile /path/to/server.key
require_certificate false  # 测试环境不需要客户端证书
```

---

### Q8: 日志配置

**Question**: 如何配置日志以便调试和监控？

**Decision**: 配置文件日志和控制台日志

**Rationale**:
- 文件日志便于长期查看和问题排查
- 控制台日志便于实时监控
- 支持不同日志级别（error, warning, notice, information, all）

**Configuration**:
```
log_dest file /path/to/logs/mosquitto.log
log_dest stdout
log_type error
log_type warning
log_type notice
log_type information
log_timestamp true
```

---

## Technical Decisions Summary

| 决策项 | 选择 | 理由 |
|--------|------|------|
| 安装方式 | Homebrew | 简单、可靠、自动处理依赖 |
| MQTT 版本 | MQTT 3.1.1 + 5.0 | Mosquitto 2.0+ 默认支持，向后兼容 |
| 消息持久化 | 可选（默认关闭） | 测试环境不需要，但保留配置选项 |
| WebSocket | 不支持 | Android SDK 不需要 |
| 部署方式 | 单机 | 测试环境足够 |
| 认证方式 | 密码文件 + ACL | 标准、简单、灵活 |
| TLS | 支持（自签名证书） | 测试 TLS 功能必需 |
| 日志 | 文件 + 控制台 | 便于调试和监控 |

## Dependencies

- **Mosquitto**: 2.0.22+ (通过 Homebrew)
- **OpenSSL**: 3.6.0+ (Mosquitto 依赖，通常系统自带)
- **libwebsockets**: 4.5.2+ (Mosquitto 依赖，Homebrew 自动安装)
- **cjson**: 1.7.19+ (Mosquitto 依赖，Homebrew 自动安装)

## Configuration Files Structure

```
mqtt-test-server/
├── config/
│   ├── mosquitto.conf      # 主配置文件
│   ├── passwd              # 用户密码文件（哈希）
│   └── acl                 # 访问控制列表
├── certs/                  # TLS 证书目录
│   ├── ca.crt             # CA 证书
│   ├── ca.key             # CA 私钥
│   ├── server.crt        # 服务器证书
│   └── server.key         # 服务器私钥
└── logs/                  # 日志目录
    └── mosquitto.log      # 服务器日志
```

## Next Steps

1. 创建配置文件模板
2. 编写安装和配置脚本
3. 编写启动/停止脚本
4. 创建用户管理脚本
5. 编写使用文档和快速开始指南
