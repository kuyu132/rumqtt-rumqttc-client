package io.rumqtt.android.callbacks

import io.rumqtt.android.MqttMessage

/**
 * 消息回调接口
 * 
 * 用于接收 MQTT 消息
 */
interface MessageCallback {
    /**
     * 接收到消息时调用
     * 
     * @param message 接收到的消息
     */
    fun onMessage(message: MqttMessage)
}
