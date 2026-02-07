//! MQTT 客户端包装模块
//! 
//! 封装 rumqttc 客户端，提供 JNI 友好的接口

use crate::error::MqttError;
use crate::callbacks::CallbackContext;
use std::sync::{Arc, Mutex};
use std::time::Duration;
use std::thread;
use tokio::runtime::Builder;
use rumqttc::AsyncClient;

/// MQTT 客户端包装结构
/// 
/// 持有 rumqttc 客户端实例和相关状态
pub struct MqttClientWrapper {
    client: Option<AsyncClient>,
    runtime_handle: Option<thread::JoinHandle<()>>,
    connection_callback: Option<CallbackContext>,
    message_callback: Arc<Mutex<Option<CallbackContext>>>,
    state: Arc<Mutex<ConnectionState>>,
}

/// MQTT 配置结构
#[derive(Debug, Clone)]
pub struct MqttConfig {
    pub broker: String,
    pub port: u16,
    pub client_id: String,
    pub username: Option<String>,
    pub password: Option<String>,
    pub protocol_version: ProtocolVersion,
    pub tls_config: Option<TlsConfig>,
    pub keep_alive: u16,
    pub clean_session: bool,
}

/// TLS 配置结构
#[derive(Debug, Clone)]
pub struct TlsConfig {
    pub ca_cert_path: Option<String>,
    pub ca_cert_data: Option<Vec<u8>>,
    pub client_cert_path: Option<String>,
    pub client_cert_data: Option<Vec<u8>>,
    pub client_key_path: Option<String>,
    pub client_key_data: Option<Vec<u8>>,
    pub server_name: Option<String>,
    pub verify_hostname: bool,
}

/// 协议版本枚举
#[derive(Debug, Clone, Copy, PartialEq, Eq)]
pub enum ProtocolVersion {
    Mqtt311 = 0,
    Mqtt5 = 1,
}

/// 连接状态枚举
#[derive(Debug, Clone, Copy, PartialEq, Eq)]
pub enum ConnectionState {
    Disconnected = 0,
    Connecting = 1,
    Connected = 2,
    Disconnecting = 3,
    Error = 4,
}

impl MqttClientWrapper {
    /// 创建新的 MqttClientWrapper 实例
    pub fn new() -> Self {
        Self {
            client: None,
            runtime_handle: None,
            connection_callback: None,
            message_callback: Arc::new(Mutex::new(None)),
            state: Arc::new(Mutex::new(ConnectionState::Disconnected)),
        }
    }
    
    /// 获取当前连接状态
    pub fn get_state(&self) -> ConnectionState {
        *self.state.lock().unwrap()
    }
    
    /// 设置连接状态
    pub fn set_state(&self, state: ConnectionState) {
        *self.state.lock().unwrap() = state;
    }
    
    /// 连接到 MQTT 服务器
    pub fn connect(&mut self, config: MqttConfig, callback: CallbackContext) -> Result<(), MqttError> {
        // 如果已经在连接中或已连接，先断开
        if self.get_state() != ConnectionState::Disconnected {
            // 尝试清理之前的连接
            let _ = self.disconnect();
            // 等待一小段时间确保状态重置
            std::thread::sleep(std::time::Duration::from_millis(100));
        }
        
        // 再次检查状态
        if self.get_state() != ConnectionState::Disconnected {
            return Err(MqttError::NotConnected);
        }
        
        self.set_state(ConnectionState::Connecting);
        self.connection_callback = Some(callback);
        
        // 创建 MQTT 选项
        let mut mqtt_options = rumqttc::MqttOptions::new(
            &config.client_id,
            &config.broker,
            config.port,
        );
        
        mqtt_options.set_keep_alive(Duration::from_secs(config.keep_alive as u64));
        mqtt_options.set_clean_session(config.clean_session);
        
        if let (Some(username), Some(password)) = (&config.username, &config.password) {
            info!("Setting credentials for user: {}", username);
            mqtt_options.set_credentials(username, password);
        } else {
            info!("No credentials provided");
        }
        
        // 配置 TLS（如果需要）
        if let Some(_tls_config) = &config.tls_config {
            // TODO: 实现 TLS 配置
            // 目前使用默认 TLS 配置
            #[cfg(feature = "use-rustls")]
            {
                mqtt_options.set_transport(rumqttc::Transport::tls_with_default_config());
            }
        }
        
        info!("Creating MQTT client for {}:{}", &config.broker, config.port);
        let (client, mut eventloop) = rumqttc::AsyncClient::new(mqtt_options, 10);
        
        info!("MQTT client created, starting event loop in background thread...");
        
        // 在单独的线程中运行 runtime 和事件循环
        let state_clone = Arc::clone(&self.state);
        let connection_callback_clone = self.connection_callback.clone();
        let message_callback_clone = Arc::clone(&self.message_callback);
        
        let runtime_handle = thread::spawn(move || {
            info!("Event loop thread started");
            // 在当前线程中创建 runtime
            let runtime = Builder::new_current_thread()
                .enable_all()
                .build()
                .expect("Failed to create runtime");
            
            runtime.block_on(async move {
                info!("Event loop started, waiting for connection...");
                loop {
                    match eventloop.poll().await {
                        Ok(event) => {
                            match event {
                                rumqttc::Event::Incoming(rumqttc::Incoming::ConnAck(ack)) => {
                                    info!("Received ConnAck: code={:?}", ack.code);
                                    if ack.code == rumqttc::ConnectReturnCode::Success {
                                        info!("Connection successful!");
                                        *state_clone.lock().unwrap() = ConnectionState::Connected;
                                        if let Some(ref callback) = connection_callback_clone {
                                            if let Err(e) = callback.on_connected() {
                                                error!("Failed to call onConnected callback: {:?}", e);
                                            }
                                        }
                                    } else {
                                        // 连接被拒绝
                                        error!("Connection refused: {:?}", ack.code);
                                        *state_clone.lock().unwrap() = ConnectionState::Disconnected;
                                        if let Some(ref callback) = connection_callback_clone {
                                            let error_msg = format!("Connection refused: {:?}", ack.code);
                                            if let Err(e) = callback.on_error(2, &error_msg) { // 错误码2 = ConnectionFailed
                                                error!("Failed to call onError callback: {:?}", e);
                                            }
                                        }
                                    }
                                }
                                rumqttc::Event::Incoming(rumqttc::Incoming::Disconnect) => {
                                    info!("Received Disconnect event");
                                    *state_clone.lock().unwrap() = ConnectionState::Disconnected;
                                    if let Some(ref callback) = connection_callback_clone {
                                        if let Err(e) = callback.on_disconnected() {
                                            error!("Failed to call onDisconnected callback: {:?}", e);
                                        }
                                    }
                                }
                            rumqttc::Event::Incoming(rumqttc::Incoming::Publish(publish)) => {
                                // 处理接收到的消息
                                // 只有在连接状态下才处理消息
                                let current_state = *state_clone.lock().unwrap();
                                if current_state == ConnectionState::Connected {
                                    if let Some(ref callback) = *message_callback_clone.lock().unwrap() {
                                        let topic = publish.topic.clone();
                                        let payload = publish.payload.to_vec();
                                        let qos = publish.qos as u8;
                                        
                                        if let Err(e) = callback.on_message(&topic, &payload, qos) {
                                            error!("Failed to call onMessage callback: {:?}", e);
                                            // 如果回调失败，不中断事件循环，只记录错误
                                        }
                                    }
                                } else {
                                    debug!("Ignoring message in state: {:?}", current_state);
                                }
                            }
                                rumqttc::Event::Outgoing(_) => {
                                    // 输出事件，可以忽略或记录
                                }
                                _ => {
                                    debug!("Received other event: {:?}", event);
                                }
                            }
                        }
                        Err(e) => {
                            error!("Event loop error: {:?}", e);
                            *state_clone.lock().unwrap() = ConnectionState::Disconnected;
                            if let Some(ref callback) = connection_callback_clone {
                                let error_msg = format!("Event loop error: {:?}", e);
                                if let Err(cb_err) = callback.on_error(3, &error_msg) { // 错误码3 = NetworkError
                                    error!("Failed to call onError callback: {:?}", cb_err);
                                }
                            }
                            break;
                        }
                    }
                }
                // 事件循环结束，重置状态
                info!("Event loop ended");
                *state_clone.lock().unwrap() = ConnectionState::Disconnected;
            });
        });
        
        self.client = Some(client);
        self.runtime_handle = Some(runtime_handle);
        
        // 保存消息回调引用（需要在事件循环中使用）
        // 注意：这里需要将 message_callback 也传递给事件循环
        // 为了简化，我们在事件循环中使用 Arc<Mutex<Option<CallbackContext>>>
        
        Ok(())
    }
    
    /// 断开连接
    pub fn disconnect(&mut self) -> Result<(), MqttError> {
        if let Some(client) = &self.client {
            // 创建一个临时的 runtime 来调用 disconnect
            let runtime = Builder::new_current_thread()
                .enable_all()
                .build()
                .map_err(|e| MqttError::MemoryError(format!("Failed to create runtime: {}", e)))?;
            
            runtime.block_on(async {
                let _ = client.disconnect().await;
            });
        }
        
        // 停止事件循环线程
        if let Some(handle) = self.runtime_handle.take() {
            // 注意：thread::JoinHandle 没有 abort 方法，我们需要通过其他方式停止
            // 实际上，当 client.disconnect() 被调用时，事件循环应该会自然退出
            // 这里我们只是等待线程结束
            let _ = handle.join();
        }
        
        self.set_state(ConnectionState::Disconnected);
        self.client = None;
        
        Ok(())
    }
    
    /// 发布消息
    pub fn publish(&self, topic: String, payload: Vec<u8>, qos: u8, retain: bool) -> Result<(), MqttError> {
        if self.get_state() != ConnectionState::Connected {
            return Err(MqttError::NotConnected);
        }
        
        let client = self.client.as_ref().ok_or(MqttError::NotConnected)?;
        
        let qos_level = match qos {
            0 => rumqttc::QoS::AtMostOnce,
            1 => rumqttc::QoS::AtLeastOnce,
            2 => rumqttc::QoS::ExactlyOnce,
            _ => return Err(MqttError::InvalidQoS),
        };
        
        // 创建一个临时的 runtime 来调用 publish
        let runtime = Builder::new_current_thread()
            .enable_all()
            .build()
            .map_err(|e| MqttError::MemoryError(format!("Failed to create runtime: {}", e)))?;
        
        runtime.block_on(async {
            client.publish(&topic, qos_level, retain, payload).await
        }).map_err(|e| {
            MqttError::NetworkError(format!("Failed to publish: {:?}", e))
        })?;
        
        Ok(())
    }
    
    /// 订阅主题
    pub fn subscribe(&mut self, topic: String, qos: u8, callback: CallbackContext) -> Result<(), MqttError> {
        if self.get_state() != ConnectionState::Connected {
            return Err(MqttError::NotConnected);
        }
        
        let client = self.client.as_ref().ok_or(MqttError::NotConnected)?;
        
        let qos_level = match qos {
            0 => rumqttc::QoS::AtMostOnce,
            1 => rumqttc::QoS::AtLeastOnce,
            2 => rumqttc::QoS::ExactlyOnce,
            _ => return Err(MqttError::InvalidQoS),
        };
        
        *self.message_callback.lock().unwrap() = Some(callback);
        
        // 创建一个临时的 runtime 来调用 subscribe
        let runtime = Builder::new_current_thread()
            .enable_all()
            .build()
            .map_err(|e| MqttError::MemoryError(format!("Failed to create runtime: {}", e)))?;
        
        runtime.block_on(async {
            client.subscribe(&topic, qos_level).await
        }).map_err(|e| {
            MqttError::NetworkError(format!("Failed to subscribe: {:?}", e))
        })?;
        
        Ok(())
    }
    
    /// 取消订阅主题
    pub fn unsubscribe(&self, topic: String) -> Result<(), MqttError> {
        if self.get_state() != ConnectionState::Connected {
            return Err(MqttError::NotConnected);
        }
        
        let client = self.client.as_ref().ok_or(MqttError::NotConnected)?;
        
        // 创建一个临时的 runtime 来调用 unsubscribe
        let runtime = Builder::new_current_thread()
            .enable_all()
            .build()
            .map_err(|e| MqttError::MemoryError(format!("Failed to create runtime: {}", e)))?;
        
        runtime.block_on(async {
            client.unsubscribe(&topic).await
        }).map_err(|e| {
            MqttError::NetworkError(format!("Failed to unsubscribe: {:?}", e))
        })?;
        
        Ok(())
    }
}

impl Drop for MqttClientWrapper {
    fn drop(&mut self) {
        // 断开连接
        let _ = self.disconnect();
        
        // 清理回调引用
        self.connection_callback = None;
        *self.message_callback.lock().unwrap() = None;
    }
}
