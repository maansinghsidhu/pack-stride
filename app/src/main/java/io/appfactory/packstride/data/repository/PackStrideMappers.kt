package io.appfactory.packstride.data.repository

import io.appfactory.packstride.data.local.GearItemEntity
import io.appfactory.packstride.data.local.KitSwapEntity
import io.appfactory.packstride.data.local.TripEntity
import io.appfactory.packstride.data.local.TripItemEntity
import io.appfactory.packstride.domain.model.GearItem
import io.appfactory.packstride.domain.model.KitSwapPair
import io.appfactory.packstride.domain.model.Trip
import io.appfactory.packstride.domain.model.TripItem

internal fun GearItemEntity.toDomain(): GearItem = GearItem(
    id = id,
    name = name,
    brand = brand,
    category = category,
    weightGrams = weightGrams,
    classification = classification,
    notes = notes,
    isFavorite = isFavorite,
    templateSlug = templateSlug,
    createdAtEpochMs = createdAtEpochMs,
    updatedAtEpochMs = updatedAtEpochMs,
)

internal fun GearItem.toEntity(now: Long): GearItemEntity = GearItemEntity(
    id = id,
    name = name,
    brand = brand,
    category = category,
    weightGrams = weightGrams.coerceAtLeast(0.0),
    classification = classification,
    notes = notes,
    isFavorite = isFavorite,
    templateSlug = templateSlug,
    createdAtEpochMs = if (createdAtEpochMs > 0L) createdAtEpochMs else now,
    updatedAtEpochMs = now,
)

internal fun TripEntity.toDomain(): Trip = Trip(
    id = id,
    name = name,
    subtitle = subtitle,
    templateKey = templateKey,
    targetBaseWeightGrams = targetBaseWeightGrams,
    airlinePresetId = airlinePresetId,
    bagMode = bagMode,
    groupMembers = groupMembers,
    createdAtEpochMs = createdAtEpochMs,
    updatedAtEpochMs = updatedAtEpochMs,
)

internal fun Trip.toEntity(now: Long): TripEntity = TripEntity(
    id = id,
    name = name,
    subtitle = subtitle,
    templateKey = templateKey,
    targetBaseWeightGrams = targetBaseWeightGrams,
    airlinePresetId = airlinePresetId,
    bagMode = bagMode,
    groupMembers = groupMembers,
    createdAtEpochMs = if (createdAtEpochMs > 0L) createdAtEpochMs else now,
    updatedAtEpochMs = now,
)

internal fun TripItemEntity.toDomain(): TripItem = TripItem(
    id = id,
    tripId = tripId,
    gearItemId = gearItemId,
    name = name,
    brand = brand,
    category = category,
    weightGrams = weightGrams,
    classification = classification,
    quantity = quantity,
    isPacked = isPacked,
    isShared = isShared,
    assignedMemberId = assignedMemberId,
    notes = notes,
    sortOrder = sortOrder,
)

internal fun TripItem.toEntity(): TripItemEntity = TripItemEntity(
    id = id,
    tripId = tripId,
    gearItemId = gearItemId,
    name = name,
    brand = brand,
    category = category,
    weightGrams = weightGrams.coerceAtLeast(0.0),
    classification = classification,
    quantity = quantity.coerceAtLeast(1),
    isPacked = isPacked,
    isShared = isShared,
    assignedMemberId = assignedMemberId,
    notes = notes,
    sortOrder = sortOrder,
)

internal fun KitSwapEntity.toDomain(): KitSwapPair = KitSwapPair(
    id = id,
    tripId = tripId,
    name = name,
    category = category,
    kitAName = kitAName,
    kitAGrams = kitAGrams,
    kitBName = kitBName,
    kitBGrams = kitBGrams,
    quantity = quantity,
    isEnabled = isEnabled,
)

internal fun KitSwapPair.toEntity(): KitSwapEntity = KitSwapEntity(
    id = id,
    tripId = tripId,
    name = name,
    category = category,
    kitAName = kitAName,
    kitAGrams = kitAGrams.coerceAtLeast(0.0),
    kitBName = kitBName,
    kitBGrams = kitBGrams.coerceAtLeast(0.0),
    quantity = quantity.coerceAtLeast(1),
    isEnabled = isEnabled,
)
