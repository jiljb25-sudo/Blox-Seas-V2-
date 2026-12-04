# Blox Seas V2 - Release R8 / ProGuard Configuration

# Preserve Firestore @Keep models & @IgnoreExtraProperties
-keepattributes *Annotation*,Signature,InnerClasses,EnclosingMethod
-keepclassmembers class * {
    @com.google.firebase.firestore.PropertyName <fields>;
    @com.google.firebase.firestore.PropertyName <methods>;
}
-keep @androidx.annotation.Keep class * { *; }
-keepclassmembers class com.example.data.cloud.CloudPlayerSave { *; }

# Preserve Room entities & database
-keep class * extends androidx.room.RoomDatabase
-keep @androidx.room.Entity class * { *; }
-dontwarn androidx.room.paging.**

# Preserve Credential Manager & Google Identity Services
-if class androidx.credentials.CredentialManager
-keep class androidx.credentials.** { *; }
-keep class com.google.android.libraries.identity.googleid.** { *; }

# Preserve Kotlin metadata & Coroutines
-keep class kotlin.Metadata { *; }
-dontwarn kotlinx.coroutines.**
