# Keep Kotlinx Serialization classes
-keepattributes *Annotation*, InnerClasses
-dontnote kotlinx.serialization.AnnotationsKt
-keepclassmembers class kotlinx.serialization.json.** {
    *** Companion;
}
-keepclasseswithmembers class kotlinx.serialization.json.** {
    kotlinx.serialization.KSerializer serializer(...);
}
-keep,includedescriptorclasses class com.basicallytee.foodlabellens.model.**$$serializer { *; }
-keepclassmembers class com.basicallytee.foodlabellens.model.** {
    *** Companion;
}
-keepclasseswithmembers class com.basicallytee.foodlabellens.model.** {
    kotlinx.serialization.KSerializer serializer(...);
}
