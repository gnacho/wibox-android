# Keep rules para kotlinx.serialization: R8 solo corre en release y busca los
# serializers por nombre. Sin esto, los DTOs del updater (ReleaseDto, AssetDto,
# StoredRelease, StoredApk) y los del core se descomponen en produccion.
-keepattributes Signature, InnerClasses, EnclosingMethod
-keepattributes RuntimeVisibleAnnotations, RuntimeVisibleParameterAnnotations
-keepattributes AnnotationDefault

# kotlinx.serialization: mantener serializers.
-keep,includedescriptorclasses class dev.nacho.wibox.**$$serializer { *; }
-keepclassmembers class dev.nacho.wibox.** {
    *** Companion;
}
-keepclasseswithmembers class dev.nacho.wibox.** {
    kotlinx.serialization.KSerializer serializer(...);
}
