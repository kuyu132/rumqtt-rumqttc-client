# MQTT 测试服务器

Mac 平台上的 MQTT 测试服务器，用于测试 Android MQTT 客户端 SDK。支持用户鉴权、ACL 访问控制和 TLS 加密连接。

## 功能特性

- ✅ 基础 MQTT 服务器（MQTT 3.1.1 和 5.0）
- ✅ 用户名密码认证
- ✅ ACL 访问控制列表
- ✅ TLS/SSL 加密连接（可选）
- ✅ 便捷的管理脚本工具
- ✅ 完整的日志记录

## 快速开始

### 1. 安装依赖

```bash
# 安装 Mosquitto（如果未安装）
./install.sh
```

### 2. 初始化配置

```bash
# 创建配置文件和默认用户
./setup.sh
```

这会创建：
- 配置文件 `config/mosquitto.conf`
- 默认测试用户：`testuser` / `testpass`
- ACL 文件 `config/acl`

### 3. 启动服务器

```bash
# 前台运行（查看日志）
./start.sh

# 后台运行（使用 nohup）
nohup ./start.sh > /dev/null 2>&1 &
```

### 4. 测试连接

在另一个终端窗口：

```bash
# 订阅主题
mosquitto_sub -h localhost -p 1883 -u testuser -P testpass -t test/topic

# 发布消息
mosquitto_pub -h localhost -p 1883 -u testuser -P testpass -t test/topic -m "Hello MQTT"
```

## 用户管理

### 添加用户

```bash
# 交互式添加用户
./add_user.sh

# 或指定用户名
./add_user.sh username
```

### 删除用户

```bash
./remove_user.sh username
```

### 配置 ACL 权限

```bash
# 添加 ACL 规则
./add_acl.sh username permission topic_pattern

# 示例：
./add_acl.sh testuser readwrite '#'              # 所有主题读写
./add_acl.sh sensor_user read 'sensor/#'         # 只能读取 sensor/ 下的主题
./add_acl.sh publisher write 'data/#'            # 只能发布到 data/ 主题
```

权限类型：
- `read` - 只读
- `write` - 只写
- `readwrite` - 读写

## TLS 配置

### 生成 TLS 证书

```bash
./generate_certs.sh
```

这会生成：
- `certs/ca.crt` - CA 证书
- `certs/server.crt` - 服务器证书
- `certs/server.key` - 服务器私钥

### 启用 TLS

1. 编辑 `config/mosquitto.conf`，取消 TLS listener 的注释：

```ini
listener 8883
cafile certs/ca.crt
certfile certs/server.crt
keyfile certs/server.key
require_certificate false
```

2. 重启服务器：

```bash
./restart.sh
```

3. 客户端连接时使用 CA 证书：

```bash
mosquitto_sub -h localhost -p 8883 -u testuser -P testpass \
    --cafile certs/ca.crt -t test/topic
```

## 服务器管理

### 启动服务器

```bash
./start.sh
```

### 停止服务器

```bash
./stop.sh
```

### 重启服务器

```bash
./restart.sh
```

## 项目结构

```
mqtt-test-server/
├── README.md              # 本文件
├── install.sh             # 安装脚本
├── setup.sh               # 配置脚本
├── start.sh               # 启动脚本
├── stop.sh                # 停止脚本
├── restart.sh             # 重启脚本
├── add_user.sh            # 添加用户脚本
├── remove_user.sh         # 删除用户脚本
├── add_acl.sh             # 添加 ACL 规则脚本
├── generate_certs.sh      # 生成 TLS 证书脚本
├── config/                # 配置目录
│   ├── mosquitto.conf     # Mosquitto 主配置文件
│   ├── passwd             # 用户密码文件
│   └── acl                # 访问控制列表文件
├── certs/                 # TLS 证书目录
│   ├── ca.crt
│   ├── server.crt
│   └── server.key
└── logs/                  # 日志目录
    └── mosquitto.log
```

## 配置说明

### 默认配置

- **端口**: 1883 (TCP), 8883 (TLS，需手动启用)
- **认证**: 必需（`allow_anonymous false`）
- **持久化**: 禁用（测试环境）
- **日志**: 文件 + 控制台输出

### 修改配置

编辑 `config/mosquitto.conf` 文件，然后重启服务器：

```bash
./restart.sh
```

## 故障排查

### 端口被占用

```bash
# 检查端口占用
lsof -i :1883

# 停止占用端口的进程
kill -9 <PID>
```

### 用户认证失败

1. 检查用户是否存在：
   ```bash
   cat config/passwd
   ```

2. 重新添加用户：
   ```bash
   ./add_user.sh username
   ```

3. 重启服务器：
   ```bash
   ./restart.sh
   ```

### 查看日志

```bash
# 实时查看日志
tail -f logs/mosquitto.log

# 查看最近 100 行
tail -n 100 logs/mosquitto.log
```

## Android SDK 集成示例

使用 `rumqtt-android` SDK 连接到此服务器：

```kotlin
val config = MqttConfig(
    brokerHost = "localhost",  // 或服务器 IP
    brokerPort = 1883,
    username = "testuser",
    password = "testpass",
    clientId = "android-client-001"
)

val client = MqttClient()
client.connect(config, object : ConnectionCallback {
    override fun onConnected() {
        // 连接成功
    }
    
    override fun onDisconnected() {
        // 断开连接
    }
    
    override fun onError(error: MqttError) {
        // 错误处理
    }
})
```

## 许可证

本项目使用与主项目相同的许可证。

## 相关文档

- [快速开始指南](../specs/002-mqtt-test-server/quickstart.md)
- [功能规格说明](../specs/002-mqtt-test-server/spec.md)
- [技术规划](../specs/002-mqtt-test-server/plan.md)
