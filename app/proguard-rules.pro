# VocabLoop ProGuard / R8 Rules
-keepattributes *Annotation*, InnerClasses
-dontnote kotlinx.serialization.AnnotationsKt

# Keep kotlinx.serialization serializers
-keepclassmembers class kotlinx.serialization.json.** {
    *** Companion;
}
-keepclasseswithmembers class kotlinx.serialization.json.** {
    kotlinx.serialization.KSerializer serializer(...);
}
-keep,includedescriptorclasses class com.vocabloop.app.domain.model.**$$serializer { *; }
-keepclassmembers class com.vocabloop.app.domain.model.** {
    *** Companion;
}
-keepclasseswithmembers class com.vocabloop.app.domain.model.** {
    kotlinx.serialization.KSerializer serializer(...);
}
