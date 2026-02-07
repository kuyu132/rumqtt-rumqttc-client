package io.rumqtt.android.callbacks

import io.rumqtt.android.MqttError

/**
 * 连接状态回调接口
 * 
 * 用于接收 MQTT 连接状态变化通知
 */
interface ConnectionCallback {
    /**
     * 连接成功时调用
     */
    fun onConnected()
    
    /**
     * 断开连接时调用
     */
    fun onDisconnected()
    
    /**
     * 连接错误时调用
     * 
     * @param error 错误信息
     */
    fun onError(error: MqttError)
}
