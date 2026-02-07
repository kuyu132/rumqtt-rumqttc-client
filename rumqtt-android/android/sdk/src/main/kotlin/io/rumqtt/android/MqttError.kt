package io.rumqtt.android

/**
 * MQTT 操作错误类型
 */
sealed class MqttError {
    data class InvalidConfig(val message: String) : MqttError()
    data class ConnectionFailed(val message: String) : MqttError()
    data class NetworkError(val message: String) : MqttError()
    data class ProtocolError(val message: String) : MqttError()
    object Timeout : MqttError()
    object NotConnected : MqttError()
    data class InvalidTopic(val message: String) : MqttError()
    object InvalidQoS : MqttError()
    data class TlsError(val message: String) : MqttError()
    data class MemoryError(val message: String) : MqttError()
    
    companion object {
        fun fromErrorCode(code: Int, message: String = ""): MqttError {
            return when (code) {
                1 -> InvalidConfig(message)
                2 -> ConnectionFailed(message)
                3 -> NetworkError(message)
                4 -> ProtocolError(message)
                5 -> Timeout
                6 -> NotConnected
                7 -> InvalidTopic(message)
                8 -> InvalidQoS
                9 -> TlsError(message)
                10 -> MemoryError(message)
                else -> NetworkError("Unknown error code: $code")
            }
        }
    }
}
