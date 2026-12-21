# Keep JNA native dispatch and UniFFI generated bindings intact under R8
-keep class com.sun.jna.** { *; }
-keep class * implements com.sun.jna.** { *; }
-keep class uniffi.ielts_core.** { *; }
-dontwarn java.awt.**
-dontwarn com.sun.jna.**

# Keep WorkManager worker constructors
-keep class com.ieltsmastery.app.data.ApkDownloadWorker { *; }
