package com.example.dailynotes

import android.appwidget.AppWidgetManager
import android.content.ComponentName
import android.content.Context
import android.content.Intent
import androidx.glance.appwidget.GlanceAppWidget
import androidx.glance.appwidget.GlanceAppWidgetReceiver
import com.example.dailynotes.widget.BlockWidget

/**
 * The "Daily tasks" widget. Android gives each receiver in the manifest one fixed name,
 * so General has its own receiver below. Don't rename or move them: placed widgets would disappear.
 */
open class BlockWidgetReceiver : GlanceAppWidgetReceiver() {
    override val glanceAppWidget: GlanceAppWidget = BlockWidget()

    override fun onReceive(context: Context, intent: Intent) {
        super.onReceive(context, intent)
        if (intent.action == Intent.ACTION_TIME_CHANGED ||
            intent.action == Intent.ACTION_TIMEZONE_CHANGED
        ) {
            runMidnightWorkNow(context)
        }
    }

    /** Android calls this when a widget is placed, after a phone restart and after an app update. */
    override fun onUpdate(
        context: Context,
        appWidgetManager: AppWidgetManager,
        appWidgetIds: IntArray
    ) {
        super.onUpdate(context, appWidgetManager, appWidgetIds)
        scheduleMidnightWork(context)
    }

    /** Android calls this when the last widget of this receiver is removed. */
    override fun onDisabled(context: Context) {
        super.onDisabled(context)
        if (!hasWidgets(context)) cancelMidnightWork(context)
    }
}

/** The "Tasks" widget: works the same, but you choose from the General lists. */
class GeneralWidgetReceiver : BlockWidgetReceiver()

/** Is there at least one widget of any kind on the home screen? */
fun hasWidgets(context: Context): Boolean {
    val manager = AppWidgetManager.getInstance(context)
    return listOf(BlockWidgetReceiver::class.java, GeneralWidgetReceiver::class.java).any {
        manager.getAppWidgetIds(ComponentName(context, it)).isNotEmpty()
    }
}
