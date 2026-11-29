package bassamalim.hidaya.core.receivers

import android.app.AlarmManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import androidx.glance.appwidget.GlanceAppWidget
import androidx.glance.appwidget.GlanceAppWidgetReceiver
import androidx.glance.appwidget.updateAll
import bassamalim.hidaya.core.data.repositories.AppSettingsRepository
import bassamalim.hidaya.core.data.repositories.LocationRepository
import bassamalim.hidaya.core.data.repositories.PrayersRepository
import bassamalim.hidaya.core.di.IoDispatcher
import bassamalim.hidaya.core.widgets.NextPrayerWidget
import dagger.hilt.android.AndroidEntryPoint
import jakarta.inject.Inject
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.MainScope
import kotlinx.coroutines.launch

@AndroidEntryPoint
class NextPrayerWidgetReceiver : GlanceAppWidgetReceiver() {

    @Inject lateinit var appSettingsRepository: AppSettingsRepository
    @Inject lateinit var prayersRepository: PrayersRepository
    @Inject lateinit var locationRepository: LocationRepository
    @Inject @IoDispatcher lateinit var dispatcher: CoroutineDispatcher

    override val glanceAppWidget: GlanceAppWidget
        get() = NextPrayerWidget(
            appSettingsRepository = appSettingsRepository,
            prayersRepository = prayersRepository,
            locationRepository = locationRepository,
            dispatcher = dispatcher
        )

    override fun onReceive(context: Context, intent: Intent) {
        super.onReceive(context, intent)
        when (intent.action) {
            // A clock or time zone change makes the scheduled tick and the shown times stale
            ACTION_UPDATE, Intent.ACTION_TIME_CHANGED, Intent.ACTION_TIMEZONE_CHANGED -> {
                // Armed here, not only in provideGlance: an update that lands in a live
                // session doesn't rerun provideGlance, which used to end the chain
                scheduleNextMinute(context)
                // goAsync keeps the process from being frozen before the redraw finishes
                val pendingResult = goAsync()
                MainScope().launch {
                    try {
                        glanceAppWidget.updateAll(context)
                    } finally {
                        pendingResult.finish()
                    }
                }
            }
        }
    }

    override fun onDisabled(context: Context) {
        super.onDisabled(context)
        cancelUpdates(context)
    }

    companion object {
        const val ACTION_UPDATE = "bassamalim.hidaya.NEXT_PRAYER_WIDGET_UPDATE"

        /**
         * Redraws the widget at the next whole minute, so the countdown and the 30-minute
         * switch land on time; every tick sets the next one. RTC doesn't wake the phone: while
         * the screen is off nothing runs, and the missed redraw is delivered when it turns on.
         */
        fun scheduleNextMinute(context: Context) {
            val atMillis = (System.currentTimeMillis() / 60_000 + 1) * 60_000
            val alarmManager = context.getSystemService(Context.ALARM_SERVICE) as AlarmManager
            alarmManager.setExact(AlarmManager.RTC, atMillis, buildPendingIntent(context))
        }

        fun cancelUpdates(context: Context) {
            val alarmManager = context.getSystemService(Context.ALARM_SERVICE) as AlarmManager
            alarmManager.cancel(buildPendingIntent(context))
        }

        private fun buildPendingIntent(context: Context) = PendingIntent.getBroadcast(
            context,
            REQUEST_CODE,
            Intent(context, NextPrayerWidgetReceiver::class.java).apply { action = ACTION_UPDATE },
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )

        private const val REQUEST_CODE = 5001
    }

}
