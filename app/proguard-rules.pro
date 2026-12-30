# Keep JavaScriptInterface annotations and methods for WebView bridge under R8
-keepattributes JavascriptInterface
-keepattributes *Annotation*
-keepclassmembers class * {
    @android.webkit.JavascriptInterface <methods>;
}
-keep class com.personal.reelseries.instagram.IgRepository$* {
    @android.webkit.JavascriptInterface <methods>;
}
