package io.rumqtt.android

import io.rumqtt.android.callbacks.ConnectionCallback
import io.rumqtt.android.callbacks.MessageCallback

/**
 * MQTT 客户端主类
 * 
 * 提供 MQTT 连接、消息发布和订阅功能
 */
class MqttClient {
    private var nativeHandle: Long = 0
    
    init {
        System.loadLibrary("rumqtt_android")
        nativeHandle = nativeCreate()
        if (nativeHandle == 0L) {
            throw IllegalStateException("Failed to create native MQTT client")
        }
    }
    
    /**
     * 连接到 MQTT 服务器
     * 
     * @param config 连接配置
     * @param callback 连接状态回调
     * @return 错误码，0 表示成功
     */
    fun connect(config: MqttConfig, callback: ConnectionCallback): Int {
        return nativeConnect(nativeHandle, config, callback)
    }
    
    /**
     * 断开 MQTT 连接
     * 
     * @return 错误码，0 表示成功
     */
    fun disconnect(): Int {
        return nativeDisconnect(nativeHandle)
    }
    
    /**
     * 获取当前连接状态
     * 
     * @return 连接状态
     */
    fun getConnectionState(): ConnectionState {
        val stateValue = nativeGetConnectionState(nativeHandle)
        return ConnectionState.fromInt(stateValue)
    }
    
    /**
     * 发布消息
     * 
     * @param topic 主题
     * @param payload 消息载荷
     * @param qos QoS 级别
     * @param retain 是否保留消息
     * @return 错误码，0 表示成功
     */
    fun publish(topic: String, payload: ByteArray, qos: QoS, retain: Boolean = false): Int {
        return nativePublish(nativeHandle, topic, payload, qos.value, retain)
    }
    
    /**
     * 订阅主题
     * 
     * @param topic 主题
     * @param qos QoS 级别
     * @param callback 消息回调
     * @return 错误码，0 表示成功
     */
    fun subscribe(topic: String, qos: QoS, callback: MessageCallback): Int {
        return nativeSubscribe(nativeHandle, topic, qos.value, callback)
    }
    
    /**
     * 取消订阅主题
     * 
     * @param topic 主题
     * @return 错误码，0 表示成功
     */
    fun unsubscribe(topic: String): Int {
        return nativeUnsubscribe(nativeHandle, topic)
    }
    
    /**
     * 销毁客户端并释放资源
     */
    fun destroy() {
        if (nativeHandle != 0L) {
            nativeDestroy(nativeHandle)
            nativeHandle = 0
        }
    }
    
    // Native 方法声明
    private external fun nativeCreate(): Long
    private external fun nativeDestroy(handle: Long): Int
    private external fun nativeConnect(handle: Long, config: MqttConfig, callback: ConnectionCallback): Int
    private external fun nativeDisconnect(handle: Long): Int
    private external fun nativeGetConnectionState(handle: Long): Int
    private external fun nativePublish(handle: Long, topic: String, payload: ByteArray, qos: Int, retain: Boolean): Int
    private external fun nativeSubscribe(handle: Long, topic: String, qos: Int, callback: MessageCallback): Int
    private external fun nativeUnsubscribe(handle: Long, topic: String): Int
    
    // 测试方法
    external fun nativeTestString(): String
    external fun nativeTestInt(): Int
}
