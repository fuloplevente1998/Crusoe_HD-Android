# Crusoe release R8 rules — deliberately narrow.
# Audit summary (main, 2026-12-21): the code has NO @JavascriptInterface bridge,
# NO Gson/Jackson and NO Java serialization. JNI exists in test builds only
# (NativeIsland.java); the default Android rules keep the names of native
# methods and their classes. The WebGL view talks to
# Java only through WebView.evaluateJavascript string calls (JS-side globals
# live in the renderer.js asset, which R8 never touches), saves are numeric
# CSV text (CSV1-CSV11), and Drive sync uses org.json + HttpURLConnection.
# The rules below are belt-and-braces for framework-called entry points only.

# Manifest components are already kept by the AAPT default rules; keeping them
# explicit documents that GameActivity (launcher) and DriveBackupJob
# (JobService, instantiated by the system by class name) must never be renamed.
-keep class hu.crusoe.standalone.GameActivity { *; }
-keep class hu.crusoe.standalone.DriveBackupJob { *; }

# The WebView client subclass overrides framework callbacks
# (shouldInterceptRequest / onPageFinished / onRenderProcessGone) that the
# system invokes on the local island renderer; keep the class and its members
# so the WebGL surface can never lose its callbacks to shrinking/renaming.
-keep class hu.crusoe.standalone.IslandRenderer { *; }
-keep class hu.crusoe.standalone.IslandRenderer$LocalClient { *; }

# AdMob brings WorkManager 2.7 and Room. Room creates this generated database
# by name at startup. The dependency's rules preserve the name but R8 can
# still remove the no-argument constructor that Room calls reflectively.
-keep class androidx.work.impl.WorkDatabase_Impl {
    public <init>();
}

# Standard enum contract (values()/valueOf()) — cheap insurance even though
# no enum name is persisted in saves today.
-keepclassmembers enum * {
    public static **[] values();
    public static ** valueOf(java.lang.String);
}

# Readable crash stack traces from the minified release build.
-keepattributes SourceFile,LineNumberTable
-renamesourcefileattribute SourceFile
