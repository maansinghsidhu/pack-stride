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

        fun getInstance(context: Context): PackStrideDatabase = instance ?: synchronized(this) {
            instance ?: Room.databaseBuilder(
                context.applicationContext,
                PackStrideDatabase::class.java,
                "packstride.db",
            ).build().also { instance = it }
        }
    }
}
