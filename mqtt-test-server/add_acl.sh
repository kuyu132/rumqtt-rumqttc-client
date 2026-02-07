#!/bin/bash

# MQTT Test Server - Add ACL Rule Script
# 为用户添加 ACL 规则

set -e

SCRIPT_DIR="$(cd "$(dirname "${BASH_SOURCE[0]}")" && pwd)"
ACL_FILE="$SCRIPT_DIR/config/acl"

# 检查 ACL 文件是否存在
if [ ! -f "$ACL_FILE" ]; then
    echo "错误: ACL 文件不存在: $ACL_FILE"
    echo "请先运行: ./setup.sh"
    exit 1
fi

# 获取参数
if [ -z "$1" ] || [ -z "$2" ] || [ -z "$3" ]; then
    echo "用法: $0 <username> <permission> <topic_pattern>"
    echo ""
    echo "参数:"
    echo "  username      - 用户名"
    echo "  permission    - 权限类型: read, write, readwrite"
    echo "  topic_pattern - 主题模式（支持通配符 + 和 #）"
    echo ""
    echo "示例:"
    echo "  $0 testuser readwrite '#'           # 所有主题读写"
    echo "  $0 sensor_user read 'sensor/#'      # 只能读取 sensor/ 下的主题"
    echo "  $0 publisher write 'data/#'        # 只能发布到 data/ 主题"
    exit 1
fi

username="$1"
permission="$2"
topic_pattern="$3"

# 验证权限类型
if [[ ! "$permission" =~ ^(read|write|readwrite)$ ]]; then
    echo "错误: 无效的权限类型: $permission"
    echo "有效值: read, write, readwrite"
    exit 1
fi

# 检查用户是否在密码文件中
PASSWD_FILE="$SCRIPT_DIR/config/passwd"
if [ ! -f "$PASSWD_FILE" ] || ! grep -q "^$username:" "$PASSWD_FILE" 2>/dev/null; then
    echo "警告: 用户 $username 不在密码文件中"
    read -p "是否要继续添加 ACL 规则? (y/N): " -n 1 -r
    echo
    if [[ ! $REPLY =~ ^[Yy]$ ]]; then
        exit 0
    fi
fi

# 检查是否已有该用户的规则
if grep -q "^user $username$" "$ACL_FILE"; then
    # 用户规则已存在，追加 topic 规则
    # 找到 user 行后的位置
    awk -v user="$username" -v perm="$permission" -v topic="$topic_pattern" '
        /^user / && $2 == user { 
            print; 
            in_user_block = 1; 
            next; 
        }
        /^user / && $2 != user { 
            in_user_block = 0; 
        }
        in_user_block && /^topic / {
            # 检查是否已有相同的 topic 规则
            if ($0 ~ topic) {
                # 更新现有规则
                print "topic " perm " " topic;
                next;
            }
        }
        { print; }
        END {
            if (in_user_block) {
                print "topic " perm " " topic;
            }
        }
    ' "$ACL_FILE" > "$ACL_FILE.tmp"
    mv "$ACL_FILE.tmp" "$ACL_FILE"
else
    # 用户规则不存在，添加新规则
    echo "" >> "$ACL_FILE"
    echo "# ACL rules for $username" >> "$ACL_FILE"
    echo "user $username" >> "$ACL_FILE"
    echo "topic $permission $topic_pattern" >> "$ACL_FILE"
fi

echo ""
echo "✓ ACL 规则已添加:"
echo "  用户: $username"
echo "  权限: $permission"
echo "  主题: $topic_pattern"
echo ""
echo "提示: 修改 ACL 后需要重启服务器才能生效 (./restart.sh)"
