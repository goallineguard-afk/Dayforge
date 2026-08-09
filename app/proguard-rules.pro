# Room Database Rules
-keep class * extends androidx.room.RoomDatabase
-keep @androidx.room.Entity class * { *; }
-keep @androidx.room.Dao class * { *; }
-dontwarn androidx.room.paging.**

# Hilt & Dependency Injection Rules
-keep class * extends android.app.Application
-keep class * extends android.app.Activity
-keep class * extends android.app.Service
-keep class * extends android.content.BroadcastReceiver
-keep class dagger.hilt.** { *; }

# Domain & Data Models
-keep class com.habitvault.data.local.db.entity.** { *; }
-keep class com.habitvault.data.local.db.dao.** { *; }
-keep class com.habitvault.core.domain.model.** { *; }

# Keep line numbers for stack traces
-keepattributes SourceFile,LineNumberTable
