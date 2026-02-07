#!/bin/bash

# MQTT Test Server - Start Script
# 启动 Mosquitto MQTT Broker

set -e

SCRIPT_DIR="$(cd "$(dirname "${BASH_SOURCE[0]}")" && pwd)"
CONFIG_FILE="$SCRIPT_DIR/config/mosquitto.conf"
PID_FILE="$SCRIPT_DIR/mosquitto.pid"
LOG_FILE="$SCRIPT_DIR/logs/mosquitto.log"

# 检查 Mosquitto 是否已安装
if ! command -v mosquitto &> /dev/null; then
    echo "错误: Mosquitto 未安装"
    echo "请先运行: ./install.sh"
    exit 1
fi

# 检查配置文件是否存在
if [ ! -f "$CONFIG_FILE" ]; then
    echo "错误: 配置文件不存在: $CONFIG_FILE"
    echo "请先运行: ./setup.sh"
    exit 1
fi

# 检查端口是否被占用
PORT=1883
if lsof -Pi :$PORT -sTCP:LISTEN -t >/dev/null 2>&1 ; then
    echo "警告: 端口 $PORT 已被占用"
    echo "正在运行的进程:"
    lsof -Pi :$PORT -sTCP:LISTEN
    echo ""
    read -p "是否要停止现有进程并继续? (y/N): " -n 1 -r
    echo
    if [[ ! $REPLY =~ ^[Yy]$ ]]; then
        exit 1
    fi
    # 停止现有进程
    pkill -f "mosquitto.*$CONFIG_FILE" || true
    sleep 1
fi

# 检查日志目录
mkdir -p "$SCRIPT_DIR/logs"

# 创建临时配置文件，替换路径占位符
TEMP_CONFIG=$(mktemp)
sed -e "s|__CONFIG_DIR__|$SCRIPT_DIR/config|g" \
    -e "s|__LOG_DIR__|$SCRIPT_DIR/logs|g" \
    -e "s|__CERT_DIR__|$SCRIPT_DIR/certs|g" \
    "$CONFIG_FILE" > "$TEMP_CONFIG"

echo "=== 启动 MQTT 测试服务器 ==="
echo "配置文件: $CONFIG_FILE"
echo "日志文件: $LOG_FILE"
echo ""

# 启动 Mosquitto（前台运行，便于查看日志）
cd "$SCRIPT_DIR"
mosquitto -c "$TEMP_CONFIG" -v

# 清理临时文件
rm -f "$TEMP_CONFIG"
