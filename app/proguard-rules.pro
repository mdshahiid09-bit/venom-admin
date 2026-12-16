-keepattributes *Annotation*, Signature, InnerClasses, EnclosingMethod
-keep class com.venomai.admin.data.** { *; }
-keepclassmembers class * {
    @kotlinx.serialization.Serializable <fields>;
}
-dontwarn com.google.firebase.**
