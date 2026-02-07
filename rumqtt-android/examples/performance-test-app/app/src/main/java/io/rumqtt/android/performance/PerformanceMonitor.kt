package io.rumqtt.android.performance

import android.app.ActivityManager
import android.content.Context
import android.os.Process
import kotlinx.coroutines.*
import java.io.BufferedReader
import java.io.FileReader
import java.util.concurrent.atomic.AtomicBoolean
import java.util.concurrent.atomic.AtomicReference

/**
 * 性能监控器 - 收集 CPU 和内存使用数据
 */
class PerformanceMonitor(private val context: Context) {
    private val activityManager = context.getSystemService(Context.ACTIVITY_SERVICE) as ActivityManager
    
    private var monitoringJob: Job? = null
    private val isMonitoring = AtomicBoolean(false)
    private val performanceHistory = mutableListOf<PerformanceDataPoint>()
    private val historyLock = Any()
    
    // 用于计算 CPU 使用率
    private var lastCpuTime = AtomicReference<Long>(0L)
    private var lastAppCpuTime = AtomicReference<Long>(0L)
    
    /**
     * 开始性能监控
     * @param intervalMs 采样间隔（毫秒）
     */
    fun startMonitoring(intervalMs: Long) {
        if (isMonitoring.getAndSet(true)) {
            throw IllegalStateException("Monitoring is already started")
        }
        
        require(intervalMs >= 100) { "intervalMs must be >= 100ms" }
        
        // 初始化 CPU 时间基准
        updateCpuTimeBaseline()
        
        monitoringJob = CoroutineScope(Dispatchers.Default).launch {
            while (isMonitoring.get()) {
                try {
                    val dataPoint = collectPerformanceData()
                    synchronized(historyLock) {
                        performanceHistory.add(dataPoint)
                    }
                    delay(intervalMs)
                } catch (e: Exception) {
                    // 记录错误但继续监控
                    android.util.Log.e("PerformanceMonitor", "Error collecting performance data", e)
                }
            }
        }
    }
    
    /**
     * 停止性能监控
     */
    fun stopMonitoring() {
        if (!isMonitoring.getAndSet(false)) {
            return
        }
        
        monitoringJob?.cancel()
        monitoringJob = null
    }
    
    /**
     * 获取当前性能数据
     */
    fun getCurrentPerformanceData(
        activeConnections: Int = 0,
        messagesSent: Long = 0,
        messagesReceived: Long = 0,
        messagesSentPerSecond: Float = 0f,
        messagesReceivedPerSecond: Float = 0f
    ): PerformanceDataPoint {
        val timestamp = System.currentTimeMillis()
        val cpuUsage = getCpuUsagePercent()
        val memoryUsage = getMemoryUsageMB()
        
        return PerformanceDataPoint(
            timestamp = timestamp,
            cpuUsagePercent = cpuUsage,
            memoryUsageMB = memoryUsage,
            activeConnections = activeConnections,
            messagesSent = messagesSent,
            messagesReceived = messagesReceived,
            messagesSentPerSecond = messagesSentPerSecond,
            messagesReceivedPerSecond = messagesReceivedPerSecond
        )
    }
    
    /**
     * 获取性能历史数据
     */
    fun getPerformanceHistory(): List<PerformanceDataPoint> {
        synchronized(historyLock) {
            return performanceHistory.toList()
        }
    }
    
    /**
     * 清空性能历史数据
     */
    fun clearHistory() {
        synchronized(historyLock) {
            performanceHistory.clear()
        }
    }
    
    /**
     * 收集性能数据
     */
    private suspend fun collectPerformanceData(
        activeConnections: Int = 0,
        messagesSent: Long = 0,
        messagesReceived: Long = 0,
        messagesSentPerSecond: Float = 0f,
        messagesReceivedPerSecond: Float = 0f
    ): PerformanceDataPoint = withContext(Dispatchers.Default) {
        getCurrentPerformanceData(
            activeConnections,
            messagesSent,
            messagesReceived,
            messagesSentPerSecond,
            messagesReceivedPerSecond
        )
    }
    
    /**
     * 获取 CPU 使用率（百分比）
     * 使用 /proc/self/stat 读取进程 CPU 时间
     */
    private fun getCpuUsagePercent(): Float {
        return try {
            val currentCpuTime = getTotalCpuTime()
            val currentAppCpuTime = getAppCpuTime()
            
            val lastCpu = lastCpuTime.get()
            val lastApp = lastAppCpuTime.get()
            
            if (lastCpu == 0L || lastApp == 0L) {
                // 首次调用，更新基准
                lastCpuTime.set(currentCpuTime)
                lastAppCpuTime.set(currentAppCpuTime)
                0f
            } else {
                val cpuDelta = currentCpuTime - lastCpu
                val appDelta = currentAppCpuTime - lastApp
                
                if (cpuDelta > 0) {
                    val usage = (appDelta.toFloat() / cpuDelta.toFloat()) * 100f
                    lastCpuTime.set(currentCpuTime)
                    lastAppCpuTime.set(currentAppCpuTime)
                    usage.coerceIn(0f, 100f)
                } else {
                    0f
                }
            }
        } catch (e: Exception) {
            android.util.Log.e("PerformanceMonitor", "Error calculating CPU usage", e)
            0f
        }
    }
    
    /**
     * 获取总 CPU 时间（所有 CPU 核心的总和）
     * 从 /proc/stat 读取
     */
    private fun getTotalCpuTime(): Long {
        return try {
            val reader = BufferedReader(FileReader("/proc/stat"))
            val line = reader.readLine()
            reader.close()
            
            if (line.startsWith("cpu ")) {
                val parts = line.split("\\s+".toRegex())
                // user + nice + system + idle + iowait + irq + softirq + steal
                parts.drop(1).take(8).sumOf { it.toLongOrNull() ?: 0L }
            } else {
                0L
            }
        } catch (e: Exception) {
            android.util.Log.e("PerformanceMonitor", "Error reading /proc/stat", e)
            0L
        }
    }
    
    /**
     * 获取应用进程的 CPU 时间
     * 从 /proc/self/stat 读取
     */
    private fun getAppCpuTime(): Long {
        return try {
            val reader = BufferedReader(FileReader("/proc/self/stat"))
            val line = reader.readLine()
            reader.close()
            
            val parts = line.split("\\s+".toRegex())
            if (parts.size >= 15) {
                // utime (14) + stime (15) = user time + system time
                val utime = parts[13].toLongOrNull() ?: 0L
                val stime = parts[14].toLongOrNull() ?: 0L
                utime + stime
            } else {
                0L
            }
        } catch (e: Exception) {
            android.util.Log.e("PerformanceMonitor", "Error reading /proc/self/stat", e)
            0L
        }
    }
    
    /**
     * 更新 CPU 时间基准
     */
    private fun updateCpuTimeBaseline() {
        lastCpuTime.set(getTotalCpuTime())
        lastAppCpuTime.set(getAppCpuTime())
    }
    
    /**
     * 获取内存使用量（MB）
     * 使用 ActivityManager 获取
     */
    private fun getMemoryUsageMB(): Long {
        return try {
            val memInfo = ActivityManager.MemoryInfo()
            activityManager.getMemoryInfo(memInfo)
            
            val pid = Process.myPid()
            val memInfos = activityManager.getProcessMemoryInfo(intArrayOf(pid))
            
            if (memInfos.isNotEmpty()) {
                // totalPss 是进程占用的总内存（KB）
                val totalPssKb = memInfos[0].totalPss
                (totalPssKb / 1024).toLong() // 转换为 MB
            } else {
                0L
            }
        } catch (e: Exception) {
            android.util.Log.e("PerformanceMonitor", "Error getting memory usage", e)
            0L
        }
    }
}
