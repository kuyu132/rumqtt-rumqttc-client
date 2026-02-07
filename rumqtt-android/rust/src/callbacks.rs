use jni::objects::{GlobalRef, JObject, JValue};
use jni::JNIEnv;
use jni::JavaVM;
use std::sync::Arc;

/// 回调上下文，持有 JavaVM 和回调对象的 GlobalRef
pub struct CallbackContext {
    pub java_vm: Arc<JavaVM>,
    pub callback: GlobalRef,
}

impl CallbackContext {
    /// 创建新的回调上下文
    pub fn new(env: &JNIEnv, callback: JObject) -> Result<Self, jni::errors::Error> {
        let java_vm = env.get_java_vm()?;
        let global_ref = env.new_global_ref(callback)?;
        
        Ok(Self {
            java_vm: Arc::new(java_vm),
            callback: global_ref,
        })
    }
    
    /// 在回调线程中获取 JNIEnv
    pub fn get_env(&self) -> Result<jni::JNIEnv<'_>, jni::errors::Error> {
        self.java_vm.attach_current_thread_as_daemon()
    }
    
    /// 调用连接成功回调
    pub fn on_connected(&self) -> Result<(), jni::errors::Error> {
        let mut env = self.get_env()?;
        let callback_obj = self.callback.as_obj();
        
        env.call_method(
            callback_obj,
            "onConnected",
            "()V",
            &[],
        )?;
        
        Ok(())
    }
    
    /// 调用断开连接回调
    pub fn on_disconnected(&self) -> Result<(), jni::errors::Error> {
        let mut env = self.get_env()?;
        let callback_obj = self.callback.as_obj();
        
        env.call_method(
            callback_obj,
            "onDisconnected",
            "()V",
            &[],
        )?;
        
        Ok(())
    }
    
    /// 调用错误回调
    pub fn on_error(&self, error_code: i32, error_message: &str) -> Result<(), jni::errors::Error> {
        let mut env = self.get_env()?;
        let callback_obj = self.callback.as_obj();
        
        // 创建 MqttError 对象
        let error_class = env.find_class("io/rumqtt/android/MqttError")?;
        let error_str = env.new_string(error_message)?;
        
        // 使用 fromErrorCode 静态方法创建错误对象
        let error_obj = env.call_static_method(
            error_class,
            "fromErrorCode",
            "(ILjava/lang/String;)Lio/rumqtt/android/MqttError;",
            &[error_code.into(), (&error_str).into()],
        )?;
        
        env.call_method(
            callback_obj,
            "onError",
            "(Lio/rumqtt/android/MqttError;)V",
            &[(&error_obj).into()],
        )?;
        
        Ok(())
    }
    
    /// 调用消息回调
    pub fn on_message(&self, topic: &str, payload: &[u8], qos: u8) -> Result<(), jni::errors::Error> {
        let mut env = self.get_env()?;
        let callback_obj = self.callback.as_obj();
        
        // 先清除任何待处理的异常
        if let Ok(true) = env.exception_check() {
            env.exception_clear()?;
        }
        
        // 创建主题字符串
        let topic_str = env.new_string(topic)?;
        
        // 创建载荷字节数组
        let payload_array = env.byte_array_from_slice(payload)?;
        
        // 创建 QoS 枚举
        let qos_class = env.find_class("io/rumqtt/android/QoS")?;
        let qos_enum = match qos {
            0 => env.get_static_field(qos_class, "AT_MOST_ONCE", "Lio/rumqtt/android/QoS;")?.l()?,
            1 => env.get_static_field(qos_class, "AT_LEAST_ONCE", "Lio/rumqtt/android/QoS;")?.l()?,
            2 => env.get_static_field(qos_class, "EXACTLY_ONCE", "Lio/rumqtt/android/QoS;")?.l()?,
            _ => return Err(jni::errors::Error::JavaException),
        };
        
        // 创建 retain boolean (false) - JNI bool 是 u8，0 表示 false
        let retain = JValue::Bool(0);
        
        // 从回调对象获取类加载器来加载 MqttMessage 类
        let callback_class = env.get_object_class(callback_obj)?;
        let class_loader_result = env.call_method(
            callback_class,
            "getClassLoader",
            "()Ljava/lang/ClassLoader;",
            &[],
        );
        
        let message_class: jni::objects::JClass = match class_loader_result {
            Ok(class_loader) => {
                let class_loader_obj = class_loader.l()?;
                let class_name = env.new_string("io.rumqtt.android.MqttMessage")?;
                let loaded_class_result = env.call_method(
                    class_loader_obj,
                    "loadClass",
                    "(Ljava/lang/String;)Ljava/lang/Class;",
                    &[(&class_name).into()],
                );
                
                match loaded_class_result {
                    Ok(cls) => {
                        // 将 JObject 转换为 JClass
                        let cls_obj = cls.l()?;
                        unsafe { jni::objects::JClass::from_raw(cls_obj.into_raw()) }
                    }
                    Err(_) => {
                        // 如果通过类加载器加载失败，尝试直接查找
                        env.find_class("io/rumqtt/android/MqttMessage")?
                    }
                }
            }
            Err(_) => {
                // 如果获取类加载器失败，直接查找类
                env.find_class("io/rumqtt/android/MqttMessage")?
            }
        };
        
        // 创建 MqttMessage 对象 - Kotlin data class 构造函数签名
        // 注意：Kotlin data class 的构造函数参数顺序：topic, payload, qos, retain, packetId
        // 但 packetId 是可选的，所以使用 (Ljava/lang/String;[BLio/rumqtt/android/QoS;Z)V
        let message_obj = env.new_object(
            message_class,
            "(Ljava/lang/String;[BLio/rumqtt/android/QoS;Z)V",
            &[(&topic_str).into(), (&payload_array).into(), (&qos_enum).into(), retain],
        )?;
        
        // 检查是否有异常
        if let Ok(true) = env.exception_check() {
            env.exception_clear()?;
            return Err(jni::errors::Error::JavaException);
        }
        
        // 调用回调
        env.call_method(
            callback_obj,
            "onMessage",
            "(Lio/rumqtt/android/MqttMessage;)V",
            &[(&message_obj).into()],
        )?;
        
        // 检查回调调用是否有异常
        if let Ok(true) = env.exception_check() {
            env.exception_clear()?;
        }
        
        Ok(())
    }
}

impl Clone for CallbackContext {
    fn clone(&self) -> Self {
        Self {
            java_vm: Arc::clone(&self.java_vm),
            callback: self.callback.clone(),
        }
    }
}

impl Drop for CallbackContext {
    fn drop(&mut self) {
        // GlobalRef 会在 JNIEnv 销毁时自动释放
        // 这里可以添加额外的清理逻辑
    }
}
