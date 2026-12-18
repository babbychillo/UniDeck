# Project-specific R8 / ProGuard rules for UniDeck (R8 Full Mode active)

# Preserve line numbers and essential metadata for stack traces, Kotlinx Serialization, and Room
-keepattributes SourceFile,LineNumberTable
-keepattributes RuntimeVisibleAnnotations,AnnotationDefault,Signature,InnerClasses,EnclosingMethod
-keep class kotlin.Metadata { *; }

# Kotlinx Serialization (BackupManager .unideck/.json payloads, UserPreferences, Navigation routes)
-dontnote kotlinx.serialization.AnnotationsKt
-keepclassmembers class kotlinx.serialization.json.** {
    *** Companion;
}
-keepclasseswithmembers class kotlinx.serialization.json.** {
    kotlinx.serialization.KSerializer serializer(...);
}
-keep,includedescriptorclasses class com.unideck.app.**$$serializer { *; }
-keep @kotlinx.serialization.Serializable class com.unideck.app.** { *; }
-keepclassmembers class com.unideck.app.** {
    *** Companion;
}
-keepclasseswithmembers class com.unideck.app.** {
    kotlinx.serialization.KSerializer serializer(...);
}

# Room Database, Entities, and DAOs
-keep class * extends androidx.room.RoomDatabase {
    <init>();
}
-keep @androidx.room.Entity class com.unideck.app.data.local.** { *; }
-keep @androidx.room.Dao interface com.unideck.app.data.local.** { *; }
-keep class * implements com.unideck.app.data.local.UniDeckDao { *; }
-dontwarn androidx.room.paging.**

# WorkManager Workers
-keep class com.unideck.app.backup.DailyBackupWorker {
    public <init>(android.content.Context, androidx.work.WorkerParameters);
}
-keep class * extends androidx.work.ListenableWorker {
    public <init>(android.content.Context, androidx.work.WorkerParameters);
}

# BroadcastReceivers (Class reminders, birthday wishes, boot reschedule)
-keep class com.unideck.app.notifications.ClassReminderReceiver {
    public <init>();
}
-keep class com.unideck.app.notifications.BirthdayNotificationReceiver {
    public <init>();
}
-keep class com.unideck.app.notifications.BootCompletedReceiver {
    public <init>();
}

# Jetpack Glance AppWidgets & Receivers
-keep class * extends androidx.glance.appwidget.GlanceAppWidget { *; }
-keep class * extends androidx.glance.appwidget.GlanceAppWidgetReceiver { *; }
-keep class * implements androidx.glance.appwidget.action.ActionCallback { *; }

# PDFBox-Android (optional JPEG2000 / JPX filter not bundled; only text extraction is used)
-dontwarn com.gemalto.jp2.**
