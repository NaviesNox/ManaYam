# Add project specific ProGuard rules here.
-keepattributes *Annotation*,InnerClasses,EnclosingMethod,Signature
-keep class com.manayam.app.core.model.** { *; }
-keepclassmembers class kotlinx.serialization.json.** { *; }
