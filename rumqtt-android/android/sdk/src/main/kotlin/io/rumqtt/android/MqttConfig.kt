package io.rumqtt.android

/**
 * MQTT 连接配置
 * 
 * @param broker MQTT 服务器地址
 * @param port 服务器端口（1883 非 TLS，8883 TLS）
 * @param clientId 客户端标识符，必须唯一
 * @param username 可选用户名
 * @param password 可选密码
 * @param protocolVersion MQTT 协议版本（3.1.1 或 5.0）
 * @param tlsConfig TLS 配置，null 表示不使用 TLS
 * @param keepAlive 心跳间隔（秒）
 * @param cleanSession 是否使用干净会话
 */
data class MqttConfig(
    val broker: String,
    val port: Int = 1883,
    val clientId: String,
    val username: String? = null,
    val password: String? = null,
    val protocolVersion: ProtocolVersion = ProtocolVersion.MQTT_3_1_1,
    val tlsConfig: TlsConfig? = null,
    val keepAlive: Int = 60,
    val cleanSession: Boolean = true
) {
    init {
        require(broker.isNotBlank()) { "Broker address cannot be blank" }
        require(port in 1..65535) { "Port must be between 1 and 65535" }
        require(clientId.isNotBlank()) { "Client ID cannot be blank" }
        require(clientId.length <= 23) { "Client ID length must not exceed 23 characters for MQTT 3.1.1" }
        require(keepAlive > 0) { "Keep alive must be greater than 0" }
    }
}
