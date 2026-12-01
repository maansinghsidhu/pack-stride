package io.appfactory.packstride.data.local

import android.content.Context
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase
import androidx.room.TypeConverters

@Database(
    entities = [
        GearItemEntity::class,
        TripEntity::class,
        TripItemEntity::class,
        KitSwapEntity::class,
    ],
    version = 1,
    exportSchema = true,
)
@TypeConverters(PackStrideTypeConverters::class)
abstract class PackStrideDatabase : RoomDatabase() {
    abstract fun gearDao(): GearDao

    abstract fun tripDao(): TripDao

    abstract fun tripItemDao(): TripItemDao

    abstract fun kitSwapDao(): KitSwapDao

    companion object {
        @Volatile
        private var instance: PackStrideDatabase? = null

        @Volatile
        private var boundAppContext: Context? = null

        fun getInstance(context: Context): PackStrideDatabase {
            val appCtx = context.applicationContext
            val existing = instance
            if (existing != null && boundAppContext === appCtx) return existing
            return synchronized(this) {
                val locked = instance
                if (locked != null && boundAppContext === appCtx) {
                    locked
                } else {
                    Room.databaseBuilder(
                        appCtx,
                        PackStrideDatabase::class.java,
                        "packstride.db",
                    ).build().also {
                        instance = it
                        boundAppContext = appCtx
                    }
                }
            }
        }
    }
}
