# ApkKiln Studio R8 / ProGuard rules for minified release builds

-keepattributes Signature,InnerClasses,EnclosingMethod,SourceFile,LineNumberTable
-renamesourcefileattribute SourceFile

# OkHttp optional platform integrations (Conscrypt, BouncyCastle, OpenJSSE)
-dontwarn okhttp3.**
-dontwarn okio.**
-dontwarn org.conscrypt.**
-dontwarn org.bouncycastle.**
-dontwarn org.openjsse.**
-dontwarn javax.annotation.**
-dontwarn java.lang.invoke.**

# Kotlin Coroutines
-keepnames class kotlinx.coroutines.internal.MainDispatcherFactory {}
-keepnames class kotlinx.coroutines.CoroutineExceptionHandler {}
-keepclassmembers class kotlinx.coroutines.** {
    volatile <fields>;
}

# Keep FileProvider & AndroidX lifecycle/activity entrypoints
-keep class androidx.core.content.FileProvider { *; }
-keep class com.frostysys.studio.MainActivity { *; }
-keep class com.frostysys.studio.StudioApplication { *; }
