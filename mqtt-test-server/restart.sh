#!/bin/bash

# MQTT Test Server - Restart Script
# 重启服务器（用于配置重载）

set -e

SCRIPT_DIR="$(cd "$(dirname "${BASH_SOURCE[0]}")" && pwd)"

echo "=== 重启 MQTT 测试服务器 ==="
echo ""

# 停止服务器
if [ -f "$SCRIPT_DIR/stop.sh" ]; then
    "$SCRIPT_DIR/stop.sh"
else
    echo "警告: stop.sh 未找到，尝试直接停止进程..."
    pkill -f "mosquitto.*config/mosquitto.conf" || true
    sleep 1
fi

# 等待进程完全停止
sleep 1

# 启动服务器
if [ -f "$SCRIPT_DIR/start.sh" ]; then
    echo "启动服务器..."
    "$SCRIPT_DIR/start.sh"
else
    echo "错误: start.sh 未找到"
    exit 1
fi
