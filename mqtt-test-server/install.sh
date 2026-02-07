#!/bin/bash

# MQTT Test Server - Install Script
# 检查并安装 Mosquitto MQTT Broker

set -e

echo "=== MQTT Test Server - 安装脚本 ==="
echo ""

# 检查 Homebrew 是否已安装
if ! command -v brew &> /dev/null; then
    echo "错误: Homebrew 未安装"
    echo "请先安装 Homebrew: https://brew.sh"
    exit 1
fi

echo "✓ Homebrew 已安装"

# 检查 Mosquitto 是否已安装
if command -v mosquitto &> /dev/null; then
    echo "✓ Mosquitto 已安装"
    mosquitto -h | head -1
else
    echo "正在安装 Mosquitto..."
    brew install mosquitto
    echo "✓ Mosquitto 安装完成"
fi

# 检查 mosquitto_passwd 是否可用
if command -v mosquitto_passwd &> /dev/null; then
    echo "✓ mosquitto_passwd 工具可用"
else
    echo "警告: mosquitto_passwd 未找到，用户管理功能可能不可用"
fi

echo ""
echo "=== 安装完成 ==="
echo "下一步: 运行 ./setup.sh 初始化配置"
