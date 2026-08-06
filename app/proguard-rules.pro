# Add project specific ProGuard rules here.
# Keep Hilt-generated and Room entities from being stripped/renamed unexpectedly.
-keep class dagger.hilt.** { *; }
-keep class * extends androidx.room.RoomDatabase
-keepclassmembers class * {
    @androidx.room.* <fields>;
}
