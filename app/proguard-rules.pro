-keepattributes SourceFile,LineNumberTable,*Annotation*,Signature,InnerClasses,EnclosingMethod,Exceptions
-renamesourcefileattribute SourceFile

# Preserve @Keep classes/members and Firestore serialization metadata
-keep class androidx.annotation.Keep
-keep @androidx.annotation.Keep class * { *; }
-keepclassmembers class * {
    @androidx.annotation.Keep <fields>;
    @androidx.annotation.Keep <methods>;
}
-keep @com.google.firebase.firestore.IgnoreExtraProperties class * { *; }
-keepclassmembers class * {
    @com.google.firebase.firestore.DocumentId <fields>;
    @com.google.firebase.firestore.PropertyName <fields>;
    @com.google.firebase.firestore.PropertyName <methods>;
    @com.google.firebase.firestore.Exclude <fields>;
    @com.google.firebase.firestore.Exclude <methods>;
}

# App settings/data models embedded in @Keep Firestore objects
-keep class com.kgps.result.Settings { *; }
-keep class com.kgps.result.CustomFieldDef { *; }
-keep class com.kgps.result.CustomClassDef { *; }
-keep class com.kgps.result.ResultEvaluationRules { *; }

# Keep enum names/values/valueOf for SharedPreferences, JSON, WorkManager, and Firestore
-keepclassmembers enum * {
    public static **[] values();
    public static ** valueOf(java.lang.String);
}

# AndroidX WorkManager workers instantiated reflectively
-keep class * extends androidx.work.ListenableWorker {
    public <init>(android.content.Context, androidx.work.WorkerParameters);
}

# CameraX Config$Option fields (supplementing CameraX consumer rules)
-keepclassmembers class * implements androidx.camera.core.impl.Config$Option { *; }

# Play Services dynamic module annotations (supplementing GMS/Auth/ML Kit consumer rules)
-keep @com.google.android.gms.common.annotation.KeepName class * { *; }
-keepclassmembers class * {
    @com.google.android.gms.common.annotation.KeepName *;
}
-keep class com.google.android.gms.common.util.DynamiteApi { *; }

# ML Kit Document Scanner delegate Activity & IPC callback binder used in MlKitDocumentScannerHelper
-keep class com.google.mlkit.vision.documentscanner.internal.GmsDocumentScanningDelegateActivity { *; }
-keep class com.google.android.gms.internal.mlkit_vision_document_scanner.zzuc { *; }
-keep class com.google.android.gms.internal.mlkit_vision_document_scanner.zzug { *; }
-keep class * extends com.google.android.gms.internal.mlkit_vision_document_scanner.zzug { *; }

# ML Kit Face Detection reflection & internal classes (prevents R8 stripping in release builds)
-keep class com.google.mlkit.vision.face.** { *; }
-keep class com.google.android.gms.internal.mlkit_vision_face.** { *; }
-keep class com.google.android.gms.internal.mlkit_vision_face_bundled.** { *; }
-keep class * implements com.google.firebase.components.ComponentRegistrar { public <init>(); }

# FileProvider (manifest)
-keep class androidx.core.content.FileProvider { *; }

# Keep Parcelable CREATOR fields
-keepclassmembers class * implements android.os.Parcelable {
    public static final ** CREATOR;
}

# Suppress harmless warnings from optional compile-time annotations and transitive deps
-dontwarn androidx.credentials.**
-dontwarn com.google.android.libraries.identity.googleid.**
-dontwarn com.google.mlkit.**
-dontwarn com.google.android.gms.vision.**
-dontwarn com.google.android.gms.internal.mlkit_vision_document_scanner.**
-dontwarn com.google.android.gms.internal.mlkit_vision_face_bundled.**
-dontwarn com.google.android.gms.internal.mlkit_vision_subject_segment.**
-dontwarn kotlinx.coroutines.**
-dontwarn com.google.errorprone.**
-dontwarn javax.annotation.**
-dontwarn org.checkerframework.**
-dontwarn com.google.j2objc.**
-dontwarn org.codehaus.mojo.animal_sniffer.**
