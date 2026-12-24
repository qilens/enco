# Room & Entities
-keep class com.encox3.manager.data.local.** { *; }
-keepclassmembers class * extends androidx.room.RoomDatabase {
    public *;
}

# Kotlin Coroutines
-dontwarn kotlinx.coroutines.**
