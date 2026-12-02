package io.appfactory.packstride.platform

import kotlinx.coroutines.flow.StateFlow

enum class AppTier {
    FREE,
    PRO,
}

enum class EntitlementSource {
    DEFAULT_FREE,
    LOCAL_PREVIEW_UNLOCK,
    PLAY_BILLING,
}

enum class SubscriptionPlan(
    val id: String,
    val title: String,
    val priceLabel: String,
    val periodLabel: String,
    val badge: String?,
    val description: String,
) {
    MONTHLY(
        id = "packstride_pro_monthly",
        title = "Monthly Trail Pass",
        priceLabel = "$2.99",
        periodLabel = "/ month",
        badge = null,
        description = "Flexible month-to-month access to all Pro field tools.",
    ),
    YEARLY(
        id = "packstride_pro_yearly",
        title = "Annual Thru-Hiker",
        priceLabel = "$19.99",
        periodLabel = "/ year",
        badge = "Save 44%",
        description = "Full year of Airline Validator, Kit Swaps, Group Split, and Exports.",
    ),
    LIFETIME(
        id = "packstride_pro_lifetime",
        title = "Lifetime Basecamp",
        priceLabel = "$39.99",
        periodLabel = "one-time",
        badge = "Best Value",
        description = "Own PackStride Pro permanently with all future offline tools.",
    ),
}

/**
 * Single source of truth for Free vs Pro entitlements across the app.
 * UI & ViewModels read [tier] only, allowing full Free/Pro testing before
 * Google Play Billing is connected in `src/play/`.
 */
interface EntitlementRepository {
    val tier: StateFlow<AppTier>
    val source: StateFlow<EntitlementSource>
    val isBillingLive: Boolean

    suspend fun setPreviewTier(tier: AppTier)

    suspend fun refreshEntitlements()

    suspend fun restorePurchases(): Result<AppTier>
}
