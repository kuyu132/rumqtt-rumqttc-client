# Add project specific ProGuard rules here.
# You can control the set of applied configuration files using the
# proguardFiles setting in build.gradle.

# Keep native library
-keep class io.rumqtt.android.** { *; }

# Keep JNI methods
-keepclasseswithmembernames class * {
    native <methods>;
}
