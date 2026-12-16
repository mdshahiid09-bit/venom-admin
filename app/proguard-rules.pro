-keepattributes *Annotation*, Signature, InnerClasses, EnclosingMethod
-keep class com.venomai.admin.data.** { *; }
-keep class com.venomai.admin.security.** { *; }
-keepclassmembers class * {
    @kotlinx.serialization.Serializable <fields>;
}
-keep class androidx.credentials.** { *; }
-keep class com.google.android.libraries.identity.googleid.** { *; }
-keep class com.google.firebase.** { *; }
-dontwarn com.google.firebase.**
-dontwarn androidx.credentials.**
