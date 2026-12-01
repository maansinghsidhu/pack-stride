package io.appfactory.packstride.domain.engine

import io.appfactory.packstride.domain.model.KitSwapPair
import io.appfactory.packstride.domain.model.KitSwapPairDelta
import io.appfactory.packstride.domain.model.KitSwapSummary

object KitSwapSimulator {
    fun simulate(baselineBaseWeightGrams: Double, swaps: List<KitSwapPair>): KitSwapSummary {
        val baseline = baselineBaseWeightGrams.coerceAtLeast(0.0)
        val pairDeltas =
            swaps.map { pair ->
                val qty = pair.quantity.coerceAtLeast(1)
                val kitATotal = pair.kitAGrams.coerceAtLeast(0.0) * qty
                val kitBTotal = pair.kitBGrams.coerceAtLeast(0.0) * qty
                val saved = kitATotal - kitBTotal
                val pct = if (kitATotal > 0.0) (saved / kitATotal) * 100.0 else 0.0
                KitSwapPairDelta(pair = pair, deltaGrams = saved, savingsPercent = pct)
            }

        val enabledDeltas = pairDeltas.filter { it.pair.isEnabled }
        val netSavings = enabledDeltas.sumOf { it.deltaGrams }
        val kitBWeight = (baseline - netSavings).coerceAtLeast(0.0)
        val overallPct = if (baseline > 0.0) (netSavings / baseline) * 100.0 else 0.0

        return KitSwapSummary(
            kitABaseWeightGrams = baseline,
            kitBBaseWeightGrams = kitBWeight,
            netSavingsGrams = netSavings,
            savingsPercent = overallPct,
            enabledSwapCount = enabledDeltas.size,
            pairDeltas = pairDeltas,
        )
    }
}
