# Compose + TTS need no extra rules

# AdMob pulls in WorkManager, whose Room database is created reflectively at startup
# (WorkDatabase_Impl). Without these rules R8 strips it and the release build crashes on launch.
-keep class * extends androidx.room.RoomDatabase { <init>(); }
-keep class androidx.work.impl.WorkDatabase_Impl { *; }
-keep class androidx.work.** { *; }
-keep class androidx.room.** { *; }
-dontwarn androidx.room.paging.**
