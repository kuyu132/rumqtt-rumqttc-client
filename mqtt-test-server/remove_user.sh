#!/bin/bash

# MQTT Test Server - Remove User Script
# 从密码文件删除用户

set -e

SCRIPT_DIR="$(cd "$(dirname "${BASH_SOURCE[0]}")" && pwd)"
PASSWD_FILE="$SCRIPT_DIR/config/passwd"
ACL_FILE="$SCRIPT_DIR/config/acl"

# 检查 mosquitto_passwd 是否可用
if ! command -v mosquitto_passwd &> /dev/null; then
    echo "错误: mosquitto_passwd 未找到"
    exit 1
fi

# 获取用户名
if [ -z "$1" ]; then
    read -p "请输入要删除的用户名: " username
else
    username="$1"
fi

if [ -z "$username" ]; then
    echo "错误: 用户名不能为空"
    exit 1
fi

# 检查用户是否存在
if ! grep -q "^$username:" "$PASSWD_FILE" 2>/dev/null; then
    echo "错误: 用户 $username 不存在"
    exit 1
fi

# 确认删除
read -p "确认删除用户 $username? (y/N): " -n 1 -r
echo
if [[ ! $REPLY =~ ^[Yy]$ ]]; then
    echo "已取消"
    exit 0
fi

# 从密码文件删除用户
mosquitto_passwd -D "$PASSWD_FILE" "$username"

# 从 ACL 文件删除用户规则（如果存在）
if [ -f "$ACL_FILE" ]; then
    # 创建临时文件
    TEMP_FILE=$(mktemp)
    # 删除用户相关的 ACL 规则
    awk -v user="$username" '
        /^user / { skip = ($2 == user); }
        !skip { print; }
    ' "$ACL_FILE" > "$TEMP_FILE"
    mv "$TEMP_FILE" "$ACL_FILE"
fi

echo ""
echo "✓ 用户 $username 已删除"
echo "提示: 删除用户后需要重启服务器才能生效 (./restart.sh)"
