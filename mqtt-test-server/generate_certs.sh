#!/bin/bash

# MQTT Test Server - Generate TLS Certificates Script
# 生成自签名 TLS 证书用于测试

set -e

SCRIPT_DIR="$(cd "$(dirname "${BASH_SOURCE[0]}")" && pwd)"
CERTS_DIR="$SCRIPT_DIR/certs"

# 检查 OpenSSL 是否可用
if ! command -v openssl &> /dev/null; then
    echo "错误: OpenSSL 未找到"
    echo "请安装 OpenSSL: brew install openssl"
    exit 1
fi

echo "=== 生成 TLS 证书 ==="
echo ""

# 创建证书目录
mkdir -p "$CERTS_DIR"
cd "$CERTS_DIR"

# 生成 CA 私钥
echo "1. 生成 CA 私钥..."
openssl genrsa -out ca.key 2048

# 生成 CA 证书
echo "2. 生成 CA 证书..."
openssl req -new -x509 -days 3650 -key ca.key -out ca.crt \
    -subj "/C=CN/ST=State/L=City/O=MQTT Test Server/CN=MQTT Test CA"

# 生成服务器私钥
echo "3. 生成服务器私钥..."
openssl genrsa -out server.key 2048

# 生成服务器证书请求
echo "4. 生成服务器证书请求..."
openssl req -new -out server.csr -key server.key \
    -subj "/C=CN/ST=State/L=City/O=MQTT Test Server/CN=localhost"

# 生成服务器证书
echo "5. 生成服务器证书..."
openssl x509 -req -in server.csr -CA ca.crt -CAkey ca.key \
    -CAcreateserial -out server.crt -days 3650

# 设置私钥文件权限（仅所有者可读）
chmod 600 server.key ca.key

# 清理临时文件
rm -f server.csr ca.srl

echo ""
echo "✓ TLS 证书生成完成"
echo ""
echo "证书文件:"
echo "  - CA 证书: $CERTS_DIR/ca.crt"
echo "  - 服务器证书: $CERTS_DIR/server.crt"
echo "  - 服务器私钥: $CERTS_DIR/server.key"
echo ""
echo "下一步:"
echo "1. 编辑 config/mosquitto.conf，取消 TLS listener 的注释"
echo "2. 重启服务器: ./restart.sh"
echo "3. 客户端连接时使用 --cafile certs/ca.crt"
