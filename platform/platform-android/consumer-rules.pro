-keep class top.kagg886.mkmb.binding.MMKVNativeJNI { *; }
-keep interface top.kagg886.mkmb.binding.MMKVNative$Logger { *; }
-keepclassmembers class * implements top.kagg886.mkmb.binding.MMKVNative$Logger {
    void log(int, java.lang.String, java.lang.String);
}
