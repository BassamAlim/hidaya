package bassamalim.hidaya.core.widgets

import android.content.Context
import android.content.Intent
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.setValue
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.glance.GlanceId
import androidx.glance.GlanceModifier
import androidx.glance.GlanceTheme
import androidx.glance.action.clickable
import androidx.glance.appwidget.GlanceAppWidget
import androidx.glance.appwidget.provideContent
import androidx.glance.background
import androidx.glance.layout.Alignment
import androidx.glance.layout.Box
import androidx.glance.layout.Column
import androidx.glance.layout.Spacer
import androidx.glance.layout.fillMaxSize
import androidx.glance.layout.fillMaxWidth
import androidx.glance.layout.height
import androidx.glance.layout.padding
import androidx.glance.text.FontWeight
import androidx.glance.text.Text
import androidx.glance.text.TextAlign
import androidx.glance.text.TextStyle
import bassamalim.hidaya.R
import bassamalim.hidaya.core.enums.Prayer
import bassamalim.hidaya.core.models.Location
import bassamalim.hidaya.core.models.PrayerTimeCalculatorSettings
import bassamalim.hidaya.core.receivers.NextPrayerWidgetReceiver
import bassamalim.hidaya.core.utils.LangUtils
import bassamalim.hidaya.core.utils.LangUtils.translateNums
import bassamalim.hidaya.core.utils.LangUtils.withAppLocale
import bassamalim.hidaya.core.utils.PrayerTimeUtils
import java.time.Duration
import java.time.ZonedDateTime
import java.util.Locale
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.withContext

private data class NextPrayerData(
    val headerResId: Int,
    val name: String,
    val timeString: String,
    val remainingText: String
)

/** The athans from yesterday to tomorrow, sorted, and what they were calculated from */
private data class Schedule(
    val key: List<Any>,
    val athans: List<Pair<Prayer, ZonedDateTime>>
)

class NextPrayerWidget : GlanceAppWidget() {

    // Set first thing in provideGlance, the only way in to everything that reads these
    private lateinit var dependencies: WidgetDependencies
    private val appSettingsRepository get() = dependencies.appSettingsRepository()
    private val prayersRepository get() = dependencies.prayersRepository()
    private val locationRepository get() = dependencies.locationRepository()
    private val dispatcher get() = dependencies.dispatcher()

    override suspend fun provideGlance(context: Context, id: GlanceId) {
        dependencies = WidgetDependencies.from(context)
        val seenRefresh = widgetRefreshes.value
        val initial = loadSnapshot(context)
        NextPrayerWidgetReceiver.scheduleNextMinute(context)

        provideContent {
            var snapshot by rememberSnapshot(initial, seenRefresh) { loadSnapshot(context) }
            // provideGlance only runs when a session starts; an update that arrives while the
            // session is alive (~45s) doesn't rerun it. So a tick due inside the session is
            // handled here: redraw at the minute and arm the next one.
            LaunchedEffect(Unit) {
                while (true) {
                    delay(60_000 - System.currentTimeMillis() % 60_000)
                    snapshot = loadSnapshot(context)
                    NextPrayerWidgetReceiver.scheduleNextMinute(context)
                }
            }

            GlanceTheme(colors = widgetColors(snapshot.theme)) {
                WidgetContent(snapshot.data, snapshot.context)
            }
        }
    }

    private suspend fun loadSnapshot(context: Context): WidgetSnapshot<NextPrayerData?> {
        val localized = context.withAppLocale()  // app language, not the device's (pre-API 33)
        return WidgetSnapshot(
            theme = appSettingsRepository.getTheme().first(),
            context = localized,
            data = withContext(dispatcher) { getNextPrayerData(localized) }
        )
    }

    @Composable
    private fun WidgetContent(data: NextPrayerData?, context: Context) {
        Box(
            modifier = GlanceModifier
                .widgetBackground()
                .clickable {
                    val intent = context.packageManager.getLaunchIntentForPackage(context.packageName)
                    intent?.let {
                        it.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                        context.startActivity(it)
                    }
                }
        ) {
            if (data == null) {
                Box(
                    modifier = GlanceModifier.fillMaxSize(),
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        text = context.getString(R.string.error_fetching_data),
                        style = TextStyle(
                            color = GlanceTheme.colors.onSurface,
                            textAlign = TextAlign.Center,
                            fontSize = 12.sp
                        )
                    )
                }
            } else {
                Column(
                    modifier = GlanceModifier.fillMaxSize(),
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    // Header strip
                    Box(
                        modifier = GlanceModifier
                            .fillMaxWidth()
                            .background(GlanceTheme.colors.primaryContainer)
                            .padding(horizontal = 12.dp, vertical = 6.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        Text(
                            text = context.getString(data.headerResId),
                            style = TextStyle(
                                color = GlanceTheme.colors.onPrimaryContainer,
                                fontSize = 11.sp,
                                fontWeight = FontWeight.Medium,
                                textAlign = TextAlign.Center
                            )
                        )
                    }

                    // Prayer name and time
                    Column(
                        modifier = GlanceModifier
                            .fillMaxSize()
                            .padding(horizontal = 12.dp, vertical = 10.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalAlignment = Alignment.CenterHorizontally
                    ) {
                        Text(
                            text = data.name,
                            style = TextStyle(
                                color = GlanceTheme.colors.primary,
                                fontSize = 22.sp,
                                fontWeight = FontWeight.Bold,
                                textAlign = TextAlign.Center
                            )
                        )

                        Spacer(modifier = GlanceModifier.height(4.dp))

                        Text(
                            text = data.timeString,
                            style = TextStyle(
                                color = GlanceTheme.colors.onSurface,
                                fontSize = 17.sp,
                                fontWeight = FontWeight.Medium,
                                textAlign = TextAlign.Center
                            )
                        )

                        Spacer(modifier = GlanceModifier.height(6.dp))

                        Text(
                            text = data.remainingText,
                            style = TextStyle(
                                color = GlanceTheme.colors.onSurfaceVariant,
                                fontSize = 12.sp,
                                textAlign = TextAlign.Center
                            )
                        )
                    }
                }
            }
        }
    }

    private suspend fun getNextPrayerData(context: Context): NextPrayerData? {
        val location = locationRepository.getLocation().first<Location?>() ?: return null
        val settings = prayersRepository.getPrayerTimesCalculatorSettings().first()
        val language = LangUtils.getAppLanguage()
        val numeralsLanguage = appSettingsRepository.getNumeralsLanguage().first()
        val timeFormat = appSettingsRepository.getTimeFormat().first()
        val prayerNames = context.resources.getStringArray(R.array.prayer_names)
        val now = ZonedDateTime.now()

        val entries = getSchedule(location, settings, now).athans

        // Keep showing the prayer that just started for 30 minutes after its athan
        val recent = entries.lastOrNull { (_, time) ->
            !time.isAfter(now) && Duration.between(time, now) < SHOW_PREVIOUS_FOR
        }
        val (prayer, time) = recent
            ?: entries.firstOrNull { (_, time) -> time.isAfter(now) }
            ?: return null

        val timeString = PrayerTimeUtils.formatPrayerTime(
            time = time,
            language = language,
            numeralsLanguage = numeralsLanguage,
            timeFormat = timeFormat
        )

        if (recent != null) {
            val passedMinutes = Duration.between(time, now).toMinutes().toInt()
            return NextPrayerData(
                headerResId = R.string.previous_prayer,
                name = getPrayerName(prayer, prayerNames),
                timeString = timeString,
                remainingText = context.getString(
                    R.string.passed,
                    translateNums(
                        context.getString(R.string.minutes_short, passedMinutes.toString()),
                        numeralsLanguage
                    )
                )
            )
        }

        // Rounded up: a tick lands just after a whole minute, so rounding down would show
        // one minute too few (and "0 min" for the last minute)
        val remainingMinutes = (Duration.between(now, time).toMillis() + 59_999) / 60_000
        val hours = (remainingMinutes / 60).toInt()
        val minutes = (remainingMinutes % 60).toInt()
        val remainingFormatted = translateNums(
            string =
                if (hours > 0) String.format(Locale.US, "%d:%02d", hours, minutes)
                else context.getString(R.string.minutes_short, minutes.toString()),
            numeralsLanguage = numeralsLanguage
        )

        return NextPrayerData(
            headerResId = R.string.next_prayer,
            name = getPrayerName(prayer, prayerNames),
            timeString = timeString,
            remainingText = context.getString(R.string.remaining, remainingFormatted)
        )
    }

    /**
     * The widget redraws every minute, but the athans only change with the day, the location,
     * the calculation settings or the time zone, so they're calculated once and reused.
     */
    private suspend fun getSchedule(
        location: Location,
        settings: PrayerTimeCalculatorSettings,
        now: ZonedDateTime
    ): Schedule {
        val key = listOf(location, settings, now.toLocalDate(), now.zone)
        cachedSchedule?.let { if (it.key == key) return it }

        val timeZoneId = locationRepository.getTimeZone(location.ids.cityId)
        // Yesterday (for a late Ishaa just before midnight), today and tomorrow (for Fajr)
        val athans = (-1..1).flatMap { dayOffset ->
            PrayerTimeUtils.getPrayerTimes(
                settings = settings,
                selectedTimeZoneId = timeZoneId,
                location = location,
                date = now.toLocalDate().plusDays(dayOffset.toLong())
            ).entries
                .filter { (prayer, time) -> prayer in ATHAN_PRAYERS && time != null }
                .map { (prayer, time) -> prayer to time!! }
        }.sortedBy { it.second }

        return Schedule(key, athans).also { cachedSchedule = it }
    }

    private fun getPrayerName(prayer: Prayer, names: Array<String>) = when (prayer) {
        Prayer.FAJR -> names[0]
        Prayer.SUNRISE -> names[1]
        Prayer.DHUHR -> names[2]
        Prayer.ASR -> names[3]
        Prayer.MAGHRIB -> names[4]
        Prayer.ISHAA -> names[5]
        Prayer.SUNSET -> ""
    }

    private companion object {
        val ATHAN_PRAYERS = setOf(
            Prayer.FAJR, Prayer.DHUHR, Prayer.ASR, Prayer.MAGHRIB, Prayer.ISHAA
        )
        val SHOW_PREVIOUS_FOR: Duration = Duration.ofMinutes(30)

        // Lives as long as the process; a new widget instance is made for every update
        @Volatile private var cachedSchedule: Schedule? = null
    }

}
