# Traylane R8 / ProGuard Rules

# Preserve Room database, DAOs and type converters. @Entity data classes are intentionally NOT
# wildcard-kept: Room's bundled consumer rules plus the KSP-generated _Impl direct field access
# cover them, and JsonBackupManager streams android.util.JsonReader/JsonWriter with zero reflection.
-keep @androidx.room.Database class *
-keep class * extends androidx.room.RoomDatabase
-keep @androidx.room.Dao interface *
-keepclassmembers class com.naimr02.traylane.data.KanbanTypeConverters {
    <methods>;
}
-dontwarn androidx.room.paging.**

# Preserve Kotlin metadata for reflection/Compose/Coroutines
-keepattributes RuntimeVisibleAnnotations,RuntimeVisibleParameterAnnotations
-keepattributes Signature,InnerClasses,EnclosingMethod

# Kotlin Coroutines (avoid stripping FastServiceLoader / MainDispatcher)
-keepnames class kotlinx.coroutines.internal.MainDispatcherFactory {}
-keepnames class kotlinx.coroutines.CoroutineExceptionHandler {}
-keepclassmembers class kotlinx.coroutines.** {
    volatile <fields>;
}
-dontwarn kotlinx.coroutines.debug.**

# Keep Android JSON streaming classes intact (the streaming backup path never reflects on entities)
-keepclassmembers class android.util.JsonReader { *; }
-keepclassmembers class android.util.JsonWriter { *; }
