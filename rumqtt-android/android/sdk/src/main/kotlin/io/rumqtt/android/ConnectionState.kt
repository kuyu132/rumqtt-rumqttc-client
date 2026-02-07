package io.rumqtt.android

/**
 * MQTT 连接状态枚举
 */
enum class ConnectionState(val value: Int) {
    /**
     * 未连接
     */
    DISCONNECTED(0),
    
    /**
     * 连接中
     */
    CONNECTING(1),
    
    /**
     * 已连接
     */
    CONNECTED(2),
    
    /**
     * 断开中
     */
    DISCONNECTING(3),
    
    /**
     * 错误状态
     */
    ERROR(4);
    
    companion object {
        fun fromInt(value: Int): ConnectionState {
            return values().find { it.value == value } ?: DISCONNECTED
        }
    }
}
