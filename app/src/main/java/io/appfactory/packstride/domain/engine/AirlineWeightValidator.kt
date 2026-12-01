package io.appfactory.packstride.domain.engine

import io.appfactory.packstride.domain.model.AirlineBagMode
import io.appfactory.packstride.domain.model.AirlinePreset
import io.appfactory.packstride.domain.model.AirlineValidationResult
import io.appfactory.packstride.domain.model.AirlineValidationStatus
import io.appfactory.packstride.domain.model.CarryClassification
import io.appfactory.packstride.domain.model.TripItem

object AirlineWeightValidator {
    fun validate(
        packWeightGrams: Double,
        airline: AirlinePreset,
        bagMode: AirlineBagMode,
        items: List<TripItem> = emptyList(),
    ): AirlineValidationResult {
        val actual = packWeightGrams.coerceAtLeast(0.0)
        val limit =
            when (bagMode) {
                AirlineBagMode.CARRY_ON -> airline.carryOnMaxGrams
                AirlineBagMode.PERSONAL_ITEM -> airline.personalItemMaxGrams
                AirlineBagMode.CHECKED -> airline.checkedMaxGrams
            }

        if (limit == null || limit <= 0.0) {
            return AirlineValidationResult(
                airline = airline,
                bagMode = bagMode,
                status = AirlineValidationStatus.NO_LIMIT_PUBLISHED,
                actualBagGrams = actual,
                limitGrams = null,
                deltaGrams = 0.0,
                utilizationFraction = 0f,
                suggestedTrimGrams = 0.0,
                trimCandidates = emptyList(),
            )
        }

        val delta = limit - actual
        val utilization = (actual / limit).toFloat().coerceAtLeast(0f)
        val status =
            when {
                actual > limit -> AirlineValidationStatus.OVERWEIGHT
                delta <= limit * 0.10 || delta <= 500.0 -> AirlineValidationStatus.NEAR_LIMIT
                else -> AirlineValidationStatus.PASS_SAFE
            }

        val trimCandidates =
            if (status == AirlineValidationStatus.OVERWEIGHT || status == AirlineValidationStatus.NEAR_LIMIT) {
                items
                    .filter { it.classification != CarryClassification.WORN }
                    .sortedByDescending { it.lineWeightGrams }
                    .take(5)
            } else {
                emptyList()
            }

        return AirlineValidationResult(
            airline = airline,
            bagMode = bagMode,
            status = status,
            actualBagGrams = actual,
            limitGrams = limit,
            deltaGrams = delta,
            utilizationFraction = utilization,
            suggestedTrimGrams = if (delta < 0.0) -delta else 0.0,
            trimCandidates = trimCandidates,
        )
    }

    fun validateFleet(
        packWeightGrams: Double,
        bagMode: AirlineBagMode,
        airlines: List<AirlinePreset>,
    ): List<AirlineValidationResult> = airlines.map { preset ->
        validate(packWeightGrams = packWeightGrams, airline = preset, bagMode = bagMode)
    }
}
