# R8 keep rules for InkForm
-dontwarn kotlin.annotations.jvm.**
-dontwarn javax.annotation.**
-dontwarn com.google.errorprone.annotations.**
-dontwarn com.google.j2objc.annotations.**
-dontwarn org.codehaus.mojo.animal_sniffer.**

-keepattributes *Annotation*,Signature,InnerClasses,EnclosingMethod

# Domain & Data kotlinx.serialization payloads
-keep class io.appfactory.inkform.domain.model.** { *; }
-keep class io.appfactory.inkform.data.EncryptedProfilePayload { *; }
-keep class io.appfactory.inkform.data.EncryptedProfilePayload$** { *; }
-keep class io.appfactory.inkform.data.InkFormBackupPayload { *; }
-keep class io.appfactory.inkform.data.InkFormBackupPayload$** { *; }
-keepattributes RuntimeVisibleAnnotations,AnnotationDefault
-keepclassmembers class * {
    @kotlinx.serialization.Serializable <fields>;
    @kotlinx.serialization.SerialName <fields>;
}
-keepclassmembers class **$$serializer {
    *;
}
-keepclassmembers class * {
    *** Companion;
}

# FOSS OCR (Tesseract / Leptonica JNI)
-keep class com.googlecode.tesseract.android.** { *; }
-keep class com.googlecode.leptonica.android.** { *; }
