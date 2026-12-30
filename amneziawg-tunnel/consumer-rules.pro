# AmneziaWG JNI entry points are called from libwg-go.so by name.
-keep class org.amnezia.awg.** { *; }
-keepclasseswithmembernames class * {
    native <methods>;
}
