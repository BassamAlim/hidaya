package bassamalim.hidaya.core.widgets

import android.content.Context
import bassamalim.hidaya.core.data.repositories.AppSettingsRepository
import bassamalim.hidaya.core.data.repositories.LocationRepository
import bassamalim.hidaya.core.data.repositories.PrayersRepository
import bassamalim.hidaya.core.di.IoDispatcher
import dagger.hilt.EntryPoint
import dagger.hilt.InstallIn
import dagger.hilt.android.EntryPointAccessors
import dagger.hilt.components.SingletonComponent
import kotlinx.coroutines.CoroutineDispatcher

/**
 * What the widgets need, fetched in provideGlance. Glance also creates the receivers by
 * reflection just to read their glanceAppWidget, skipping Hilt's onReceive injection, so a
 * widget must be constructible without injected fields.
 */
@EntryPoint
@InstallIn(SingletonComponent::class)
interface WidgetDependencies {
    fun appSettingsRepository(): AppSettingsRepository
    fun prayersRepository(): PrayersRepository
    fun locationRepository(): LocationRepository
    @IoDispatcher fun dispatcher(): CoroutineDispatcher

    companion object {
        fun from(context: Context): WidgetDependencies =
            EntryPointAccessors.fromApplication(context, WidgetDependencies::class.java)
    }
}
