package io.appfactory.packstride.data.local

import androidx.room.Entity
import androidx.room.ForeignKey
import androidx.room.Index
import androidx.room.PrimaryKey
import io.appfactory.packstride.domain.model.AirlineBagMode
import io.appfactory.packstride.domain.model.CarryClassification
import io.appfactory.packstride.domain.model.GearCategory
import io.appfactory.packstride.domain.model.GroupMember

@Entity(tableName = "gear_items")
data class GearItemEntity(
    @PrimaryKey(autoGenerate = true)
    val id: Long = 0L,
    val name: String,
    val brand: String,
    val category: GearCategory,
    val weightGrams: Double,
    val classification: CarryClassification,
    val notes: String,
    val isFavorite: Boolean,
    val templateSlug: String?,
    val createdAtEpochMs: Long,
    val updatedAtEpochMs: Long,
)

@Entity(tableName = "trips")
data class TripEntity(
    @PrimaryKey(autoGenerate = true)
    val id: Long = 0L,
    val name: String,
    val subtitle: String,
    val templateKey: String?,
    val targetBaseWeightGrams: Double?,
    val airlinePresetId: String?,
    val bagMode: AirlineBagMode,
    val groupMembers: List<GroupMember>,
    val createdAtEpochMs: Long,
    val updatedAtEpochMs: Long,
)

@Entity(
    tableName = "trip_items",
    foreignKeys = [
        ForeignKey(
            entity = TripEntity::class,
            parentColumns = ["id"],
            childColumns = ["tripId"],
            onDelete = ForeignKey.CASCADE,
        ),
    ],
    indices = [Index("tripId"), Index("gearItemId")],
)
data class TripItemEntity(
    @PrimaryKey(autoGenerate = true)
    val id: Long = 0L,
    val tripId: Long,
    val gearItemId: Long?,
    val name: String,
    val brand: String,
    val category: GearCategory,
    val weightGrams: Double,
    val classification: CarryClassification,
    val quantity: Int,
    val isPacked: Boolean,
    val isShared: Boolean,
    val assignedMemberId: String?,
    val notes: String,
    val sortOrder: Int,
)

@Entity(
    tableName = "kit_swaps",
    indices = [Index("tripId")],
)
data class KitSwapEntity(
    @PrimaryKey(autoGenerate = true)
    val id: Long = 0L,
    val tripId: Long?,
    val name: String,
    val category: GearCategory,
    val kitAName: String,
    val kitAGrams: Double,
    val kitBName: String,
    val kitBGrams: Double,
    val quantity: Int,
    val isEnabled: Boolean,
)
