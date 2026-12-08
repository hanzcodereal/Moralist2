-keepattributes SourceFile,LineNumberTable

-dontobfuscate

-dontwarn java.lang.management.ManagementFactory
-dontwarn java.lang.management.RuntimeMXBean

-dontwarn kotlin.reflect.full.KCallables
-dontwarn kotlin.reflect.full.KClasses
-dontwarn kotlin.reflect.full.KClassifiers
-dontwarn kotlin.reflect.jvm.ReflectJvmMapping

-keep class com.moralist.shared.scrobble.ScrobbleManager$** { *; }

-keep class ai.onnxruntime.** { *; }
-dontwarn ai.onnxruntime.**
