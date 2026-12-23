# Keep kotlinx.serialization models and generated serializers
-keepattributes *Annotation*, InnerClasses
-dontnote kotlinx.serialization.AnnotationsKt

-keepclassmembers class my.abchanzi.studio.data.model.** {
    *;
}
-keep,includedescriptorclasses class my.abchanzi.studio.data.model.**$$serializer {
    *;
}
-keepclassmembers class my.abchanzi.studio.data.model.**$Companion {
    kotlinx.serialization.KSerializer serializer();
}
-keepclassmembers class my.abchanzi.studio.data.repository.** {
    *;
}
-keep,includedescriptorclasses class my.abchanzi.studio.data.repository.**$$serializer {
    *;
}
