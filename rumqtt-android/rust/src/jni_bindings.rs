//! JNI 绑定模块
//! 
//! 提供从 Android 层调用 Rust 层的 JNI 函数接口

use jni::objects::{JClass, JObject, JString, JByteArray};
use jni::sys::{jlong, jint, jboolean, jbyteArray, jstring, jobject};
use jni::JNIEnv;
use crate::error::MqttError;
use crate::mqtt_client::{MqttClientWrapper, MqttConfig, TlsConfig, ProtocolVersion, ConnectionState};
use crate::callbacks::CallbackContext;

/// 创建 MqttClient 实例
/// 
/// # Returns
/// Rust 对象指针（jlong），0 表示创建失败
#[no_mangle]
pub extern "system" fn Java_io_rumqtt_android_MqttClient_nativeCreate(
    _env: JNIEnv,
    _class: JClass,
) -> jlong {
    match std::panic::catch_unwind(|| {
        let wrapper = Box::new(MqttClientWrapper::new());
        Box::into_raw(wrapper) as jlong
    }) {
        Ok(handle) => {
            if handle == 0 {
                error!("Failed to create MqttClientWrapper");
            }
            handle
        }
        Err(_) => {
            error!("Panic occurred while creating MqttClientWrapper");
            0
        }
    }
}

/// 销毁 MqttClient 实例并释放资源
/// 
/// # Parameters
/// - `handle`: Rust 对象指针
/// 
/// # Returns
/// 错误码（0 表示成功）
#[no_mangle]
pub extern "system" fn Java_io_rumqtt_android_MqttClient_nativeDestroy(
    _env: JNIEnv,
    _class: JClass,
    handle: jlong,
) -> jint {
    if handle == 0 {
        return MqttError::InvalidConfig("Invalid handle".to_string()).to_error_code();
    }
    
    match std::panic::catch_unwind(|| {
        unsafe {
            let _wrapper = Box::from_raw(handle as *mut MqttClientWrapper);
            // wrapper 在 drop 时自动清理
        }
        0
    }) {
        Ok(code) => code,
        Err(_) => {
            error!("Panic occurred while destroying MqttClientWrapper");
            MqttError::MemoryError("Panic during destroy".to_string()).to_error_code()
        }
    }
}

/// 测试函数：返回字符串
#[no_mangle]
pub extern "system" fn Java_io_rumqtt_android_MqttClient_nativeTestString(
    env: JNIEnv,
    _class: JClass,
) -> jstring {
    match std::panic::catch_unwind(|| {
        env.new_string("Hello from Rust!")
    }) {
        Ok(Ok(jstr)) => jstr.into_raw(),
        Ok(Err(e)) => {
            error!("Failed to create JString: {:?}", e);
            std::ptr::null_mut()
        }
        Err(_) => {
            error!("Panic occurred in nativeTestString");
            std::ptr::null_mut()
        }
    }
}

/// 测试函数：返回整数
#[no_mangle]
pub extern "system" fn Java_io_rumqtt_android_MqttClient_nativeTestInt(
    _env: JNIEnv,
    _class: JClass,
) -> jint {
    match std::panic::catch_unwind(|| {
        42i32
    }) {
        Ok(value) => value,
        Err(_) => {
            error!("Panic occurred in nativeTestInt");
            -1
        }
    }
}

/// 辅助函数：基本类型转换
pub mod helpers {
    use jni::objects::{JString, JByteArray};
    use jni::JNIEnv;
    use jni::sys::jboolean;
    
    /// 将 JString 转换为 Rust String
    pub fn jstring_to_string(env: &mut JNIEnv, jstr: JString) -> Result<String, jni::errors::Error> {
        env.get_string(&jstr).map(|jstr| jstr.to_string_lossy().to_string())
    }
    
    /// 将 Rust String 转换为 JString
    pub fn string_to_jstring(env: &JNIEnv, s: &str) -> Result<jni::sys::jstring, jni::errors::Error> {
        env.new_string(s).map(|jstr| jstr.into_raw())
    }
    
    /// 将 JByteArray 转换为 Vec<u8>
    pub fn jbytearray_to_vec(env: &JNIEnv, jarray: JByteArray) -> Result<Vec<u8>, jni::errors::Error> {
        env.convert_byte_array(jarray)
    }
    
    /// 将 Vec<u8> 转换为 JByteArray
    pub fn vec_to_jbytearray(env: &JNIEnv, vec: &[u8]) -> Result<jni::sys::jbyteArray, jni::errors::Error> {
        let array = env.byte_array_from_slice(vec)?;
        Ok(array.into_raw())
    }
    
    /// 将 Rust bool 转换为 jboolean
    pub fn bool_to_jboolean(b: bool) -> jboolean {
        if b { 1 } else { 0 }
    }
    
    /// 将 jboolean 转换为 Rust bool
    pub fn jboolean_to_bool(b: jboolean) -> bool {
        b != 0
    }
}

/// 从 Java MqttConfig 对象读取配置
pub fn read_mqtt_config(env: &mut JNIEnv, config_obj: &JObject) -> Result<MqttConfig, jni::errors::Error> {
    // get_field 接受 AsRef<JObject>，所以可以传递 &JObject
    let broker_obj = env.get_field(config_obj, "broker", "Ljava/lang/String;")?.l()?;
    let broker = helpers::jstring_to_string(env, broker_obj.into())?;
    
    let port = env.get_field(config_obj, "port", "I")?.i()? as u16;
    
    let client_id_obj = env.get_field(config_obj, "clientId", "Ljava/lang/String;")?.l()?;
    let client_id = helpers::jstring_to_string(env, client_id_obj.into())?;
    
    let username_obj = env.get_field(config_obj, "username", "Ljava/lang/String;")?.l()?;
    let username = if username_obj.is_null() {
        None
    } else {
        Some(helpers::jstring_to_string(env, username_obj.into())?)
    };
    
    let password_obj = env.get_field(config_obj, "password", "Ljava/lang/String;")?.l()?;
    let password = if password_obj.is_null() {
        None
    } else {
        Some(helpers::jstring_to_string(env, password_obj.into())?)
    };
    
    let protocol_version_value = env.get_field(config_obj, "protocolVersion", "Lio/rumqtt/android/ProtocolVersion;")?.l()?;
    let protocol_version = if protocol_version_value.is_null() {
        ProtocolVersion::Mqtt311
    } else {
        let value = env.call_method(protocol_version_value, "getValue", "()I", &[])?
            .i()?;
        if value == 1 {
            ProtocolVersion::Mqtt5
        } else {
            ProtocolVersion::Mqtt311
        }
    };
    
    let tls_config_obj = env.get_field(config_obj, "tlsConfig", "Lio/rumqtt/android/TlsConfig;")?.l()?;
    let tls_config = if tls_config_obj.is_null() {
        None
    } else {
        Some(read_tls_config(env, &tls_config_obj)?)
    };
    
    let keep_alive = env.get_field(config_obj, "keepAlive", "I")?.i()? as u16;
    let clean_session = env.get_field(config_obj, "cleanSession", "Z")?.z()?;
    
    Ok(MqttConfig {
        broker,
        port,
        client_id,
        username,
        password,
        protocol_version,
        tls_config,
        keep_alive,
        clean_session,
    })
}

/// 从 Java TlsConfig 对象读取配置
pub fn read_tls_config(env: &mut JNIEnv, tls_config_obj: &JObject) -> Result<TlsConfig, jni::errors::Error> {
    let ca_cert_path_obj = env.get_field(tls_config_obj, "caCertPath", "Ljava/lang/String;")?.l()?;
    let ca_cert_path = if ca_cert_path_obj.is_null() {
        None
    } else {
        Some(helpers::jstring_to_string(env, ca_cert_path_obj.into())?)
    };
    
    let ca_cert_data_obj = env.get_field(tls_config_obj, "caCertData", "[B")?.l()?;
    let ca_cert_data = if ca_cert_data_obj.is_null() {
        None
    } else {
        Some(helpers::jbytearray_to_vec(env, ca_cert_data_obj.into())?)
    };
    
    let client_cert_path_obj = env.get_field(tls_config_obj, "clientCertPath", "Ljava/lang/String;")?.l()?;
    let client_cert_path = if client_cert_path_obj.is_null() {
        None
    } else {
        Some(helpers::jstring_to_string(env, client_cert_path_obj.into())?)
    };
    
    let client_cert_data_obj = env.get_field(tls_config_obj, "clientCertData", "[B")?.l()?;
    let client_cert_data = if client_cert_data_obj.is_null() {
        None
    } else {
        Some(helpers::jbytearray_to_vec(env, client_cert_data_obj.into())?)
    };
    
    let client_key_path_obj = env.get_field(tls_config_obj, "clientKeyPath", "Ljava/lang/String;")?.l()?;
    let client_key_path = if client_key_path_obj.is_null() {
        None
    } else {
        Some(helpers::jstring_to_string(env, client_key_path_obj.into())?)
    };
    
    let client_key_data_obj = env.get_field(tls_config_obj, "clientKeyData", "[B")?.l()?;
    let client_key_data = if client_key_data_obj.is_null() {
        None
    } else {
        Some(helpers::jbytearray_to_vec(env, client_key_data_obj.into())?)
    };
    
    let server_name_obj = env.get_field(tls_config_obj, "serverName", "Ljava/lang/String;")?.l()?;
    let server_name = if server_name_obj.is_null() {
        None
    } else {
        Some(helpers::jstring_to_string(env, server_name_obj.into())?)
    };
    
    let verify_hostname = env.get_field(tls_config_obj, "verifyHostname", "Z")?.z()?;
    
    Ok(TlsConfig {
        ca_cert_path,
        ca_cert_data,
        client_cert_path,
        client_cert_data,
        client_key_path,
        client_key_data,
        server_name,
        verify_hostname,
    })
}

/// 连接到 MQTT 服务器
#[no_mangle]
pub extern "system" fn Java_io_rumqtt_android_MqttClient_nativeConnect(
    mut env: JNIEnv,
    _class: JClass,
    handle: jlong,
    config: jobject,
    connection_callback: jobject,
) -> jint {
    info!("nativeConnect called, handle={}", handle);
    
    if handle == 0 {
        error!("Invalid handle in nativeConnect");
        return MqttError::InvalidConfig("Invalid handle".to_string()).to_error_code();
    }
    
    let config_obj = unsafe { JObject::from_raw(config) };
    let callback_obj = unsafe { JObject::from_raw(connection_callback) };
    
        // 读取配置（在 catch_unwind 外部）
        let mqtt_config = match read_mqtt_config(&mut env, &config_obj) {
        Ok(cfg) => {
            info!("Config read successfully: broker={}, port={}, client_id={}", 
                  cfg.broker, cfg.port, cfg.client_id);
            cfg
        },
        Err(e) => {
            error!("Failed to read MqttConfig: {:?}", e);
            return MqttError::InvalidConfig("Failed to read config".to_string()).to_error_code();
        }
    };
    
    // 创建回调上下文（在 catch_unwind 外部）
    let callback_context = match CallbackContext::new(&env, callback_obj) {
        Ok(ctx) => {
            info!("Callback context created successfully");
            ctx
        },
        Err(e) => {
            error!("Failed to create callback context: {:?}", e);
            return MqttError::MemoryError("Failed to create callback".to_string()).to_error_code();
        }
    };
    
    // 在 catch_unwind 内部执行 Rust 操作
    match std::panic::catch_unwind(|| {
        unsafe {
            let wrapper = &mut *(handle as *mut MqttClientWrapper);
            info!("Calling wrapper.connect()...");
            match wrapper.connect(mqtt_config, callback_context) {
                Ok(_) => {
                    info!("wrapper.connect() returned Ok");
                    0
                },
                Err(e) => {
                    error!("Connection failed: {}", e);
                    e.to_error_code()
                }
            }
        }
    }) {
        Ok(code) => {
            info!("nativeConnect returning code: {}", code);
            code
        },
        Err(_) => {
            error!("Panic occurred in nativeConnect");
            if let Err(e) = env.throw_new("java/lang/RuntimeException", "Panic in nativeConnect") {
                error!("Failed to throw exception: {:?}", e);
            }
            MqttError::MemoryError("Panic during connect".to_string()).to_error_code()
        }
    }
}

/// 断开 MQTT 连接
#[no_mangle]
pub extern "system" fn Java_io_rumqtt_android_MqttClient_nativeDisconnect(
    mut env: JNIEnv,
    _class: JClass,
    handle: jlong,
) -> jint {
    if handle == 0 {
        return MqttError::InvalidConfig("Invalid handle".to_string()).to_error_code();
    }
    
    match std::panic::catch_unwind(|| {
        unsafe {
            let wrapper = &mut *(handle as *mut MqttClientWrapper);
            match wrapper.disconnect() {
                Ok(_) => 0,
                Err(e) => {
                    error!("Disconnect failed: {}", e);
                    e.to_error_code()
                }
            }
        }
    }) {
        Ok(code) => code,
        Err(_) => {
            error!("Panic occurred in nativeDisconnect");
            if let Err(e) = env.throw_new("java/lang/RuntimeException", "Panic in nativeDisconnect") {
                error!("Failed to throw exception: {:?}", e);
            }
            MqttError::MemoryError("Panic during disconnect".to_string()).to_error_code()
        }
    }
}

/// 获取当前连接状态
#[no_mangle]
pub extern "system" fn Java_io_rumqtt_android_MqttClient_nativeGetConnectionState(
    _env: JNIEnv,
    _class: JClass,
    handle: jlong,
) -> jint {
    if handle == 0 {
        return ConnectionState::Disconnected as jint;
    }
    
    match std::panic::catch_unwind(|| {
        unsafe {
            let wrapper = &*(handle as *const MqttClientWrapper);
            wrapper.get_state() as jint
        }
    }) {
        Ok(state) => state,
        Err(_) => {
            error!("Panic occurred in nativeGetConnectionState");
            ConnectionState::Error as jint
        }
    }
}

/// 发布 MQTT 消息
#[no_mangle]
pub extern "system" fn Java_io_rumqtt_android_MqttClient_nativePublish(
    mut env: JNIEnv,
    _class: JClass,
    handle: jlong,
    topic: jstring,
    payload: jbyteArray,
    qos: jint,
    retain: jboolean,
) -> jint {
    if handle == 0 {
        return MqttError::InvalidConfig("Invalid handle".to_string()).to_error_code();
    }
    
    // 在 catch_unwind 外部进行 JNI 操作
        let topic_str = match helpers::jstring_to_string(&mut env, unsafe { JString::from_raw(topic) }) {
        Ok(s) => s,
        Err(e) => {
            error!("Failed to read topic: {:?}", e);
            return MqttError::InvalidTopic("Failed to read topic".to_string()).to_error_code();
        }
    };
    
    let payload_vec = match helpers::jbytearray_to_vec(&env, unsafe { JByteArray::from_raw(payload) }) {
        Ok(v) => v,
        Err(e) => {
            error!("Failed to read payload: {:?}", e);
            return MqttError::InvalidConfig("Failed to read payload".to_string()).to_error_code();
        }
    };
    
    let qos_u8 = qos as u8;
    if qos_u8 > 2 {
        return MqttError::InvalidQoS.to_error_code();
    }
    
    let retain_bool = helpers::jboolean_to_bool(retain);
    
    // 在 catch_unwind 内部执行 Rust 操作
    match std::panic::catch_unwind(|| {
        unsafe {
            let wrapper = &*(handle as *const MqttClientWrapper);
            match wrapper.publish(topic_str, payload_vec, qos_u8, retain_bool) {
                Ok(_) => 0,
                Err(e) => {
                    error!("Publish failed: {}", e);
                    e.to_error_code()
                }
            }
        }
    }) {
        Ok(code) => code,
        Err(_) => {
            error!("Panic occurred in nativePublish");
            if let Err(e) = env.throw_new("java/lang/RuntimeException", "Panic in nativePublish") {
                error!("Failed to throw exception: {:?}", e);
            }
            MqttError::MemoryError("Panic during publish".to_string()).to_error_code()
        }
    }
}

/// 订阅 MQTT 主题
#[no_mangle]
pub extern "system" fn Java_io_rumqtt_android_MqttClient_nativeSubscribe(
    mut env: JNIEnv,
    _class: JClass,
    handle: jlong,
    topic: jstring,
    qos: jint,
    message_callback: jobject,
) -> jint {
    if handle == 0 {
        return MqttError::InvalidConfig("Invalid handle".to_string()).to_error_code();
    }
    
    // 在 catch_unwind 外部进行 JNI 操作
        let topic_str = match helpers::jstring_to_string(&mut env, unsafe { JString::from_raw(topic) }) {
        Ok(s) => s,
        Err(e) => {
            error!("Failed to read topic: {:?}", e);
            return MqttError::InvalidTopic("Failed to read topic".to_string()).to_error_code();
        }
    };
    
    let qos_u8 = qos as u8;
    if qos_u8 > 2 {
        return MqttError::InvalidQoS.to_error_code();
    }
    
    let callback_obj = unsafe { JObject::from_raw(message_callback) };
    let callback_context = match CallbackContext::new(&env, callback_obj) {
        Ok(ctx) => ctx,
        Err(e) => {
            error!("Failed to create callback context: {:?}", e);
            return MqttError::MemoryError("Failed to create callback".to_string()).to_error_code();
        }
    };
    
    // 在 catch_unwind 内部执行 Rust 操作
    match std::panic::catch_unwind(|| {
        unsafe {
            let wrapper = &mut *(handle as *mut MqttClientWrapper);
            match wrapper.subscribe(topic_str, qos_u8, callback_context) {
                Ok(_) => 0,
                Err(e) => {
                    error!("Subscribe failed: {}", e);
                    e.to_error_code()
                }
            }
        }
    }) {
        Ok(code) => code,
        Err(_) => {
            error!("Panic occurred in nativeSubscribe");
            if let Err(e) = env.throw_new("java/lang/RuntimeException", "Panic in nativeSubscribe") {
                error!("Failed to throw exception: {:?}", e);
            }
            MqttError::MemoryError("Panic during subscribe".to_string()).to_error_code()
        }
    }
}

/// 取消订阅 MQTT 主题
#[no_mangle]
pub extern "system" fn Java_io_rumqtt_android_MqttClient_nativeUnsubscribe(
    mut env: JNIEnv,
    _class: JClass,
    handle: jlong,
    topic: jstring,
) -> jint {
    if handle == 0 {
        return MqttError::InvalidConfig("Invalid handle".to_string()).to_error_code();
    }
    
    // 在 catch_unwind 外部进行 JNI 操作
        let topic_str = match helpers::jstring_to_string(&mut env, unsafe { JString::from_raw(topic) }) {
        Ok(s) => s,
        Err(e) => {
            error!("Failed to read topic: {:?}", e);
            return MqttError::InvalidTopic("Failed to read topic".to_string()).to_error_code();
        }
    };
    
    // 在 catch_unwind 内部执行 Rust 操作
    match std::panic::catch_unwind(|| {
        unsafe {
            let wrapper = &*(handle as *const MqttClientWrapper);
            match wrapper.unsubscribe(topic_str) {
                Ok(_) => 0,
                Err(e) => {
                    error!("Unsubscribe failed: {}", e);
                    e.to_error_code()
                }
            }
        }
    }) {
        Ok(code) => code,
        Err(_) => {
            error!("Panic occurred in nativeUnsubscribe");
            if let Err(e) = env.throw_new("java/lang/RuntimeException", "Panic in nativeUnsubscribe") {
                error!("Failed to throw exception: {:?}", e);
            }
            MqttError::MemoryError("Panic during unsubscribe".to_string()).to_error_code()
        }
    }
}
