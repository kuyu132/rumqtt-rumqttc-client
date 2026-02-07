package io.rumqtt.android

/**
 * MQTT 协议版本枚举
 */
enum class ProtocolVersion(val value: Int) {
    /**
     * MQTT 3.1.1 协议
     */
    MQTT_3_1_1(0),
    
    /**
     * MQTT 5.0 协议
     */
    MQTT_5(1);
    
    companion object {
        fun fromInt(value: Int): ProtocolVersion {
            return values().find { it.value == value } ?: MQTT_3_1_1
        }
    }
}
