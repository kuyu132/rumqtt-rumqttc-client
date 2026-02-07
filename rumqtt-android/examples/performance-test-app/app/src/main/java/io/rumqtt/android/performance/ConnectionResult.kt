package io.rumqtt.android.performance

/**
 * 单个 MQTT 连接的结果
 */
data class ConnectionResult(
    val connectionId: String,
    val clientId: String,
    val connected: Boolean,
    val connectionTimeMs: Long,
    val messagesSent: Int,
    val messagesReceived: Int,
    val errors: List<String>,
    val disconnected: Boolean,
    val disconnectTimeMs: Long? = null
) {
    init {
        require(connectionId.isNotBlank()) { "connectionId cannot be blank" }
        require(clientId.isNotBlank()) { "clientId cannot be blank" }
        require(connectionTimeMs >= 0) { "connectionTimeMs must be >= 0" }
        require(messagesSent >= 0) { "messagesSent must be >= 0" }
        require(messagesReceived >= 0) { "messagesReceived must be >= 0" }
    }
}
