#!/bin/bash

# MQTT Test Server - Setup Script
# 初始化配置文件和目录

set -e

SCRIPT_DIR="$(cd "$(dirname "${BASH_SOURCE[0]}")" && pwd)"
CONFIG_DIR="$SCRIPT_DIR/config"
CERTS_DIR="$SCRIPT_DIR/certs"
LOGS_DIR="$SCRIPT_DIR/logs"

echo "=== MQTT Test Server - 配置脚本 ==="
echo ""

# 创建目录（如果不存在）
mkdir -p "$CONFIG_DIR"
mkdir -p "$CERTS_DIR"
mkdir -p "$LOGS_DIR"

# 设置日志目录权限
chmod 755 "$LOGS_DIR"

echo "✓ 目录结构已创建"

# 检查 Mosquitto 是否已安装
if ! command -v mosquitto_passwd &> /dev/null; then
    echo "错误: mosquitto_passwd 未找到，请先运行 ./install.sh"
    exit 1
fi

# 创建密码文件（如果不存在）
PASSWD_FILE="$CONFIG_DIR/passwd"
if [ ! -f "$PASSWD_FILE" ]; then
    echo "创建默认测试用户 (testuser/testpass)..."
    # 使用 -b 参数在批处理模式下传递密码
    mosquitto_passwd -c -b "$PASSWD_FILE" testuser testpass
    echo "✓ 默认用户已创建: testuser / testpass"
else
    echo "✓ 密码文件已存在"
fi

# 创建 ACL 文件（如果不存在）
ACL_FILE="$CONFIG_DIR/acl"
if [ ! -f "$ACL_FILE" ]; then
    cat > "$ACL_FILE" << 'EOF'
# 默认测试用户权限
user testuser
topic readwrite #
EOF
    echo "✓ ACL 文件已创建，testuser 拥有所有主题的读写权限"
else
    echo "✓ ACL 文件已存在"
fi

# 可选：生成 TLS 证书
if [ -z "$(ls -A $CERTS_DIR/*.crt 2>/dev/null)" ]; then
    echo ""
    read -p "是否要生成 TLS 证书? (y/N): " -n 1 -r
    echo
    if [[ $REPLY =~ ^[Yy]$ ]]; then
        if [ -f "$SCRIPT_DIR/generate_certs.sh" ]; then
            "$SCRIPT_DIR/generate_certs.sh"
        else
            echo "警告: generate_certs.sh 未找到"
        fi
    fi
else
    echo "✓ TLS 证书已存在"
fi

echo ""
echo "=== 配置完成 ==="
echo "下一步: 运行 ./start.sh 启动服务器"
