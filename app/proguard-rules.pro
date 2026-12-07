# PickWords release rules. Room and kotlinx.serialization ship consumer rules,
# these ensure backups and generated database code survive R8 in every setup.
-keepattributes *Annotation*, InnerClasses, Signature
-dontwarn org.jetbrains.annotations.**

-keep class * extends androidx.room.RoomDatabase { <init>(); }
-keep @androidx.room.Entity class * { *; }
-keep class androidx.room.RoomDatabase { *; }

-keepclassmembers class kotlinx.serialization.json.** { *** Companion; }
-keepclasseswithmembers class kotlinx.serialization.json.** {
    kotlinx.serialization.KSerializer serializer(...);
}
-keep,includedescriptorclasses class com.shixu.pickwords.**$$serializer { *; }
-keepclassmembers class com.shixu.pickwords.** {
    *** Companion;
}
-keepclasseswithmembers class com.shixu.pickwords.** {
    kotlinx.serialization.KSerializer serializer(...);
}

# Keep public model names readable in exported JSON tooling and crash reports.
-keepnames class com.shixu.pickwords.data.backup.** { *; }
