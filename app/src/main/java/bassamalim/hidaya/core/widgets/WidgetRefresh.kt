package bassamalim.hidaya.core.widgets

import android.appwidget.AppWidgetManager
import android.content.ComponentName
import android.content.Context
import android.content.Intent
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.MutableState
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import bassamalim.hidaya.core.enums.Theme
import bassamalim.hidaya.core.receivers.NextPrayerWidgetReceiver
import bassamalim.hidaya.core.receivers.PrayersWidgetReceiver
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.dropWhile
import kotlinx.coroutines.flow.update

private val refreshCount = MutableStateFlow(0)

/**
 * Counts [refreshWidgets] calls. A widget's Glance session lives ~45s, and an update that
 * arrives meanwhile doesn't rerun provideGlance, so a live session listens to this instead.
 */
val widgetRefreshes: StateFlow<Int> = refreshCount

/** What a widget draws: the app theme, a context in the app language, and its data */
data class WidgetSnapshot<T>(val theme: Theme, val context: Context, val data: T)

/**
 * [initial], reloaded with [load] on every refresh after [seenRefresh] (the [widgetRefreshes]
 * value read before [initial] was loaded, so none is missed in between)
 */
@Composable
fun <T> rememberSnapshot(
    initial: WidgetSnapshot<T>,
    seenRefresh: Int,
    load: suspend () -> WidgetSnapshot<T>
): MutableState<WidgetSnapshot<T>> {
    val snapshot = remember { mutableStateOf(initial) }
    LaunchedEffect(Unit) {
        widgetRefreshes.dropWhile { it == seenRefresh }.collect { snapshot.value = load() }
    }
    return snapshot
}

/**
 * Redraws every placed home screen widget, e.g. for new prayer times or after the language,
 * numerals or time format changed. Widgets only redraw when told to.
 */
fun refreshWidgets(context: Context) {
    refreshCount.update { it + 1 }  // for running sessions; the broadcast starts the others
    val manager = AppWidgetManager.getInstance(context)

    for (receiver in listOf(PrayersWidgetReceiver::class.java, NextPrayerWidgetReceiver::class.java)) {
        val ids = manager.getAppWidgetIds(ComponentName(context, receiver))
        if (ids.isEmpty()) continue

        context.sendBroadcast(
            Intent(context, receiver)
                .setAction(AppWidgetManager.ACTION_APPWIDGET_UPDATE)
                .putExtra(AppWidgetManager.EXTRA_APPWIDGET_IDS, ids)
        )
    }
}
