package io.appfactory.packstride

import android.content.Context
import io.appfactory.packstride.data.local.PackStrideDatabase
import io.appfactory.packstride.data.prefs.DataStoreUserPreferencesRepository
import io.appfactory.packstride.data.prefs.UserPreferencesRepository
import io.appfactory.packstride.data.repository.GearLockerRepository
import io.appfactory.packstride.data.repository.KitSwapRepository
import io.appfactory.packstride.data.repository.PackStrideBackupService
import io.appfactory.packstride.data.repository.RoomGearLockerRepository
import io.appfactory.packstride.data.repository.RoomKitSwapRepository
import io.appfactory.packstride.data.repository.RoomPackStrideBackupService
import io.appfactory.packstride.data.repository.RoomTripChecklistRepository
import io.appfactory.packstride.data.repository.RoomTripRepository
import io.appfactory.packstride.data.repository.TripChecklistRepository
import io.appfactory.packstride.data.repository.TripRepository
import io.appfactory.packstride.platform.AccountAuthRepository
import io.appfactory.packstride.platform.EntitlementRepository
import io.appfactory.packstride.platform.InAppReviewHelper
import io.appfactory.packstride.platform.LocalPreviewEntitlementRepository
import io.appfactory.packstride.platform.PlatformAccountAuthRepository
import io.appfactory.packstride.platform.PlatformInAppReviewHelper
import io.appfactory.packstride.platform.widget.PackStrideWidgetUpdater

fun interface WidgetRefreshTrigger {
    suspend fun refresh()
}

class AppContainer private constructor(context: Context) {
    private val appContext = context.applicationContext

    val database: PackStrideDatabase by lazy {
        PackStrideDatabase.getInstance(appContext)
    }

    val preferencesRepository: UserPreferencesRepository by lazy {
        DataStoreUserPreferencesRepository(appContext)
    }

    val entitlementRepository: EntitlementRepository by lazy {
        LocalPreviewEntitlementRepository(appContext)
    }

    val accountAuthRepository: AccountAuthRepository by lazy {
        PlatformAccountAuthRepository(appContext)
    }

    val inAppReviewHelper: InAppReviewHelper by lazy {
        PlatformInAppReviewHelper()
    }

    val gearLockerRepository: GearLockerRepository by lazy {
        RoomGearLockerRepository(database.gearDao())
    }

    val tripRepository: TripRepository by lazy {
        RoomTripRepository(database, preferencesRepository)
    }

    val tripChecklistRepository: TripChecklistRepository by lazy {
        RoomTripChecklistRepository(database)
    }

    val kitSwapRepository: KitSwapRepository by lazy {
        RoomKitSwapRepository(database.kitSwapDao())
    }

    val backupService: PackStrideBackupService by lazy {
        RoomPackStrideBackupService(database, preferencesRepository)
    }

    val widgetRefreshTrigger: WidgetRefreshTrigger by lazy {
        WidgetRefreshTrigger { PackStrideWidgetUpdater.refresh(appContext) }
    }

    companion object {
        @Volatile
        private var instance: AppContainer? = null

        fun from(context: Context): AppContainer {
            val appCtx = context.applicationContext
            val existing = instance
            if (existing != null && existing.appContext === appCtx) return existing
            return synchronized(this) {
                val locked = instance
                if (locked != null && locked.appContext === appCtx) {
                    locked
                } else {
                    AppContainer(appCtx).also { instance = it }
                }
            }
        }
    }
}
