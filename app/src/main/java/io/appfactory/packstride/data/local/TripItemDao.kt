package io.appfactory.packstride.data.local

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Update
import kotlinx.coroutines.flow.Flow

@Dao
interface TripItemDao {
    @Query("SELECT * FROM trip_items WHERE tripId = :tripId ORDER BY sortOrder ASC, id ASC")
    fun observeTripItems(tripId: Long): Flow<List<TripItemEntity>>

    @Query("SELECT * FROM trip_items WHERE tripId = :tripId ORDER BY sortOrder ASC, id ASC")
    suspend fun getTripItemsOnce(tripId: Long): List<TripItemEntity>

    @Query("SELECT * FROM trip_items ORDER BY tripId ASC, sortOrder ASC, id ASC")
    suspend fun getAllTripItemsOnce(): List<TripItemEntity>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertTripItem(entity: TripItemEntity): Long

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertTripItems(entities: List<TripItemEntity>): List<Long>

    @Update
    suspend fun updateTripItem(entity: TripItemEntity)

    @Query("UPDATE trip_items SET isPacked = :isPacked WHERE id = :itemId")
    suspend fun updatePacked(itemId: Long, isPacked: Boolean)

    @Query("UPDATE trip_items SET quantity = :quantity WHERE id = :itemId")
    suspend fun updateQuantity(itemId: Long, quantity: Int)

    @Query("UPDATE trip_items SET assignedMemberId = :memberId, isShared = :isShared WHERE id = :itemId")
    suspend fun updateAssignment(itemId: Long, memberId: String?, isShared: Boolean)

    @Query("DELETE FROM trip_items WHERE id = :itemId")
    suspend fun deleteTripItemById(itemId: Long)
}
