package bassamalim.hidaya.core.receivers

import androidx.glance.appwidget.GlanceAppWidget
import androidx.glance.appwidget.GlanceAppWidgetReceiver
import bassamalim.hidaya.core.widgets.PrayersWidget

class PrayersWidgetReceiver : GlanceAppWidgetReceiver() {

    override val glanceAppWidget: GlanceAppWidget = PrayersWidget()

}