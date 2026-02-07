use std::fmt;

/// MQTT 错误类型
#[derive(Debug, Clone)]
pub enum MqttError {
    InvalidConfig(String),
    ConnectionFailed(String),
    NetworkError(String),
    ProtocolError(String),
    Timeout,
    NotConnected,
    InvalidTopic(String),
    InvalidQoS,
    TlsError(String),
    MemoryError(String),
}

impl fmt::Display for MqttError {
    fn fmt(&self, f: &mut fmt::Formatter<'_>) -> fmt::Result {
        match self {
            MqttError::InvalidConfig(msg) => write!(f, "Invalid config: {}", msg),
            MqttError::ConnectionFailed(msg) => write!(f, "Connection failed: {}", msg),
            MqttError::NetworkError(msg) => write!(f, "Network error: {}", msg),
            MqttError::ProtocolError(msg) => write!(f, "Protocol error: {}", msg),
            MqttError::Timeout => write!(f, "Operation timeout"),
            MqttError::NotConnected => write!(f, "Not connected"),
            MqttError::InvalidTopic(msg) => write!(f, "Invalid topic: {}", msg),
            MqttError::InvalidQoS => write!(f, "Invalid QoS level"),
            MqttError::TlsError(msg) => write!(f, "TLS error: {}", msg),
            MqttError::MemoryError(msg) => write!(f, "Memory error: {}", msg),
        }
    }
}

impl std::error::Error for MqttError {}

/// 错误码定义（与 contracts/jni-bindings.md 保持一致）
impl MqttError {
    pub fn to_error_code(&self) -> i32 {
        match self {
            MqttError::InvalidConfig(_) => 1,
            MqttError::ConnectionFailed(_) => 2,
            MqttError::NetworkError(_) => 3,
            MqttError::ProtocolError(_) => 4,
            MqttError::Timeout => 5,
            MqttError::NotConnected => 6,
            MqttError::InvalidTopic(_) => 7,
            MqttError::InvalidQoS => 8,
            MqttError::TlsError(_) => 9,
            MqttError::MemoryError(_) => 10,
        }
    }
}
