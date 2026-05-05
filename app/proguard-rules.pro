# 行号信息：便于线上崩溃定位
-keepattributes SourceFile,LineNumberTable
-renamesourcefileattribute SourceFile

# Room：Dao 实现与 Entity 反射
-keep class androidx.room.** { *; }
-keep @androidx.room.Entity class * { *; }
-keep @androidx.room.Dao class * { *; }
-keepclassmembers @androidx.room.Entity class * { *; }
-dontwarn androidx.room.paging.**

# 项目 Entity / enum 保留（被 Room 反射）
-keep class com.wanglei.regularlife.data.entity.** { *; }

# Kotlin 元信息
-keep class kotlin.Metadata { *; }
-keepclassmembers class **$WhenMappings { <fields>; }

# kotlinx.serialization：保留 @Serializable + Companion + $serializer
-keepattributes *Annotation*, InnerClasses
-dontnote kotlinx.serialization.AnnotationsKt
-keep,includedescriptorclasses class com.wanglei.regularlife.**$$serializer { *; }
-keepclassmembers class com.wanglei.regularlife.** {
    *** Companion;
}
-keepclasseswithmembers class com.wanglei.regularlife.** {
    kotlinx.serialization.KSerializer serializer(...);
}

# Compose / Material：保留 runtime 注解
-keep class androidx.compose.runtime.** { *; }
-dontwarn androidx.compose.**

# WorkManager
-keep class * extends androidx.work.Worker
-keep class * extends androidx.work.ListenableWorker {
    public <init>(android.content.Context, androidx.work.WorkerParameters);
}

# BroadcastReceiver / Activity 由 Manifest 声明，保留名称
-keep class com.wanglei.regularlife.scheduler.AlarmReceiver
-keep class com.wanglei.regularlife.scheduler.BootReceiver
-keep class com.wanglei.regularlife.notification.NotificationActionReceiver
-keep class com.wanglei.regularlife.ui.dialog.SnoozePickerActivity
