package io.rumqtt.android.performance

/**
 * 性能数据点 - 单个时间点的性能指标快照
 */
data class PerformanceDataPoint(
    val timestamp: Long,
    val cpuUsagePercent: Float,
    val memoryUsageMB: Long,
    val activeConnections: Int,
    val messagesSent: Long,
    val messagesReceived: Long,
    val messagesSentPerSecond: Float,
    val messagesReceivedPerSecond: Float
) {
    init {
        require(timestamp >= 0) { "timestamp must be >= 0" }
        require(cpuUsagePercent in 0f..100f) { "cpuUsagePercent must be between 0 and 100" }
        require(memoryUsageMB >= 0) { "memoryUsageMB must be >= 0" }
        require(activeConnections >= 0) { "activeConnections must be >= 0" }
        require(messagesSent >= 0) { "messagesSent must be >= 0" }
        require(messagesReceived >= 0) { "messagesReceived must be >= 0" }
        require(messagesSentPerSecond >= 0) { "messagesSentPerSecond must be >= 0" }
        require(messagesReceivedPerSecond >= 0) { "messagesReceivedPerSecond must be >= 0" }
    }
}
