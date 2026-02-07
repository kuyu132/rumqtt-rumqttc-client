//! Rumqtt Android SDK - Rust JNI 绑定层
//! 
//! 提供 MQTT 客户端功能的 Rust 实现，通过 JNI 暴露给 Android 层

#[macro_use]
extern crate log;

pub mod error;
pub mod callbacks;
pub mod jni_bindings;
pub mod mqtt_client;

/// JNI 初始化函数
/// 
/// 当 Android 加载 .so 库时调用
#[no_mangle]
pub extern "system" fn JNI_OnLoad(_vm: jni::JavaVM, _reserved: *mut std::ffi::c_void) -> jni::sys::jint {
    // 初始化日志（Android 上使用 android_logger）
    #[cfg(target_os = "android")]
    {
        android_logger::init_once(
            android_logger::Config::default()
                .with_max_level(log::LevelFilter::Debug)
                .with_tag("RumqttAndroid"),
        );
    }
    
    #[cfg(not(target_os = "android"))]
    {
        env_logger::init();
    }
    
    info!("Rumqtt Android SDK JNI library loaded");
    
    jni::sys::JNI_VERSION_1_6
}

/// JNI 清理函数
/// 
/// 当 Android 卸载 .so 库时调用
#[no_mangle]
pub extern "system" fn JNI_OnUnload(_vm: jni::JavaVM, _reserved: *mut std::ffi::c_void) {
    info!("Rumqtt Android SDK JNI library unloaded");
}
