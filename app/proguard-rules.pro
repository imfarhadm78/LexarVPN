# Lexar VPN ProGuard Rules

# Remove all Log calls in release
-assumenosideeffects class android.util.Log {
    public static int v(...);
    public static int d(...);
    public static int i(...);
    public static int w(...);
    public static int e(...);
}

# WireGuard library
-keep class com.wireguard.** { *; }
-dontwarn com.wireguard.**

# AmneziaWG
-keep class com.wireguard.android.** { *; }

# NDK / JNI
-keepclasseswithmembernames class * {
    native <methods>;
}
-keep class com.lexar.vpn.crypto.NativeCrypto { *; }

# Room
-keep class * extends androidx.room.RoomDatabase
-dontwarn androidx.room.paging.**

# Kotlin Coroutines
-keepnames class kotlinx.coroutines.internal.MainDispatcherFactory {}
-keepnames class kotlinx.coroutines.CoroutineExceptionHandler {}
-keepclassmembers class kotlinx.coroutines.** {
    volatile <fields>;
}

# Hilt
-keep class dagger.hilt.** { *; }
-keep class javax.inject.** { *; }
-keep class * extends dagger.hilt.android.internal.managers.ViewComponentManager$FragmentContextWrapper { *; }

# Compose
-dontwarn androidx.compose.**
-keep class androidx.compose.** { *; }

# ML Kit
-keep class com.google.mlkit.** { *; }
-dontwarn com.google.mlkit.**

# Keep native methods
-keepclasseswithmembernames class * {
    native <methods>;
}

# Obfuscation: rename to generic names
-repackageclasses ''
-allowaccessmodification
-overloadaggressively

# General security rules
-keepattributes SourceFile,LineNumberTable
-renamesourcefileattribute SourceFile
