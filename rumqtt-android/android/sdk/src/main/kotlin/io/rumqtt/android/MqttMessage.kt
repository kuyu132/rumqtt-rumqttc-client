package io.rumqtt.android

/**
 * MQTT 消息
 * 
 * @param topic 消息主题
 * @param payload 消息载荷
 * @param qos 服务质量级别
 * @param retain 是否保留消息
 * @param packetId 数据包 ID（QoS > 0 时使用）
 */
data class MqttMessage(
    val topic: String,
    val payload: ByteArray,
    val qos: QoS = QoS.AT_MOST_ONCE,
    val retain: Boolean = false,
    val packetId: Int? = null
) {
    init {
        require(topic.isNotBlank()) { "Topic cannot be blank" }
        require(topic.matches(Regex("^[^#+]+$"))) { "Invalid topic format" }
    }
    
    override fun equals(other: Any?): Boolean {
        if (this === other) return true
        if (javaClass != other?.javaClass) return false

        other as MqttMessage

        if (topic != other.topic) return false
        if (!payload.contentEquals(other.payload)) return false
        if (qos != other.qos) return false
        if (retain != other.retain) return false
        if (packetId != other.packetId) return false

        return true
    }

    override fun hashCode(): Int {
        var result = topic.hashCode()
        result = 31 * result + payload.contentHashCode()
        result = 31 * result + qos.hashCode()
        result = 31 * result + retain.hashCode()
        result = 31 * result + (packetId ?: 0)
        return result
    }
}
