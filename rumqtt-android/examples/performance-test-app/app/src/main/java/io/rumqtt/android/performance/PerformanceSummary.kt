package io.rumqtt.android.performance

/**
 * 性能摘要统计
 */
data class PerformanceSummary(
    val avgCpuUsagePercent: Float,
    val maxCpuUsagePercent: Float,
    val avgMemoryUsageMB: Long,
    val maxMemoryUsageMB: Long,
    val totalMessagesSent: Long,
    val totalMessagesReceived: Long,
    val avgMessagesPerSecond: Float,
    val peakMessagesPerSecond: Float,
    val connectionSuccessCount: Int,
    val connectionFailureCount: Int,
    val avgConnectionTimeMs: Long
) {
    init {
        require(avgCpuUsagePercent in 0f..100f) { "avgCpuUsagePercent must be between 0 and 100" }
        require(maxCpuUsagePercent in 0f..100f) { "maxCpuUsagePercent must be between 0 and 100" }
        require(avgMemoryUsageMB >= 0) { "avgMemoryUsageMB must be >= 0" }
        require(maxMemoryUsageMB >= 0) { "maxMemoryUsageMB must be >= 0" }
        require(totalMessagesSent >= 0) { "totalMessagesSent must be >= 0" }
        require(totalMessagesReceived >= 0) { "totalMessagesReceived must be >= 0" }
        require(avgMessagesPerSecond >= 0) { "avgMessagesPerSecond must be >= 0" }
        require(peakMessagesPerSecond >= 0) { "peakMessagesPerSecond must be >= 0" }
        require(connectionSuccessCount >= 0) { "connectionSuccessCount must be >= 0" }
        require(connectionFailureCount >= 0) { "connectionFailureCount must be >= 0" }
        require(avgConnectionTimeMs >= 0) { "avgConnectionTimeMs must be >= 0" }
    }
}
