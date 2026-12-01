package io.appfactory.packstride.data.local

import androidx.room.TypeConverter
import io.appfactory.packstride.domain.model.AirlineBagMode
import io.appfactory.packstride.domain.model.CarryClassification
import io.appfactory.packstride.domain.model.GearCategory
import io.appfactory.packstride.domain.model.GroupMember
import kotlinx.serialization.encodeToString
import kotlinx.serialization.json.Json

class PackStrideTypeConverters {
    private val json = Json { ignoreUnknownKeys = true }

    @TypeConverter
    fun fromGearCategory(value: GearCategory): String = value.name

    @TypeConverter
    fun toGearCategory(raw: String): GearCategory =
        runCatching { GearCategory.valueOf(raw) }.getOrDefault(GearCategory.MISC)

    @TypeConverter
    fun fromCarryClassification(value: CarryClassification): String = value.name

    @TypeConverter
    fun toCarryClassification(raw: String): CarryClassification =
        runCatching { CarryClassification.valueOf(raw) }.getOrDefault(CarryClassification.BASE)

    @TypeConverter
    fun fromAirlineBagMode(value: AirlineBagMode): String = value.name

    @TypeConverter
    fun toAirlineBagMode(raw: String): AirlineBagMode =
        runCatching { AirlineBagMode.valueOf(raw) }.getOrDefault(AirlineBagMode.CARRY_ON)

    @TypeConverter
    fun fromGroupMembers(members: List<GroupMember>): String = json.encodeToString(members)

    @TypeConverter
    fun toGroupMembers(raw: String): List<GroupMember> = runCatching { json.decodeFromString<List<GroupMember>>(raw) }
        .getOrElse { listOf(GroupMember(id = "self", name = "Me")) }
}
