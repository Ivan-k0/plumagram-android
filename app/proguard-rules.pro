# == COMMON ==

# Keep native methods
-keepclasseswithmembers class * {
  native <methods>;
}
# Keep inflated classes
-keepclasseswithmembers class * {
  public <init>(android.content.Context, android.util.AttributeSet);
}
-keepclasseswithmembers class * {
  public <init>(android.content.Context, android.util.AttributeSet, int);
}
# Keep items annotated with @Keep
-keep @androidx.annotation.Keep public class *
-keepclassmembers class * {
    @androidx.annotation.Keep *;
}
# Keep metadata for crashes
-renamesourcefileattribute SourceFile
-keepattributes SourceFile,LineNumberTable

# TGx101 (2026-12-16, HUAWEI ARS-L22, Android 8.1: the app closed a second after launch since 0.3.580):
# R8 9.5 (AGP 9.5.x; 9.4.24 was fine) removes an unused field set by `new Path()` together with the constructor
# call, but keeps the `new-instance`. On Android 8.1 and older Path is freed by finalize(), which dereferences the
# never-created native path: SIGSEGV in SkPathGlue::finalize on the FinalizerDaemon, no Java exception.
# Seen in LineViewData (charts), konfetti's DrawShapesKt and an inlined view of NavigationController.
# Fields of these finalized graphics types are kept, so their constructors stay. Check after an R8 update:
# no `new-instance …Path;` without `Path;.<init>` in the dex (dexdump -d).
-keepclassmembers,allowobfuscation class * {
  android.graphics.Path *;
  android.graphics.Region *;
}

# == TELEGRAM X ==

# Keep native bridge
-keep class org.thunderdog.challegram.N { *; }
-keep class org.thunderdog.challegram.N$* { *; }
-keepclassmembers class org.thunderdog.challegram.N { *; }
# Keep TdApi.java
-keep class org.drinkless.tdlib.TdApi { *; }
-keep class org.drinkless.tdlib.TdApi$* { *; }
-keepclassmembers class org.drinkless.tdlib.TdApi { *; }
# Keep
-keepclassmembers class org.drinkless.tdlib.Client$LogMessageHandler {
    *;
}
-keep,allowoptimization interface org.drinkless.tdlib.Client$LogMessageHandler

# Keep log
-keep class org.thunderdog.challegram.Log
# TGx101: called by name from BaseApplication
-keep class org.thunderdog.challegram.BaseApplicationStartup { public static void onCreate(android.app.Application); }
-keep class org.thunderdog.challegram.Tgx101Diag { public static void start(android.content.Context); public static void mark(java.lang.String); public static void attach(android.app.Application); }
-keepclassmembers class org.thunderdog.challegram.Log { *; }
# Keep all related to VoIP
-keep class org.thunderdog.challegram.voip.**
-keepclassmembers class org.thunderdog.challegram.voip.** { *; }
# TGx101: camera class looked up by name from tgcalls (platform/android/AndroidContext.cpp)
-keep class org.telegram.messenger.voip.** { *; }
# Keep sync services
-keep class org.thunderdog.challegram.sync.**

# https://github.com/androidx/media/issues/2535
-keep class androidx.media3.transformer.ExoPlayerAssetLoader$Factory { *; }

# https://developers.google.com/ml-kit/known-issues#android_issues
-keep class com.google.mlkit.nl.languageid.internal.LanguageIdentificationJni { *; }
-keep class com.google.mlkit.nl.languageid.internal.ThickLanguageIdentifier { *; }
-keepclasseswithmembernames class com.google.mlkit.nl.languageid.internal.LanguageIdentificationJni {
  native <methods>;
}

# == THIRDPARTY ==

# MP4Parser
-keep class * implements com.coremedia.iso.boxes.Box { *; }

# https://github.com/leolin310148/ShortcutBadger/blob/master/ShortcutBadger/proguard-rules.pro
-keep class me.leolin.shortcutbadger.impl.** {
  <init>(...);
}

# https://github.com/square/okhttp/blob/master/okhttp/src/main/resources/META-INF/proguard/okhttp3.pro
# https://github.com/square/okio/blob/master/okio/src/jvmMain/resources/META-INF/proguard/okio.pro
# JSR 305 annotations are for embedding nullability information.
-dontwarn javax.annotation.**
# A resource is loaded with a relative path so the package of this class must be preserved.
-keepnames class okhttp3.internal.publicsuffix.PublicSuffixDatabase
# Animal Sniffer compileOnly dependency to ensure APIs are compatible with older versions of Java.
-dontwarn org.codehaus.mojo.animal_sniffer.*
# OkHttp platform used only on JVM and when Conscrypt dependency is available.
-dontwarn okhttp3.internal.platform.ConscryptPlatform
-dontwarn org.conscrypt.ConscryptHostnameVerifier
-dontwarn org.conscrypt.Conscrypt$Version
-dontwarn org.conscrypt.Conscrypt

# Other

-dontwarn org.bouncycastle.jsse.BCSSLParameters
-dontwarn org.bouncycastle.jsse.BCSSLSocket
-dontwarn org.bouncycastle.jsse.provider.BouncyCastleJsseProvider

-dontwarn org.openjsse.javax.net.ssl.SSLParameters
-dontwarn org.openjsse.javax.net.ssl.SSLSocket
-dontwarn org.openjsse.net.ssl.OpenJSSE

-dontwarn com.google.firebase.analytics.connector.AnalyticsConnector

# OSMDroid: https://github.com/osmdroid/osmdroid
-keep class org.osmdroid.** { *; }
-dontwarn org.osmdroid.**
