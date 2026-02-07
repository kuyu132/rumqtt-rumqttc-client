# Implementation Plan: Mac MQTT 测试服务器

**Branch**: `002-mqtt-test-server` | **Date**: 2026-02-06 | **Spec**: [spec.md](./spec.md)
**Input**: Feature specification from `/specs/002-mqtt-test-server/spec.md`

**Note**: This template is filled in by the `/speckit.plan` command. See `.specify/templates/commands/plan.md` for the execution workflow.

## Summary

在 Mac 上搭建一个功能完整的 MQTT 测试服务器，支持消息收发和用户鉴权功能。服务器将用于测试 Android MQTT SDK 的各种功能，包括连接管理、消息发布订阅、TLS 加密和鉴权等。技术方案：使用 Mosquitto MQTT Broker（最流行的开源 MQTT 服务器），通过 Homebrew 安装，配置用户密码文件和 ACL 文件实现鉴权。

## Technical Context

**Language/Version**: Shell/Bash（配置脚本），Mosquitto（C 实现）  
**Primary Dependencies**: 
- Mosquitto MQTT Broker（通过 Homebrew 安装）
- mosquitto_passwd（用于生成密码文件）
- OpenSSL（用于 TLS/SSL 支持，通常系统自带）

**Storage**: 
- 配置文件：文本文件（mosquitto.conf）
- 用户密码文件：文本文件（password file）
- ACL 文件：文本文件（acl file）
- 持久化数据：可选，使用文件系统存储（retained messages, subscriptions）

**Testing**: 
- 手动测试：使用 mosquitto_pub/mosquitto_sub 命令行工具
- 自动化测试：使用 MQTT 客户端库编写测试脚本（可选）

**Target Platform**: macOS（Intel/Apple Silicon）  
**Project Type**: Infrastructure/DevOps（服务器配置和部署脚本）  
**Performance Goals**: 
- 支持至少 100 个并发连接
- 消息吞吐量至少 1000 条/秒
- 启动时间 < 5 秒

**Constraints**: 
- 必须易于配置和启动
- 配置文件和脚本必须清晰易懂
- 必须支持标准的 MQTT 3.1.1 协议
- 必须支持用户名密码认证和 ACL

**Scale/Scope**: 
- 主要用于本地开发和测试
- 支持少量并发连接（< 100）
- 单机部署

## Constitution Check

*GATE: Must pass before Phase 0 research. Re-check after Phase 1 design.*

### 检查项目章程合规性

本项目是基础设施/测试工具，不涉及 Android SDK 开发，因此不直接受 Rumqtt Android SDK 项目章程约束。但需要确保：

1. **与 Android SDK 测试的兼容性**：服务器必须支持 Android SDK 所需的所有功能（MQTT 3.1.1、TLS、鉴权）
2. **易于使用**：配置和启动过程应该简单，便于快速搭建测试环境
3. **文档完善**：提供清晰的配置说明和使用文档

**Gate Status**: ✅ PASS - 基础设施项目，符合测试需求

## Project Structure

### Documentation (this feature)

```text
specs/002-mqtt-test-server/
├── plan.md              # This file (/speckit.plan command output)
├── research.md          # Phase 0 output (/speckit.plan command)
├── data-model.md        # Phase 1 output (/speckit.plan command)
├── quickstart.md        # Phase 1 output (/speckit.plan command)
├── contracts/           # Phase 1 output (/speckit.plan command)
└── tasks.md             # Phase 2 output (/speckit.tasks command - NOT created by /speckit.plan)
```

### Source Code (repository root)

```text
mqtt-test-server/
├── README.md                    # 项目说明和使用指南
├── install.sh                   # 安装脚本（安装 Mosquitto）
├── setup.sh                     # 配置脚本（创建配置文件和用户）
├── start.sh                     # 启动脚本
├── stop.sh                      # 停止脚本
├── config/
│   ├── mosquitto.conf           # Mosquitto 主配置文件
│   ├── passwd                   # 用户密码文件
│   └── acl                      # 访问控制列表文件
├── certs/                       # TLS 证书目录（可选）
│   ├── ca.crt
│   ├── server.crt
│   └── server.key
└── logs/                        # 日志目录
    └── mosquitto.log
```

**Structure Decision**: 采用脚本 + 配置文件的结构。所有脚本放在根目录，配置文件放在 `config/` 目录，证书放在 `certs/` 目录，日志放在 `logs/` 目录。这种结构清晰明了，便于管理和维护。

## Complexity Tracking

> **Fill ONLY if Constitution Check has violations that must be justified**

N/A - 无违反章程的情况

## Phase 0: Research & Clarification

### Research Tasks

1. **Mosquitto 安装方式研究**
   - 研究在 Mac 上安装 Mosquitto 的最佳方式（Homebrew vs 源码编译）
   - 确定推荐的版本和安装步骤

2. **Mosquitto 配置研究**
   - 研究 mosquitto.conf 配置文件的必要参数
   - 研究用户密码文件的创建和管理方式
   - 研究 ACL 文件的配置格式和权限规则

3. **TLS/SSL 配置研究**
   - 研究如何为 Mosquitto 生成自签名证书
   - 研究 TLS 配置参数和最佳实践

4. **日志和监控研究**
   - 研究 Mosquitto 日志配置选项
   - 研究如何查看连接状态和消息统计

### Clarification Needed

✅ **All clarifications resolved in research.md**:
- ✅ MQTT 版本：主要支持 MQTT 3.1.1，Mosquitto 2.0+ 默认同时支持 MQTT 5.0
- ✅ 消息持久化：支持可选持久化，默认内存存储（适合测试）
- ✅ WebSocket：不支持，仅 TCP 连接（Android SDK 不需要）
- ✅ 集群/高可用：单机部署即可（测试环境足够）

## Phase 1: Design & Contracts

✅ **Phase 1 Complete**

### Data Model

✅ **Created**: `data-model.md`
- ✅ 用户账户模型（用户名、密码哈希、权限）
- ✅ ACL 规则模型（用户、主题、权限类型）
- ✅ 服务器配置模型（端口、日志级别、持久化选项）
- ✅ TLS 证书模型
- ✅ MQTT 消息模型（运行时）
- ✅ 客户端连接模型（运行时）

### API Contracts

✅ **Created**: `contracts/mqtt-protocol.md` 和 `contracts/configuration-format.md`
- ✅ MQTT 协议接口（标准 MQTT 3.1.1 和 5.0）
- ✅ 配置管理接口（配置文件格式）
- ✅ 用户管理接口（密码文件格式）
- ✅ ACL 配置格式
- ✅ TLS 证书格式

### Quickstart Guide

✅ **Created**: `quickstart.md`
- ✅ 安装步骤（Homebrew）
- ✅ 配置步骤（setup.sh）
- ✅ 启动步骤（start.sh）
- ✅ 测试步骤（多个测试场景）
- ✅ Android SDK 集成示例
- ✅ 常见问题解答

## Phase 2: Implementation Tasks

*This section will be populated by `/speckit.tasks` command after Phase 1 is complete.*

## Dependencies & Risks

### Dependencies

- Homebrew 已安装（用于安装 Mosquitto）
- macOS 系统权限（可能需要管理员权限安装软件）

### Risks

- **风险 1**: Mosquitto 版本兼容性问题
  - **缓解**: 使用 Homebrew 安装稳定版本，文档中明确版本要求

- **风险 2**: 配置文件格式错误导致服务器无法启动
  - **缓解**: 提供配置模板和验证脚本

- **风险 3**: 端口冲突（1883 端口被占用）
  - **缓解**: 配置文件中使用可配置端口，提供端口检查脚本

## Next Steps

✅ **Phase 0 Complete**: research.md 已生成，所有澄清问题已解决  
✅ **Phase 1 Complete**: data-model.md、contracts/、quickstart.md 已生成

**下一步**:
1. ✅ 运行 `/speckit.tasks` 生成详细任务列表
2. 开始实施：创建项目目录结构和脚本文件
