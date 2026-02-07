package io.rumqtt.android.performance

import android.content.Context
import kotlinx.coroutines.*
import java.util.UUID

/**
 * 测试运行器 - 协调测试执行和性能数据收集
 */
class TestRunner(
    private val context: Context,
    private val callback: TestCallback? = null
) {
    private val performanceMonitor = PerformanceMonitor(context)
    private var testJob: Job? = null
    
    /**
     * 运行测试
     */
    suspend fun runTest(
        config: TestConfig,
        multiConnectionTest: MultiConnectionTest
    ): TestResult = withContext(Dispatchers.IO) {
        val testId = UUID.randomUUID().toString()
        val startTime = System.currentTimeMillis()
        
        callback?.onTestStarted(testId)
        
        // 启动性能监控
        performanceMonitor.clearHistory()
        performanceMonitor.startMonitoring(config.samplingIntervalMs)
        
        try {
            // 运行多连接测试
            val connectionResults = multiConnectionTest.runTest(config)
            
            val endTime = System.currentTimeMillis()
            val durationMs = endTime - startTime
            
            // 停止性能监控
            performanceMonitor.stopMonitoring()
            
            // 获取性能数据
            val performanceDataPoints = performanceMonitor.getPerformanceHistory()
            
            // 计算性能摘要
            val summary = calculatePerformanceSummary(
                performanceDataPoints,
                connectionResults,
                durationMs
            )
            
            val result = TestResult(
                testId = testId,
                testConfig = config,
                startTime = startTime,
                endTime = endTime,
                durationMs = durationMs,
                performanceDataPoints = performanceDataPoints,
                summary = summary,
                connectionResults = connectionResults
            )
            
            callback?.onTestCompleted(result)
            return@withContext result
            
        } catch (e: Exception) {
            performanceMonitor.stopMonitoring()
            val errorMsg = "Test failed: ${e.message}"
            callback?.onTestFailed(errorMsg)
            throw RuntimeException(errorMsg, e)
        }
    }
    
    /**
     * 计算性能摘要
     */
    private fun calculatePerformanceSummary(
        dataPoints: List<PerformanceDataPoint>,
        connectionResults: List<ConnectionResult>,
        durationMs: Long
    ): PerformanceSummary {
        if (dataPoints.isEmpty()) {
            return PerformanceSummary(
                avgCpuUsagePercent = 0f,
                maxCpuUsagePercent = 0f,
                avgMemoryUsageMB = 0L,
                maxMemoryUsageMB = 0L,
                totalMessagesSent = 0L,
                totalMessagesReceived = 0L,
                avgMessagesPerSecond = 0f,
                peakMessagesPerSecond = 0f,
                connectionSuccessCount = 0,
                connectionFailureCount = 0,
                avgConnectionTimeMs = 0L
            )
        }
        
        val avgCpu = dataPoints.map { it.cpuUsagePercent }.average().toFloat()
        val maxCpu = dataPoints.maxOfOrNull { it.cpuUsagePercent } ?: 0f
        val avgMemory = dataPoints.map { it.memoryUsageMB }.average().toLong()
        val maxMemory = dataPoints.maxOfOrNull { it.memoryUsageMB } ?: 0L
        
        val totalSent = connectionResults.sumOf { it.messagesSent.toLong() }
        val totalReceived = connectionResults.sumOf { it.messagesReceived.toLong() }
        
        val avgMessagesPerSec = if (durationMs > 0) {
            (totalSent + totalReceived).toFloat() / (durationMs / 1000f)
        } else {
            0f
        }
        
        val peakMessagesPerSec = dataPoints.maxOfOrNull { 
            it.messagesSentPerSecond + it.messagesReceivedPerSecond 
        } ?: 0f
        
        val successCount = connectionResults.count { it.connected }
        val failureCount = connectionResults.size - successCount
        
        val avgConnectionTime = if (successCount > 0) {
            connectionResults.filter { it.connected }
                .map { it.connectionTimeMs }
                .average()
                .toLong()
        } else {
            0L
        }
        
        return PerformanceSummary(
            avgCpuUsagePercent = avgCpu,
            maxCpuUsagePercent = maxCpu,
            avgMemoryUsageMB = avgMemory,
            maxMemoryUsageMB = maxMemory,
            totalMessagesSent = totalSent,
            totalMessagesReceived = totalReceived,
            avgMessagesPerSecond = avgMessagesPerSec,
            peakMessagesPerSecond = peakMessagesPerSec,
            connectionSuccessCount = successCount,
            connectionFailureCount = failureCount,
            avgConnectionTimeMs = avgConnectionTime
        )
    }
    
    /**
     * 取消测试
     */
    fun cancel() {
        testJob?.cancel()
        performanceMonitor.stopMonitoring()
    }
}
