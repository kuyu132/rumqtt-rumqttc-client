#!/bin/bash

# MQTT Test Server - Add User Script
# 添加用户到密码文件

set -e

SCRIPT_DIR="$(cd "$(dirname "${BASH_SOURCE[0]}")" && pwd)"
PASSWD_FILE="$SCRIPT_DIR/config/passwd"

# 检查 mosquitto_passwd 是否可用
if ! command -v mosquitto_passwd &> /dev/null; then
    echo "错误: mosquitto_passwd 未找到"
    echo "请确保 Mosquitto 已正确安装"
    exit 1
fi

# 检查密码文件是否存在
if [ ! -f "$PASSWD_FILE" ]; then
    echo "错误: 密码文件不存在: $PASSWD_FILE"
    echo "请先运行: ./setup.sh"
    exit 1
fi

# 获取用户名
if [ -z "$1" ]; then
    read -p "请输入用户名: " username
else
    username="$1"
fi

if [ -z "$username" ]; then
    echo "错误: 用户名不能为空"
    exit 1
fi

# 检查用户是否已存在
if grep -q "^$username:" "$PASSWD_FILE" 2>/dev/null; then
    echo "用户 $username 已存在"
    read -p "是否要更新密码? (y/N): " -n 1 -r
    echo
    if [[ ! $REPLY =~ ^[Yy]$ ]]; then
        exit 0
    fi
    # 删除现有用户
    mosquitto_passwd -D "$PASSWD_FILE" "$username" 2>/dev/null || true
fi

# 添加用户（交互式输入密码）
echo "添加用户: $username"
mosquitto_passwd "$PASSWD_FILE" "$username"

echo ""
echo "✓ 用户 $username 已添加/更新"
echo "提示: 修改用户后需要重启服务器才能生效 (./restart.sh)"
