package io.rumqtt.android.performance

/**
 * 测试配置数据类
 */
data class TestConfig(
    val brokerHost: String,
    val brokerPort: Int,
    val username: String? = null,
    val password: String? = null,
    val topicPrefix: String = "test",
    val connectionCount: Int = 10,
    val messagesPerConnection: Int = 100,
    val messageIntervalMs: Long = 100,
    val testDurationSeconds: Int = 60,
    val samplingIntervalMs: Long = 1000
) {
    init {
        require(brokerHost.isNotBlank()) { "brokerHost cannot be blank" }
        require(brokerPort in 1..65535) { "brokerPort must be between 1 and 65535" }
        require(connectionCount > 0 && connectionCount <= 100) { 
            "connectionCount must be between 1 and 100" 
        }
        require(messagesPerConnection >= 0) { "messagesPerConnection must be >= 0" }
        require(messageIntervalMs >= 0) { "messageIntervalMs must be >= 0" }
        require(testDurationSeconds > 0) { "testDurationSeconds must be > 0" }
        require(samplingIntervalMs >= 100) { "samplingIntervalMs must be >= 100ms" }
    }
}
