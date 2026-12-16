# R8 / ProGuard optimization rules for VaultMode

# Preserve useful stack traces for troubleshooting on physical devices
-keepattributes SourceFile,LineNumberTable
-renamesourcefileattribute SourceFile

# Preserve annotations used by Room and AndroidX components
-keepattributes *Annotation*

# Keep Room database & generated implementations
-keep class com.example.data.VaultDatabase { *; }
-keep class * extends androidx.room.RoomDatabase
-keep class com.example.data.*_Impl { *; }

# Keep Android components declared in AndroidManifest.xml
-keep class com.example.MainActivity { *; }
-keep class com.example.VaultBlockedActivity { *; }
-keep class com.example.service.VaultWatchdogService { *; }
-keep class com.example.service.VaultBootReceiver { *; }

# Keep BiometricPrompt callbacks and FragmentActivity compatibility
-keep class androidx.biometric.** { *; }

# Remove verbose debug logs in optimized release builds
-assumenosideeffects class android.util.Log {
    public static int v(...);
    public static int d(...);
}
