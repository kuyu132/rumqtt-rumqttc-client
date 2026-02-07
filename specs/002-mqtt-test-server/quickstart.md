# Quick Start Guide: Mac MQTT 测试服务器

**Date**: 2026-02-06  
**Feature**: Mac MQTT 测试服务器

## 前置要求

- macOS 10.15+ (Catalina 或更高版本)
- Homebrew 已安装
- 终端访问权限

## 快速开始（5 分钟）

### 步骤 1: 安装 Mosquitto

```bash
# 安装 Mosquitto
brew install mosquitto

# 验证安装
mosquitto -h
```

### 步骤 2: 克隆/下载项目

```bash
cd /path/to/project
# 项目应该包含 mqtt-test-server/ 目录
```

### 步骤 3: 运行安装脚本

```bash
cd mqtt-test-server
chmod +x install.sh setup.sh
./install.sh
./setup.sh
```

### 步骤 4: 启动服务器

```bash
./start.sh
```

### 步骤 5: 测试连接

在另一个终端窗口：

```bash
# 订阅主题
mosquitto_sub -h localhost -p 1883 -u testuser -P testpass -t test/topic

# 发布消息（新开一个终端）
mosquitto_pub -h localhost -p 1883 -u testuser -P testpass -t test/topic -m "Hello MQTT"
```

如果订阅终端收到 "Hello MQTT" 消息，说明服务器运行正常！

---

## 详细安装步骤

### 1. 安装 Mosquitto

```bash
# 检查 Homebrew 是否已安装
which brew

# 如果未安装，先安装 Homebrew
/bin/bash -c "$(curl -fsSL https://raw.githubusercontent.com/Homebrew/install/HEAD/install.sh)"

# 安装 Mosquitto
brew install mosquitto

# 验证安装
mosquitto -h
```

**预期输出**: 显示 Mosquitto 帮助信息

### 2. 项目设置

```bash
# 进入项目目录
cd mqtt-test-server

# 运行安装脚本（创建目录结构）
./install.sh

# 运行配置脚本（创建配置文件和默认用户）
./setup.sh
```

**setup.sh 会**:
- 创建配置文件目录结构
- 生成默认的 `mosquitto.conf`
- 创建默认测试用户（用户名: `testuser`, 密码: `testpass`）
- 配置基本的 ACL 规则

### 3. 配置用户（可选）

如果需要添加更多用户：

```bash
# 添加用户（交互式输入密码）
./add_user.sh username

# 或使用 mosquitto_passwd 直接添加
mosquitto_passwd config/passwd username
```

### 4. 配置 ACL（可选）

编辑 `config/acl` 文件添加权限规则：

```
user username
topic readwrite topic/pattern
```

### 5. 启动服务器

```bash
# 前台运行（查看日志）
./start.sh

# 或后台运行
./start.sh -d

# 或使用 systemd/launchd（如果配置了）
brew services start mosquitto
```

### 6. 验证服务器运行

```bash
# 检查进程
ps aux | grep mosquitto

# 检查端口监听
lsof -i :1883

# 查看日志
tail -f logs/mosquitto.log
```

---

## 测试场景

### 场景 1: 基本发布订阅

**终端 1 - 订阅**:
```bash
mosquitto_sub -h localhost -p 1883 -u testuser -P testpass -t sensor/temperature
```

**终端 2 - 发布**:
```bash
mosquitto_pub -h localhost -p 1883 -u testuser -P testpass -t sensor/temperature -m "25.5"
```

**预期**: 终端 1 显示 "25.5"

### 场景 2: 测试 QoS

**QoS 0** (最多一次):
```bash
mosquitto_pub -h localhost -p 1883 -u testuser -P testpass -t test/topic -m "QoS 0" -q 0
```

**QoS 1** (至少一次):
```bash
mosquitto_pub -h localhost -p 1883 -u testuser -P testpass -t test/topic -m "QoS 1" -q 1
```

**QoS 2** (恰好一次):
```bash
mosquitto_pub -h localhost -p 1883 -u testuser -P testpass -t test/topic -m "QoS 2" -q 2
```

### 场景 3: 测试保留消息

**发布保留消息**:
```bash
mosquitto_pub -h localhost -p 1883 -u testuser -P testpass -t sensor/status -m "online" -r
```

**新客户端订阅** (应该立即收到 "online"):
```bash
mosquitto_sub -h localhost -p 1883 -u testuser -P testpass -t sensor/status
```

### 场景 4: 测试 ACL 权限

**创建只读用户**:
```bash
# 添加用户
./add_user.sh readonly_user

# 编辑 config/acl，添加规则
# user readonly_user
# topic read sensor/#
```

**测试发布（应该失败）**:
```bash
mosquitto_pub -h localhost -p 1883 -u readonly_user -P password -t sensor/data -m "test"
# 预期: 连接被拒绝或发布失败
```

**测试订阅（应该成功）**:
```bash
mosquitto_sub -h localhost -p 1883 -u readonly_user -P password -t sensor/#
# 预期: 可以订阅并接收消息
```

### 场景 5: 测试 TLS 连接

**生成证书** (如果尚未生成):
```bash
./generate_certs.sh
```

**使用 TLS 连接**:
```bash
# 订阅（TLS）
mosquitto_sub -h localhost -p 8883 -u testuser -P testpass -t test/topic --cafile certs/ca.crt

# 发布（TLS）
mosquitto_pub -h localhost -p 8883 -u testuser -P testpass -t test/topic -m "TLS message" --cafile certs/ca.crt
```

---

## 使用 Android SDK 测试

### 连接配置

```kotlin
val config = MqttConfig(
    broker = "your-mac-ip-address",  // 例如: "192.168.1.100"
    port = 1883,
    clientId = "android-test-client",
    username = "testuser",
    password = "testpass",
    protocolVersion = ProtocolVersion.MQTT_3_1_1
)
```

### 查找 Mac IP 地址

```bash
# 方法 1: 使用 ifconfig
ifconfig | grep "inet " | grep -v 127.0.0.1

# 方法 2: 使用系统偏好设置
# 系统偏好设置 > 网络 > 查看 IP 地址
```

### 防火墙配置

确保 Mac 防火墙允许 MQTT 端口：

```bash
# 检查防火墙状态
sudo /usr/libexec/ApplicationFirewall/socketfilterfw --getglobalstate

# 如果需要，允许 Mosquitto 通过防火墙
sudo /usr/libexec/ApplicationFirewall/socketfilterfw --add /opt/homebrew/opt/mosquitto/sbin/mosquitto
sudo /usr/libexec/ApplicationFirewall/socketfilterfw --unblockapp /opt/homebrew/opt/mosquitto/sbin/mosquitto
```

---

## 常见问题

### Q: 端口 1883 已被占用

**A**: 修改 `config/mosquitto.conf` 中的端口号：
```ini
listener 1884  # 使用其他端口
```

### Q: 连接被拒绝

**A**: 检查：
1. 服务器是否正在运行: `ps aux | grep mosquitto`
2. 用户名密码是否正确
3. `allow_anonymous` 是否设置为 `false`（需要认证）
4. 防火墙是否阻止连接

### Q: 无法发布消息

**A**: 检查 ACL 配置，确保用户有 `write` 或 `readwrite` 权限

### Q: 日志文件在哪里？

**A**: 默认在 `logs/mosquitto.log`，也可以在 `config/mosquitto.conf` 中配置

### Q: 如何停止服务器？

**A**: 
```bash
# 如果前台运行，按 Ctrl+C
# 如果后台运行
./stop.sh

# 或
pkill mosquitto
```

---

## 下一步

- 查看 `config/mosquitto.conf` 了解所有配置选项
- 阅读 [Mosquitto 官方文档](https://mosquitto.org/documentation/)
- 配置 TLS 证书用于安全连接测试
- 设置多个用户和复杂的 ACL 规则进行权限测试
