#!/bin/bash

# MQTT Test Server - Stop Script
# 停止 Mosquitto MQTT Broker

set -e

SCRIPT_DIR="$(cd "$(dirname "${BASH_SOURCE[0]}")" && pwd)"
CONFIG_FILE="$SCRIPT_DIR/config/mosquitto.conf"

echo "=== 停止 MQTT 测试服务器 ==="

# 查找并停止 Mosquitto 进程
if pgrep -f "mosquitto.*$CONFIG_FILE" > /dev/null; then
    echo "正在停止 Mosquitto..."
    pkill -f "mosquitto.*$CONFIG_FILE"
    sleep 1
    
    # 确认进程已停止
    if pgrep -f "mosquitto.*$CONFIG_FILE" > /dev/null; then
        echo "警告: 进程仍在运行，强制停止..."
        pkill -9 -f "mosquitto.*$CONFIG_FILE"
        sleep 1
    fi
    
    echo "✓ 服务器已停止"
else
    echo "服务器未运行"
fi
