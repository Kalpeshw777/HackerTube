-keepattributes *Annotation*,Signature,InnerClasses,EnclosingMethod

# Keep Kotlinx Serialization classes & serializers
-keepclassmembers class org.hackertube.app.data.model.** {
    *;
}
-keepclassmembers class org.hackertube.app.**$Companion {
    kotlinx.serialization.KSerializer serializer(...);
}

# Keep WebView JS bridge methods
-keepclassmembers class * {
    @android.webkit.JavascriptInterface <methods>;
}

# Keep Navigation3 NavKey serialized routes
-keep class org.hackertube.app.*Route { *; }
-keep class org.hackertube.app.Main { *; }
