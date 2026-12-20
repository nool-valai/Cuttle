# Cuttle v2 ProGuard / R8 rules

# Keep yt-dlp models & JNI hooks
-keep class com.yausername.youtubedl_android.** { *; }
-keep class com.yausername.ffmpeg.** { *; }
-dontwarn com.yausername.youtubedl_android.**

# Keep Kotlinx Serialization generated serializers
-keepattributes *Annotation*, InnerClasses
-dontnote kotlinx.serialization.AnnotationsKt
-keepclassmembers class kotlinx.serialization.json.** {
    *** Companion;
}
-keep,includedescriptorclasses class app.cuttle.**$$serializer { *; }
-keepclassmembers class app.cuttle.** {
    *** Companion;
}
-keepclasseswithmembers class app.cuttle.** {
    kotlinx.serialization.KSerializer serializer(...);
}

# Keep Room schema entities & converters
-keep class app.cuttle.core.database.entity.** { *; }
