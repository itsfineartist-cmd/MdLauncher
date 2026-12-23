-keepattributes SourceFile,LineNumberTable
-renamesourcefileattribute SourceFile

# Keep system-instantiated services, receivers & FileProvider
-keep public class com.example.data.notifications.NoorNotificationListenerService { *; }
-keep public class com.example.data.notifications.ReviewReminderReceiver { *; }
-keep public class androidx.core.content.FileProvider { *; }

# Keep Room entities and database implementations
-keep class * extends androidx.room.RoomDatabase
-keep @androidx.room.Entity class * { *; }
-dontwarn androidx.room.paging.**

# Strip verbose debug logs in release AAB
-assumenosideeffects class android.util.Log {
    public static int v(...);
    public static int d(...);
}
