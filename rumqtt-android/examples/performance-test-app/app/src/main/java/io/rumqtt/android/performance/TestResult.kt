package io.rumqtt.android.performance

/**
 * 一次完整测试的结果
 */
data class TestResult(
    val testId: String,
    val testConfig: TestConfig,
    val startTime: Long,
    val endTime: Long,
    val durationMs: Long,
    val performanceDataPoints: List<PerformanceDataPoint>,
    val summary: PerformanceSummary,
    val connectionResults: List<ConnectionResult>
) {
    init {
        require(testId.isNotBlank()) { "testId cannot be blank" }
        require(endTime >= startTime) { "endTime must be >= startTime" }
        require(durationMs == endTime - startTime) { 
            "durationMs must equal endTime - startTime" 
        }
    }
}
