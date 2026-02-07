package io.rumqtt.android.performance

import android.content.Context
import io.rumqtt.android.*
import io.rumqtt.android.callbacks.ConnectionCallback
import io.rumqtt.android.callbacks.MessageCallback
import kotlinx.coroutines.*
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import java.util.UUID
import java.util.concurrent.ConcurrentHashMap
import java.util.concurrent.atomic.AtomicInteger
import java.util.concurrent.atomic.AtomicLong

/**
 * 多连接测试类 - 管理多个 MQTT 客户端连接
 */
class MultiConnectionTest {
    private val clients = ConcurrentHashMap<String, MqttClient>()
    private val connectionStates = ConcurrentHashMap<String, ConnectionState>()
    private val messageStats = ConcurrentHashMap<String, MessageStats>()
    private val connectionTimes = ConcurrentHashMap<String, Long>()
    
    private val activeConnectionsFlow = MutableStateFlow(0)
    val activeConnections: StateFlow<Int> = activeConnectionsFlow
    
    private val totalMessagesSent = AtomicLong(0)
    private val totalMessagesReceived = AtomicLong(0)
    
    data class MessageStats(
        var sent: Int = 0,
        var received: Int = 0
    )
    
    /**
     * 创建多个连接
     */
    suspend fun createConnections(config: TestConfig): List<ConnectionResult> = withContext(Dispatchers.IO) {
        val results = mutableListOf<ConnectionResult>()
        
        for (i in 0 until config.connectionCount) {
            val connectionId = "conn_$i"
            val clientId = "${config.topicPrefix}_client_$i"
            
            val result = createConnection(connectionId, clientId, config)
            results.add(result)
            
            // 小延迟避免过快创建连接
            delay(50)
        }
        
        results
    }
    
    /**
     * 创建单个连接
     */
    private suspend fun createConnection(
        connectionId: String,
        clientId: String,
        config: TestConfig
    ): ConnectionResult = withContext(Dispatchers.IO) {
        val startTime = System.currentTimeMillis()
        val errors = mutableListOf<String>()
        var connected = false
        var connectionTimeMs = 0L
        
        try {
            val mqttConfig = MqttConfig(
                broker = config.brokerHost,
                port = config.brokerPort,
                clientId = clientId,
                username = config.username,
                password = config.password
            )
            
            val client = MqttClient()
            
            // 连接回调（在 connect 时传入）
            val connectCallback = object : ConnectionCallback {
                override fun onConnected() {
                    connectionStates[connectionId] = ConnectionState.CONNECTED
                    activeConnectionsFlow.value = connectionStates.values.count { 
                        it == ConnectionState.CONNECTED 
                    }
                }
                
                override fun onDisconnected() {
                    connectionStates[connectionId] = ConnectionState.DISCONNECTED
                    activeConnectionsFlow.value = connectionStates.values.count { 
                        it == ConnectionState.CONNECTED 
                    }
                }
                
                override fun onError(error: MqttError) {
                    errors.add("Connection error: ${error.toString()}")
                    connectionStates[connectionId] = ConnectionState.DISCONNECTED
                }
            }
            
            val connectResult = client.connect(mqttConfig, connectCallback)
            if (connectResult == 0) {
                // 等待连接建立
                var waitCount = 0
                while (connectionStates[connectionId] != ConnectionState.CONNECTED && waitCount < 50) {
                    delay(100)
                    waitCount++
                }
                
                if (connectionStates[connectionId] == ConnectionState.CONNECTED) {
                    connected = true
                    connectionTimeMs = System.currentTimeMillis() - startTime
                    connectionTimes[connectionId] = connectionTimeMs
                    clients[connectionId] = client
                    messageStats[connectionId] = MessageStats()
                    
                    // 订阅主题以接收消息
                    val messageCallback = object : MessageCallback {
                        override fun onMessage(message: MqttMessage) {
                            val stats = messageStats[connectionId] ?: MessageStats()
                            stats.received++
                            totalMessagesReceived.incrementAndGet()
                        }
                    }
                    client.subscribe("${config.topicPrefix}/$connectionId", QoS.AT_LEAST_ONCE, messageCallback)
                } else {
                    errors.add("Connection timeout")
                }
            } else {
                errors.add("Failed to connect, error code: $connectResult")
            }
            
        } catch (e: Exception) {
            errors.add("Exception: ${e.message}")
        }
        
        ConnectionResult(
            connectionId = connectionId,
            clientId = clientId,
            connected = connected,
            connectionTimeMs = connectionTimeMs,
            messagesSent = 0,
            messagesReceived = 0,
            errors = errors,
            disconnected = false
        )
    }
    
    /**
     * 发送消息（所有连接）
     */
    suspend fun sendMessages(
        config: TestConfig,
        topicPrefix: String = config.topicPrefix
    ) = withContext(Dispatchers.IO) {
        val sendJobs = clients.map { (connectionId, client) ->
            async {
                val stats = messageStats[connectionId] ?: MessageStats()
                val topic = "$topicPrefix/$connectionId"
                
                for (i in 0 until config.messagesPerConnection) {
                    try {
                        val message = "Test message $i from $connectionId"
                        val result = client.publish(
                            topic = topic,
                            payload = message.toByteArray(),
                            qos = QoS.AT_LEAST_ONCE
                        )
                        if (result == 0) {
                            stats.sent++
                            totalMessagesSent.incrementAndGet()
                        }
                        
                        if (config.messageIntervalMs > 0) {
                            delay(config.messageIntervalMs)
                        }
                    } catch (e: Exception) {
                        android.util.Log.e("MultiConnectionTest", 
                            "Error sending message on $connectionId", e)
                    }
                }
            }
        }
        
        sendJobs.awaitAll()
    }
    
    /**
     * 运行完整测试
     */
    suspend fun runTest(config: TestConfig): List<ConnectionResult> = withContext(Dispatchers.IO) {
        // 创建连接（连接时已订阅主题）
        val connectionResults = createConnections(config)
        
        // 等待所有连接建立
        delay(2000)
        
        // 发送消息
        sendMessages(config)
        
        // 更新连接结果中的消息统计
        val updatedResults = connectionResults.map { result ->
            val stats = messageStats[result.connectionId] ?: MessageStats()
            result.copy(
                messagesSent = stats.sent,
                messagesReceived = stats.received
            )
        }
        
        updatedResults
    }
    
    /**
     * 清理所有连接
     */
    suspend fun cleanup() = withContext(Dispatchers.IO) {
        clients.forEach { (connectionId, client) ->
            try {
                client.disconnect()
                client.destroy()
                connectionStates.remove(connectionId)
                messageStats.remove(connectionId)
                connectionTimes.remove(connectionId)
            } catch (e: Exception) {
                android.util.Log.e("MultiConnectionTest", 
                    "Error disconnecting $connectionId", e)
            }
        }
        clients.clear()
        activeConnectionsFlow.value = 0
    }
    
    /**
     * 获取连接状态
     */
    fun getConnectionState(connectionId: String): ConnectionState? {
        return connectionStates[connectionId]
    }
    
    /**
     * 获取消息统计
     */
    fun getMessageStats(connectionId: String): MessageStats? {
        return messageStats[connectionId]
    }
    
    /**
     * 获取总发送消息数
     */
    fun getTotalMessagesSent(): Long = totalMessagesSent.get()
    
    /**
     * 获取总接收消息数
     */
    fun getTotalMessagesReceived(): Long = totalMessagesReceived.get()
}
