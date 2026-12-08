-keepattributes SourceFile,LineNumberTable
-renamesourcefileattribute SourceFile

# AndroidX Credential Manager & Google Identity
-keep class androidx.credentials.** { *; }
-dontwarn androidx.credentials.**
-keep class com.google.android.libraries.identity.googleid.** { *; }
-dontwarn com.google.android.libraries.identity.googleid.**

# Google Play Services & ML Kit Document Scanner
-keep class com.google.android.gms.common.** { *; }
-keep class com.google.android.gms.tasks.** { *; }
-keep class com.google.mlkit.** { *; }
-dontwarn com.google.mlkit.**

# CameraX
-keep class androidx.camera.** { *; }
-keepclassmembers class * implements androidx.camera.core.impl.Config$Option { *; }

# Biometric & WorkManager
-keep class androidx.biometric.** { *; }
-keep class androidx.work.** { *; }

# Keep Kotlin coroutines debug/exception recovery cleanly
-dontwarn kotlinx.coroutines.**

