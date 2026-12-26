# Preserve source file and line numbers for readable crash stack traces
-keepattributes SourceFile,LineNumberTable
-renamesourcefileattribute SourceFile

# Room entities and database classes
-keep class com.example.data.local.** { *; }

# OkHttp optional platform annotations
-dontwarn okhttp3.**
-dontwarn okio.**
-dontwarn org.conscrypt.**
-dontwarn org.bouncycastle.**
-dontwarn org.openjsse.**

# CameraX / Guava ListenableFuture
-dontwarn com.google.errorprone.annotations.**
-dontwarn javax.annotation.**

# Firebase AI & App Check reflective types
-keepattributes Signature,InnerClasses,EnclosingMethod,*Annotation*
-keepclassmembers class com.google.firebase.ai.** { *; }
