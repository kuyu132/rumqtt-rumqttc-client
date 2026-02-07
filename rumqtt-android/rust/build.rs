fn main() {
    // Tell Cargo to rerun this build script if build.rs changes
    println!("cargo:rerun-if-changed=build.rs");
    
    // Link against the JNI library
    if cfg!(target_os = "android") {
        println!("cargo:rustc-link-lib=jni");
    }
}
