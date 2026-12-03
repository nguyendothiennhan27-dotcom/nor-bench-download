# Giữ nguyên các hàm giao diện HTML gọi qua NorNative (nếu bị đổi tên thì app mất chức năng).
-keepclassmembers class com.norbench.app.NorBridge {
    @android.webkit.JavascriptInterface <methods>;
}
# Lõi C++ gọi qua JNI theo tên hàm: không được đổi tên.
-keep class com.norbench.app.NativeCore { *; }
-keepclasseswithmembernames class * {
    native <methods>;
}
-keepattributes *Annotation*
