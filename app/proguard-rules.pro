# HostChat release rules (R8)

# Keep line numbers for crash diagnostics
-keepattributes SourceFile,LineNumberTable
-renamesourcefileattribute SourceFile

# Kotlin/Coroutines
-keepnames class kotlinx.coroutines.internal.MainDispatcherFactory {}
-keepnames class kotlinx.coroutines.CoroutineExceptionHandler {}
-dontwarn kotlinx.coroutines.**

# OkHttp / Okio / TLS (platform classes are optional on Android)
-dontwarn okhttp3.**
-dontwarn okio.**
-dontwarn org.conscrypt.**
-dontwarn org.bouncycastle.**
-dontwarn org.openjsse.**
-keep class okhttp3.** { *; }
-keep interface okhttp3.** { *; }
-keep class okio.** { *; }

# Android security-crypto / Tink (used by EncryptedSharedPreferences)
-dontwarn com.google.crypto.tink.**
-dontwarn com.google.errorprone.annotations.**

# Keep app model/data classes (JSON parsing / reflection safety)
-keep class com.example.openwebuimobile.data.** { *; }

# WebView / JS interfaces (none now, but keep safe)
-keepclassmembers class * {
    @android.webkit.JavascriptInterface <methods>;
}

# Audio / media record/playback classes are framework classes; no app keep rules needed.