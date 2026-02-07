package io.rumqtt.android

/**
 * MQTT 服务质量级别
 */
enum class QoS(val value: Int) {
    /**
     * 最多一次 (QoS 0)
     */
    AT_MOST_ONCE(0),
    
    /**
     * 至少一次 (QoS 1)
     */
    AT_LEAST_ONCE(1),
    
    /**
     * 恰好一次 (QoS 2)
     */
    EXACTLY_ONCE(2);
    
    companion object {
        fun fromInt(value: Int): QoS {
            return values().find { it.value == value } ?: AT_MOST_ONCE
        }
    }
}
