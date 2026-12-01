package io.appfactory.packstride.data.local

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Update
import kotlinx.coroutines.flow.Flow

@Dao
interface GearDao {
    @Query("SELECT * FROM gear_items ORDER BY isFavorite DESC, category ASC, name ASC")
    fun observeAll(): Flow<List<GearItemEntity>>

    @Query("SELECT * FROM gear_items ORDER BY id ASC")
    suspend fun getAllOnce(): List<GearItemEntity>

    @Query("SELECT * FROM gear_items WHERE templateSlug = :slug LIMIT 1")
    suspend fun findByTemplateSlug(slug: String): GearItemEntity?

    @Query("SELECT COUNT(*) FROM gear_items")
    suspend fun count(): Int

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insert(entity: GearItemEntity): Long

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertAll(entities: List<GearItemEntity>): List<Long>

    @Update
    suspend fun update(entity: GearItemEntity)

    @Query("DELETE FROM gear_items WHERE id = :id")
    suspend fun deleteById(id: Long)

    @Query("DELETE FROM gear_items")
    suspend fun deleteAll()
}
