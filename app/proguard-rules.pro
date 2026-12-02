-keepattributes SourceFile,LineNumberTable
-keepattributes *Annotation*,Signature,InnerClasses,EnclosingMethod
-keepclassmembers enum * { *; }

# Keep JNI bridge and native DTOs intact
-keep class ru.stormgames.windos.NativeCore { *; }
-keep class ru.stormgames.windos.RomInfo { *; }
-keep class ru.stormgames.windos.** { *; }

# Keep app models, preferences, RetroAchievements, SGW, archives, and Dual-Mirror Updater DTOs
-keep class com.stormwindos.emulator.model.** { *; }
-keep class com.stormwindos.emulator.data.** { *; }
-keep class com.stormwindos.emulator.update.** { *; }
-keep class com.stormwindos.emulator.vulkandriver.** { *; }
-keep class com.stormwindos.emulator.sgw.** { *; }

# Keep archive extractors (ZIP/7z/RAR/TAR/XZ/GZIP/BZIP2) intact under R8
-keep class com.github.junrar.** { *; }
-keep class org.apache.commons.compress.** { *; }
-keep class org.tukaani.xz.** { *; }
-dontwarn com.github.junrar.**
-dontwarn org.apache.commons.compress.**
-dontwarn org.tukaani.xz.**
-dontwarn org.slf4j.**
-dontwarn javax.naming.**
-dontwarn java.awt.**

# Keep Parcelables & standard JSON/Coil integrations
-keepclassmembers class * implements android.os.Parcelable {
    public static final ** CREATOR;
}
-keep class org.json.** { *; }
-keep class coil.** { *; }
-keep class * implements coil.fetch.Fetcher { *; }
-keep class * implements coil.fetch.Fetcher$Factory { *; }
