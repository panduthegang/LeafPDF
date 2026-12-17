# Add project specific ProGuard rules here.
# You can control the set of applied configuration files using the
# proguardFiles setting in build.gradle.
#
# For more details, see
#   http://developer.android.com/guide/developing/tools/proguard.html

# If your project uses WebView with JS, uncomment the following
# and specify the fully qualified class name to the JavaScript interface
# class:
#-keepclassmembers class fqcn.of.javascript.interface.for.webview {
#   public *;
#}

# Uncomment this to preserve the line number information for
# debugging stack traces.
#-keepattributes SourceFile,LineNumberTable

# If you keep the line number information, uncomment this to
# hide the original source file name.
#-renamesourcefileattribute SourceFile

# PdfBox-Android / BouncyCastle
-keep class org.spongycastle.** { *; }
-dontwarn org.spongycastle.**
-keep,includedescriptorclasses class org.bouncycastle.** { *; }
-dontnote sun.java2d.cmm.kcms.KcmsServiceProvider
-dontwarn com.gemalto.jp2.**

# Strip debug/verbose Log calls in R8 release builds
-assumenosideeffects class android.util.Log {
    public static int v(...);
    public static int d(...);
    public static int i(...);
}

