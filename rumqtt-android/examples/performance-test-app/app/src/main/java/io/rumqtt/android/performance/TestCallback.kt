package io.rumqtt.android.performance

/**
 * 测试回调接口
 */
interface TestCallback {
    /**
     * 测试开始
     */
    fun onTestStarted(testId: String)
    
    /**
     * 测试进度更新
     */
    fun onTestProgress(progress: Float, message: String)
    
    /**
     * 测试完成
     */
    fun onTestCompleted(result: TestResult)
    
    /**
     * 测试失败
     */
    fun onTestFailed(error: String)
}
