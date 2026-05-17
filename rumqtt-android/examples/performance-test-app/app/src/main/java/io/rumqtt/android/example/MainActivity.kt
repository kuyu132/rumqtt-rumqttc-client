package io.rumqtt.android.example

import android.os.Bundle
import android.widget.Button
import android.widget.EditText
import android.widget.TextView
import android.widget.Toast
import androidx.appcompat.app.AppCompatActivity
import io.rumqtt.android.*
import io.rumqtt.android.callbacks.ConnectionCallback
import io.rumqtt.android.callbacks.MessageCallback
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch

class MainActivity : AppCompatActivity() {
    private lateinit var statusText: TextView
    private lateinit var brokerEdit: EditText
    private lateinit var portEdit: EditText
    private lateinit var usernameEdit: EditText
    private lateinit var passwordEdit: EditText
    private lateinit var clientIdEdit: EditText
    private lateinit var topicEdit: EditText
    private lateinit var messageEdit: EditText
    private lateinit var logText: TextView
    private lateinit var logScrollView: android.widget.ScrollView
    private lateinit var connectButton: Button
    private lateinit var disconnectButton: Button
    private lateinit var publishButton: Button
    private lateinit var subscribeButton: Button
    private lateinit var startAutoSendButton: Button
    private lateinit var stopAutoSendButton: Button

    private var mqttClient: MqttClient? = null
    private var isAutoSending = false
    private val messageSize = 512 // 消息大小：512字节
    private val sendInterval = 100L // 发送间隔：100ms
    private var messageCount = 0L // 消息计数

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_main)

        // 初始化视图
        statusText = findViewById(R.id.statusText)
        brokerEdit = findViewById(R.id.brokerEdit)
        portEdit = findViewById(R.id.portEdit)
        usernameEdit = findViewById(R.id.usernameEdit)
        passwordEdit = findViewById(R.id.passwordEdit)
        clientIdEdit = findViewById(R.id.clientIdEdit)
        topicEdit = findViewById(R.id.topicEdit)
        messageEdit = findViewById(R.id.messageEdit)
        logText = findViewById(R.id.logText)
        logScrollView = findViewById(R.id.logScrollView)
        connectButton = findViewById(R.id.connectButton)
        disconnectButton = findViewById(R.id.disconnectButton)
        publishButton = findViewById(R.id.publishButton)
        subscribeButton = findViewById(R.id.subscribeButton)
        startAutoSendButton = findViewById(R.id.startAutoSendButton)
        stopAutoSendButton = findViewById(R.id.stopAutoSendButton)

        // 设置默认值 - 使用MQTT配置信息
        brokerEdit.setText("localhost")
        portEdit.setText("1883")
        usernameEdit.setText("testuser")
        passwordEdit.setText("testpass")
        clientIdEdit.setText("android-client-${System.currentTimeMillis() % 10000}")
        topicEdit.setText("sensor/data/01")
        messageEdit.setText(generate512ByteMessage())

        // 初始状态
        disconnectButton.isEnabled = false
        publishButton.isEnabled = false
        subscribeButton.isEnabled = false
        startAutoSendButton.isEnabled = false
        stopAutoSendButton.isEnabled = false

        // 创建 MQTT 客户端
        try {
            mqttClient = MqttClient()
            log("MQTT 客户端创建成功")
        } catch (e: Exception) {
            log("创建 MQTT 客户端失败: ${e.message}")
            Toast.makeText(this, "创建客户端失败: ${e.message}", Toast.LENGTH_LONG).show()
            return
        }

        // 连接按钮
        connectButton.setOnClickListener {
            connect()
        }

        // 断开按钮
        disconnectButton.setOnClickListener {
            disconnect()
        }

        // 发布按钮
        publishButton.setOnClickListener {
            publish()
        }

        // 订阅按钮
        subscribeButton.setOnClickListener {
            subscribe()
        }

        // 自动发送按钮
        startAutoSendButton.setOnClickListener {
            startAutoSend()
        }

        // 停止自动发送按钮
        stopAutoSendButton.setOnClickListener {
            stopAutoSend()
        }
    }

    private fun connect() {
        val broker = brokerEdit.text.toString().trim()
        val port = portEdit.text.toString().toIntOrNull() ?: 1883
        val username = usernameEdit.text.toString().trim()
        val password = passwordEdit.text.toString().trim()
        val clientId = clientIdEdit.text.toString().trim()

        if (broker.isEmpty() || clientId.isEmpty()) {
            Toast.makeText(this, "请填写 Broker 地址和客户端 ID", Toast.LENGTH_SHORT).show()
            return
        }

        val config = MqttConfig(
            broker = broker,
            port = port,
            clientId = clientId,
            username = username.ifEmpty { null },
            password = password.ifEmpty { null },
            protocolVersion = ProtocolVersion.MQTT_3_1_1
        )

        val callback = object : ConnectionCallback {
            override fun onConnected() {
                runOnUiThread {
                    statusText.text = "状态: 已连接"
                    log("✓ 连接成功")
                    connectButton.isEnabled = false
                    disconnectButton.isEnabled = true
                    publishButton.isEnabled = true
                    subscribeButton.isEnabled = true
                    startAutoSendButton.isEnabled = true
                    stopAutoSendButton.isEnabled = false
                }
            }

            override fun onDisconnected() {
                runOnUiThread {
                    statusText.text = "状态: 未连接"
                    log("✗ 连接断开")
                    connectButton.isEnabled = true
                    disconnectButton.isEnabled = false
                    publishButton.isEnabled = false
                    subscribeButton.isEnabled = false
                    startAutoSendButton.isEnabled = false
                    stopAutoSendButton.isEnabled = false
                    stopAutoSend()
                }
            }

            override fun onError(error: MqttError) {
                runOnUiThread {
                    statusText.text = "状态: 错误"
                    log("✗ 连接错误: $error")
                    Toast.makeText(this@MainActivity, "连接错误: $error", Toast.LENGTH_SHORT).show()
                }
            }
        }

        CoroutineScope(Dispatchers.IO).launch {
            val result = mqttClient?.connect(config, callback) ?: -1
            runOnUiThread {
                if (result == 0) {
                    statusText.text = "状态: 连接中..."
                    log("正在连接到 $broker:$port...")
                } else {
                    log("连接失败，错误码: $result")
                    Toast.makeText(this@MainActivity, "连接失败，错误码: $result", Toast.LENGTH_SHORT).show()
                }
            }
        }
    }

    private fun disconnect() {
        CoroutineScope(Dispatchers.IO).launch {
            val result = mqttClient?.disconnect() ?: -1
            runOnUiThread {
                if (result == 0) {
                    log("断开连接")
                } else {
                    log("断开连接失败，错误码: $result")
                }
            }
        }
    }

    private fun publish() {
        val topic = topicEdit.text.toString().trim()
        val message = messageEdit.text.toString().trim()

        if (topic.isEmpty() || message.isEmpty()) {
            Toast.makeText(this, "请填写主题和消息", Toast.LENGTH_SHORT).show()
            return
        }

        CoroutineScope(Dispatchers.IO).launch {
            val result = mqttClient?.publish(topic, message.toByteArray(), QoS.AT_LEAST_ONCE) ?: -1
            runOnUiThread {
                if (result == 0) {
                    log("✓ 发布消息到 $topic: $message")
                } else {
                    log("✗ 发布失败，错误码: $result")
                    Toast.makeText(this@MainActivity, "发布失败", Toast.LENGTH_SHORT).show()
                }
            }
        }
    }

    private fun subscribe() {
        val topic = topicEdit.text.toString().trim()

        if (topic.isEmpty()) {
            Toast.makeText(this, "请填写主题", Toast.LENGTH_SHORT).show()
            return
        }

        val callback = object : MessageCallback {
            override fun onMessage(message: MqttMessage) {
                runOnUiThread {
                    val payload = String(message.payload, Charsets.UTF_8)
                    val timestamp = System.currentTimeMillis() % 100000
                    val messageText = "[$timestamp] 📨 收到消息\n主题: ${message.topic}\n长度: ${message.payload.size} 字节\nQoS: ${message.qos}\n内容: ${payload.take(100)}...\n${"=".repeat(40)}\n"
                    logText.append(messageText)
                    // 自动滚动到底部
                    logScrollView.post {
                        logScrollView.fullScroll(android.view.View.FOCUS_DOWN)
                    }
                    // 显示 Toast 提示
                    Toast.makeText(this@MainActivity, "收到消息 (${message.payload.size}字节)", Toast.LENGTH_SHORT).show()
                }
            }
        }

        CoroutineScope(Dispatchers.IO).launch {
            val result = mqttClient?.subscribe(topic, QoS.AT_LEAST_ONCE, callback) ?: -1
            runOnUiThread {
                if (result == 0) {
                    log("✓ 订阅主题: $topic")
                } else {
                    log("✗ 订阅失败，错误码: $result")
                    Toast.makeText(this@MainActivity, "订阅失败", Toast.LENGTH_SHORT).show()
                }
            }
        }
    }

    private fun startAutoSend() {
        val topic = topicEdit.text.toString().trim()

        if (topic.isEmpty()) {
            Toast.makeText(this, "请填写主题", Toast.LENGTH_SHORT).show()
            return
        }

        if (isAutoSending) {
            Toast.makeText(this, "自动发送已在运行中", Toast.LENGTH_SHORT).show()
            return
        }

        isAutoSending = true
        messageCount = 0L

        runOnUiThread {
            startAutoSendButton.isEnabled = false
            stopAutoSendButton.isEnabled = true
            log("▶ 开始自动发送消息 (间隔: ${sendInterval}ms, 消息大小: ${messageSize}字节)")
        }

        // 先订阅主题
        val callback = object : MessageCallback {
            override fun onMessage(message: MqttMessage) {
                // 订阅后接收服务器的自动回复
            }
        }

        CoroutineScope(Dispatchers.IO).launch {
            val subscribeResult = mqttClient?.subscribe(topic, QoS.AT_MOST_ONCE, callback) ?: -1
            if (subscribeResult != 0) {
                runOnUiThread {
                    log("✗ 订阅失败，自动发送终止")
                    stopAutoSend()
                    Toast.makeText(this@MainActivity, "订阅失败", Toast.LENGTH_SHORT).show()
                }
                return@launch
            }

            runOnUiThread {
                log("✓ 已订阅主题: $topic，开始发送消息...")
            }

            // 启动自动发送定时任务
            while (isAutoSending) {
                try {
                    val message = generate512ByteMessage(messageCount)
                    val payload = message.toByteArray(Charsets.UTF_8)

                    val result = mqttClient?.publish(topic, payload, QoS.AT_MOST_ONCE) ?: -1

                    if (result == 0) {
                        messageCount++
                        if (messageCount % 10 == 0L) {
                            runOnUiThread {
                                log("📤 已发送 ${messageCount} 条消息")
                            }
                        }
                    } else {
                        runOnUiThread {
                            log("✗ 发送失败，错误码: $result")
                        }
                    }

                    kotlinx.coroutines.delay(sendInterval)
                } catch (e: Exception) {
                    runOnUiThread {
                        log("✗ 发送异常: ${e.message}")
                        stopAutoSend()
                    }
                    break
                }
            }
        }
    }

    private fun stopAutoSend() {
        if (!isAutoSending) {
            return
        }

        isAutoSending = false

        runOnUiThread {
            startAutoSendButton.isEnabled = true
            stopAutoSendButton.isEnabled = false
            log("⏸ 停止自动发送 (共发送 ${messageCount} 条消息)")
        }
    }

    /**
     * 生成512字节的消息
     */
    private fun generate512ByteMessage(count: Long = 0): String {
        val baseMessage = "MQTT测试消息"
        val timestamp = System.currentTimeMillis()
        val prefix = "[$count][$timestamp] "
        val remainingBytes = messageSize - prefix.toByteArray(Charsets.UTF_8).size

        if (remainingBytes <= 0) {
            return prefix.take(messageSize)
        }

        val repeatPattern = "ABCDEFGHIJKLMNOPQRSTUVWXYZ0123456789"
        val repeated = repeatPattern.repeat((remainingBytes / repeatPattern.length) + 1)
        return prefix + repeated.take(remainingBytes)
    }

    /**
     * 生成512字节的消息（用于显示）
     */
    private fun generate512ByteMessage(): String {
        return generate512ByteMessage(0)
    }

    private fun log(message: String) {
        val timestamp = System.currentTimeMillis() % 100000
        logText.append("[$timestamp] $message\n")
        // 自动滚动到底部
        logScrollView.post {
            logScrollView.fullScroll(android.view.View.FOCUS_DOWN)
        }
    }

    override fun onDestroy() {
        super.onDestroy()
        stopAutoSend()
        mqttClient?.destroy()
    }
}
