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

# Fast R8 tree-shaking & resource shrinking without multi-pass bytecode optimization timeouts
-dontoptimize
-dontobfuscate

# Preserve JNI bridge & token byte callback called from qaz_llama_jni.cpp and qaz_pty_jni.cpp
-keep class com.example.qaz.companion.NativeLlamaBridge { *; }
-keep class com.example.qaz.companion.LlamaTokenCallback { *; }
-keepclassmembers class * implements com.example.qaz.companion.LlamaTokenCallback {
    public boolean onTokenBytes(byte[]);
}
-keep class com.example.qaz.companion.LlamaGenerateStats { *; }
-keep class com.example.qaz.terminal.QazPtyNativeBridge { *; }

# Preserve GemstonePlugin implementations loaded at runtime via PluginManager.loadByClassName
-keep interface com.example.qaz.core.GemstonePlugin { *; }
-keep class * implements com.example.qaz.core.GemstonePlugin {
    public <init>();
    *;
}


