package io.rumqtt.android.performance

import android.os.Bundle
import android.widget.*
import androidx.appcompat.app.AppCompatActivity
import io.rumqtt.android.example.R
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch

class MainActivity : AppCompatActivity() {
    private lateinit var brokerEdit: EditText
    private lateinit var portEdit: EditText
    private lateinit var usernameEdit: EditText
    private lateinit var passwordEdit: EditText
    private lateinit var connectionCountEdit: EditText
    private lateinit var messagesPerConnectionEdit: EditText
    private lateinit var messageIntervalEdit: EditText
    private lateinit var testDurationEdit: EditText
    private lateinit var samplingIntervalEdit: EditText
    private lateinit var topicPrefixEdit: EditText
    private lateinit var startTestButton: Button
    private lateinit var stopTestButton: Button
    private lateinit var statusText: TextView
    private lateinit var logText: TextView
    private lateinit var logScrollView: ScrollView
    private lateinit var progressBar: ProgressBar
    
    private var multiConnectionTest: MultiConnectionTest? = null
    private var testRunner: TestRunner? = null
    private val scope = CoroutineScope(Dispatchers.Main)
    
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_performance_test)
        
        initializeViews()
        setupListeners()
        
        multiConnectionTest = MultiConnectionTest()
        testRunner = TestRunner(this, object : TestCallback {
            override fun onTestStarted(testId: String) {
                runOnUiThread {
                    statusText.text = "测试已开始: $testId"
                    log("测试开始: $testId")
                    startTestButton.isEnabled = false
                    stopTestButton.isEnabled = true
                    progressBar.visibility = ProgressBar.VISIBLE
                }
            }
            
            override fun onTestProgress(progress: Float, message: String) {
                runOnUiThread {
                    statusText.text = message
                    progressBar.progress = (progress * 100).toInt()
                }
            }
            
            override fun onTestCompleted(result: TestResult) {
                runOnUiThread {
                    statusText.text = "测试完成"
                    log("测试完成!")
                    log("测试 ID: ${result.testId}")
                    log("持续时间: ${result.durationMs}ms")
                    log("成功连接: ${result.summary.connectionSuccessCount}")
                    log("失败连接: ${result.summary.connectionFailureCount}")
                    log("总发送消息: ${result.summary.totalMessagesSent}")
                    log("总接收消息: ${result.summary.totalMessagesReceived}")
                    log("平均 CPU: ${result.summary.avgCpuUsagePercent}%")
                    log("峰值 CPU: ${result.summary.maxCpuUsagePercent}%")
                    log("平均内存: ${result.summary.avgMemoryUsageMB}MB")
                    log("峰值内存: ${result.summary.maxMemoryUsageMB}MB")
                    log("平均消息速率: ${result.summary.avgMessagesPerSecond} msg/s")
                    log("峰值消息速率: ${result.summary.peakMessagesPerSecond} msg/s")
                    
                    startTestButton.isEnabled = true
                    stopTestButton.isEnabled = false
                    progressBar.visibility = ProgressBar.GONE
                    
                    Toast.makeText(this@MainActivity, "测试完成!", Toast.LENGTH_LONG).show()
                }
            }
            
            override fun onTestFailed(error: String) {
                runOnUiThread {
                    statusText.text = "测试失败: $error"
                    log("测试失败: $error")
                    startTestButton.isEnabled = true
                    stopTestButton.isEnabled = false
                    progressBar.visibility = ProgressBar.GONE
                    Toast.makeText(this@MainActivity, "测试失败: $error", Toast.LENGTH_LONG).show()
                }
            }
        })
    }
    
    private fun initializeViews() {
        brokerEdit = findViewById(R.id.brokerEdit)
        portEdit = findViewById(R.id.portEdit)
        usernameEdit = findViewById(R.id.usernameEdit)
        passwordEdit = findViewById(R.id.passwordEdit)
        connectionCountEdit = findViewById(R.id.connectionCountEdit)
        messagesPerConnectionEdit = findViewById(R.id.messagesPerConnectionEdit)
        messageIntervalEdit = findViewById(R.id.messageIntervalEdit)
        testDurationEdit = findViewById(R.id.testDurationEdit)
        samplingIntervalEdit = findViewById(R.id.samplingIntervalEdit)
        topicPrefixEdit = findViewById(R.id.topicPrefixEdit)
        startTestButton = findViewById(R.id.startTestButton)
        stopTestButton = findViewById(R.id.stopTestButton)
        statusText = findViewById(R.id.statusText)
        logText = findViewById(R.id.logText)
        logScrollView = findViewById(R.id.logScrollView)
        progressBar = findViewById(R.id.progressBar)
        
        // 设置默认值
        brokerEdit.setText("192.168.1.35")
        portEdit.setText("1883")
        usernameEdit.setText("testuser")
        passwordEdit.setText("testpass")
        connectionCountEdit.setText("10")
        messagesPerConnectionEdit.setText("100")
        messageIntervalEdit.setText("100")
        testDurationEdit.setText("60")
        samplingIntervalEdit.setText("1000")
        topicPrefixEdit.setText("test")
        
        stopTestButton.isEnabled = false
        progressBar.visibility = ProgressBar.GONE
    }
    
    private fun setupListeners() {
        startTestButton.setOnClickListener {
            startTest()
        }
        
        stopTestButton.setOnClickListener {
            stopTest()
        }
    }
    
    private fun startTest() {
        val config = try {
            TestConfig(
                brokerHost = brokerEdit.text.toString().trim(),
                brokerPort = portEdit.text.toString().toIntOrNull() ?: 1883,
                username = usernameEdit.text.toString().trim().takeIf { it.isNotEmpty() },
                password = passwordEdit.text.toString().trim().takeIf { it.isNotEmpty() },
                topicPrefix = topicPrefixEdit.text.toString().trim(),
                connectionCount = connectionCountEdit.text.toString().toIntOrNull() ?: 10,
                messagesPerConnection = messagesPerConnectionEdit.text.toString().toIntOrNull() ?: 100,
                messageIntervalMs = messageIntervalEdit.text.toString().toLongOrNull() ?: 100L,
                testDurationSeconds = testDurationEdit.text.toString().toIntOrNull() ?: 60,
                samplingIntervalMs = samplingIntervalEdit.text.toString().toLongOrNull() ?: 1000L
            )
        } catch (e: Exception) {
            Toast.makeText(this, "配置错误: ${e.message}", Toast.LENGTH_SHORT).show()
            return
        }
        
        scope.launch(Dispatchers.IO) {
            try {
                testRunner?.runTest(config, multiConnectionTest!!)
            } catch (e: Exception) {
                runOnUiThread {
                    Toast.makeText(this@MainActivity, "测试执行失败: ${e.message}", Toast.LENGTH_LONG).show()
                    log("错误: ${e.message}")
                }
            }
        }
    }
    
    private fun stopTest() {
        scope.launch(Dispatchers.IO) {
            multiConnectionTest?.cleanup()
            testRunner?.cancel()
            runOnUiThread {
                statusText.text = "测试已停止"
                log("测试已停止")
                startTestButton.isEnabled = true
                stopTestButton.isEnabled = false
                progressBar.visibility = ProgressBar.GONE
            }
        }
    }
    
    private fun log(message: String) {
        val timestamp = System.currentTimeMillis() % 100000
        logText.append("[$timestamp] $message\n")
        logScrollView.post {
            logScrollView.fullScroll(android.view.View.FOCUS_DOWN)
        }
    }
    
    override fun onDestroy() {
        super.onDestroy()
        scope.launch(Dispatchers.IO) {
            multiConnectionTest?.cleanup()
            testRunner?.cancel()
        }
    }
}
