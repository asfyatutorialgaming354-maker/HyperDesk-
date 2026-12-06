# Keep model and crash diagnostic classes safe
-keepattributes *Annotation*,SourceFile,LineNumberTable
-keep class com.aazid.hyperdesk.model.** { *; }
-keepclassmembers class com.aazid.hyperdesk.model.** { *; }
-keep class com.aazid.hyperdesk.crash.** { *; }

# Keep WebView JS interface if added
-keepclassmembers class * {
    @android.webkit.JavascriptInterface <methods>;
}

# Ignore missing optional Android platform classes on older APIs
-dontwarn android.graphics.pdf.**
-dontwarn android.webkit.**
