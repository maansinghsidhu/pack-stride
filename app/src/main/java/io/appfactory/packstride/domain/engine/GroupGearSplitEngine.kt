package io.appfactory.packstride.domain.engine

import io.appfactory.packstride.domain.model.CarryClassification
import io.appfactory.packstride.domain.model.GroupMember
import io.appfactory.packstride.domain.model.GroupSplitSummary
import io.appfactory.packstride.domain.model.MemberLoadSummary
import io.appfactory.packstride.domain.model.TripItem
import kotlin.math.roundToInt

private class LoadAccumulator(members: List<GroupMember>) {
    val personal = members.associate { it.id to 0.0 }.toMutableMap()
    val shared = members.associate { it.id to 0.0 }.toMutableMap()
    val counts = members.associate { it.id to 0 }.toMutableMap()
    val unassignedShared = mutableListOf<TripItem>()
    private val validIds = members.map { it.id }.toSet()
    private val primaryId = members.first().id

    fun add(item: TripItem) {
        val weight = item.lineWeightGrams
        val ownerId = item.assignedMemberId?.takeIf { it in validIds }
        if (item.isShared && ownerId == null) {
            unassignedShared += item
            return
        }
        val targetId = ownerId ?: primaryId
        val targetMap = if (item.isShared) shared else personal
        targetMap[targetId] = (targetMap[targetId] ?: 0.0) + weight
        counts[targetId] = (counts[targetId] ?: 0) + 1
    }
}

object GroupGearSplitEngine {
    fun analyze(items: List<TripItem>, members: List<GroupMember>): GroupSplitSummary {
        val safeMembers = members.ifEmpty { listOf(GroupMember(id = "self", name = "Me")) }
        val acc = LoadAccumulator(safeMembers)
        items
            .filter { it.classification != CarryClassification.WORN }
            .forEach { acc.add(it) }

        val totalAssigned =
            safeMembers.sumOf { (acc.personal[it.id] ?: 0.0) + (acc.shared[it.id] ?: 0.0) }
        val average = if (safeMembers.isNotEmpty()) totalAssigned / safeMembers.size else 0.0
        val loads = buildMemberSummaries(safeMembers, acc, average)
        val spread =
            ((loads.maxOfOrNull { it.totalLoadGrams } ?: 0.0) - (loads.minOfOrNull { it.totalLoadGrams } ?: 0.0))
                .coerceAtLeast(0.0)
        val score =
            if (safeMembers.size <= 1 || average <= 0.0) {
                100
            } else {
                (100.0 - (spread / average) * 50.0).roundToInt().coerceIn(0, 100)
            }

        return GroupSplitSummary(
            memberLoads = loads,
            unassignedSharedGrams = acc.unassignedShared.sumOf { it.lineWeightGrams },
            unassignedSharedItems = acc.unassignedShared,
            totalAssignedGrams = totalAssigned,
            averageMemberLoadGrams = average,
            maxSpreadGrams = spread,
            balanceScorePercent = score,
        )
    }

    fun autoBalanceSharedGear(items: List<TripItem>, members: List<GroupMember>): List<TripItem> {
        val safeMembers = members.ifEmpty { listOf(GroupMember(id = "self", name = "Me")) }
        val primaryId = safeMembers.first().id
        val runningTotals = safeMembers.associate { it.id to 0.0 }.toMutableMap()

        items
            .filter { !it.isShared && it.classification != CarryClassification.WORN }
            .forEach { item ->
                val targetId = item.assignedMemberId?.takeIf { runningTotals.containsKey(it) } ?: primaryId
                runningTotals[targetId] = (runningTotals[targetId] ?: 0.0) + item.lineWeightGrams
            }

        val assignedSharedIds = mutableMapOf<Long, String>()
        items
            .filter { it.isShared }
            .sortedWith(compareByDescending<TripItem> { it.lineWeightGrams }.thenBy { it.id })
            .forEach { sharedItem ->
                val lightestMember =
                    safeMembers.minByOrNull { runningTotals[it.id] ?: 0.0 } ?: safeMembers.first()
                assignedSharedIds[sharedItem.id] = lightestMember.id
                if (sharedItem.classification != CarryClassification.WORN) {
                    val cur = runningTotals[lightestMember.id] ?: 0.0
                    runningTotals[lightestMember.id] = cur + sharedItem.lineWeightGrams
                }
            }

        return items.map { item ->
            if (item.isShared) item.copy(assignedMemberId = assignedSharedIds[item.id]) else item
        }
    }

    private fun buildMemberSummaries(
        members: List<GroupMember>,
        acc: LoadAccumulator,
        average: Double,
    ): List<MemberLoadSummary> = members.map { member ->
        val personal = acc.personal[member.id] ?: 0.0
        val shared = acc.shared[member.id] ?: 0.0
        val total = personal + shared
        MemberLoadSummary(
            member = member,
            personalGrams = personal,
            assignedSharedGrams = shared,
            totalLoadGrams = total,
            itemCount = acc.counts[member.id] ?: 0,
            deviationFromAverageGrams = total - average,
        )
    }
}
