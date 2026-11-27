-keepattributes Signature,InnerClasses,EnclosingMethod
-keepattributes *Annotation*

-keep class com.snapvault.app.data.remote.** { *; }
-keep class com.snapvault.app.data.local.** { *; }

-keepclassmembers class * {
    @com.google.gson.annotations.SerializedName <fields>;
}
