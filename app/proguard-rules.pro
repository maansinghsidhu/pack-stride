# R8 / ProGuard keep rules for PackStride (io.appfactory.packstride)
-keepattributes *Annotation*, Signature, InnerClasses, EnclosingMethod
-dontwarn kotlin.annotations.jvm.**
-dontwarn com.google.errorprone.annotations.**

# kotlinx.serialization
-keepattributes RuntimeVisibleAnnotations,AnnotationDefault
-dontwarn kotlinx.serialization.**
-keepclassmembers class kotlinx.serialization.json.** {
    *** Companion;
}
-keepclasseswithmembers class kotlinx.serialization.json.** {
    kotlinx.serialization.KSerializer serializer(...);
}
-keep,includedescriptorclasses class io.appfactory.packstride.**.**$$serializer { *; }
-keepclassmembers class io.appfactory.packstride.**.** {
    *** Companion;
}
-keepclasseswithmembers class io.appfactory.packstride.**.** {
    kotlinx.serialization.KSerializer serializer(...);
}
-if @kotlinx.serialization.Serializable class **
-keepclassmembers class <1> {
    static <1>$Companion Companion;
}
-keep class io.appfactory.packstride.domain.model.** { *; }
-keep class io.appfactory.packstride.data.repository.PackStrideBackup { *; }
-keep class io.appfactory.packstride.data.repository.PackStrideBackup$Companion { *; }

# Room entities, DAOs, database & TypeConverters
-keep class * extends androidx.room.RoomDatabase
-keep @androidx.room.Entity class * { *; }
-keep @androidx.room.Dao class * { *; }
-keep class io.appfactory.packstride.data.local.** { *; }

# Jetpack Glance AppWidget & Manifest receivers
-keep class io.appfactory.packstride.platform.widget.** { *; }
-keep class * extends androidx.glance.appwidget.GlanceAppWidgetReceiver
-keep class * extends androidx.glance.appwidget.GlanceAppWidget
-dontwarn androidx.glance.**

# DataStore Preferences
-keepclassmembers class * extends androidx.datastore.preferences.protobuf.GeneratedMessageLite {
    <fields>;
}

# FileProvider
-keep class androidx.core.content.FileProvider { *; }

# Coroutines
-dontwarn kotlinx.coroutines.debug.**
