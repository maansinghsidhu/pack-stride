package io.appfactory.packstride.data.local

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Update
import kotlinx.coroutines.flow.Flow

@Dao
interface KitSwapDao {
    @Query("SELECT * FROM kit_swaps WHERE (:tripId IS NULL OR tripId IS NULL OR tripId = :tripId) ORDER BY id ASC")
    fun observeForTrip(tripId: Long?): Flow<List<KitSwapEntity>>

    @Query("SELECT * FROM kit_swaps ORDER BY id ASC")
    suspend fun getAllOnce(): List<KitSwapEntity>

    @Query("SELECT COUNT(*) FROM kit_swaps")
    suspend fun count(): Int

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insert(entity: KitSwapEntity): Long

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertAll(entities: List<KitSwapEntity>): List<Long>

    @Update
    suspend fun update(entity: KitSwapEntity)

    @Query("UPDATE kit_swaps SET isEnabled = :enabled WHERE id = :id")
    suspend fun setEnabled(id: Long, enabled: Boolean)

    @Query("DELETE FROM kit_swaps WHERE id = :id")
    suspend fun deleteById(id: Long)

    @Query("DELETE FROM kit_swaps WHERE tripId = :tripId")
    suspend fun deleteByTripId(tripId: Long)

    @Query("DELETE FROM kit_swaps")
    suspend fun deleteAll()
}
