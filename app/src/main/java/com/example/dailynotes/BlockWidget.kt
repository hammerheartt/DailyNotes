package com.example.dailynotes

import android.appwidget.AppWidgetManager
import android.content.ComponentName
import android.content.Context
import android.content.Intent
import androidx.annotation.DrawableRes
import androidx.annotation.Keep
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.datastore.preferences.core.intPreferencesKey
import androidx.glance.ColorFilter
import androidx.glance.GlanceId
import androidx.glance.GlanceModifier
import androidx.glance.Image
import androidx.glance.ImageProvider
import androidx.glance.LocalContext
import androidx.glance.action.Action
import androidx.glance.action.ActionParameters
import androidx.glance.action.actionParametersOf
import androidx.glance.action.actionStartActivity
import androidx.glance.action.clickable
import androidx.glance.appwidget.CheckBox
import androidx.glance.appwidget.CheckboxDefaults
import androidx.glance.appwidget.GlanceAppWidget
import androidx.glance.appwidget.GlanceAppWidgetReceiver
import androidx.glance.appwidget.action.ActionCallback
import androidx.glance.appwidget.action.ToggleableStateKey
import androidx.glance.appwidget.action.actionRunCallback
import androidx.glance.appwidget.lazy.LazyColumn
import androidx.glance.appwidget.lazy.items
import androidx.glance.appwidget.provideContent
import androidx.glance.appwidget.updateAll
import androidx.glance.background
import androidx.glance.currentState
import androidx.glance.layout.Alignment
import androidx.glance.layout.Box
import androidx.glance.layout.Column
import androidx.glance.layout.Row
import androidx.glance.layout.Spacer
import androidx.glance.layout.fillMaxSize
import androidx.glance.layout.fillMaxWidth
import androidx.glance.layout.height
import androidx.glance.layout.padding
import androidx.glance.layout.size
import androidx.glance.text.FontWeight
import androidx.glance.text.Text
import androidx.glance.text.TextStyle
import androidx.glance.unit.ColorProvider
import com.example.dailynotes.ui.theme.BrightGrey
import com.example.dailynotes.ui.theme.DarkGrey
import com.example.dailynotes.ui.theme.DimGrey
import com.example.dailynotes.ui.theme.MediumGrey
import com.example.dailynotes.ui.theme.SoftGrey
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.first
import java.time.LocalDate

val WIDGET_BLOCK_ID = intPreferencesKey("blockId")
val ITEM_ID = ActionParameters.Key<Int>("itemId")
val BLOCK_ID = ActionParameters.Key<Int>("blockId")
val NEW_IS_DONE = ActionParameters.Key<Boolean>("newIsDone")

/** The date the widgets are drawn for. A flow, so a widget that is already in memory sees a new day. */
private val widgetToday = MutableStateFlow(LocalDate.now())

/** Call this after every change, and when a new day may have started. */
suspend fun redrawWidgets(context: Context) {
    widgetToday.value = LocalDate.now()
    BlockWidget().updateAll(context)
}

/**
 * The "Daily tasks" widget. Android gives each receiver in the manifest one fixed name,
 * so General has its own receiver below. Don't rename this class: placed widgets would disappear.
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

class BlockWidget : GlanceAppWidget() {
    override suspend fun provideGlance(context: Context, id: GlanceId) {
        widgetToday.value = LocalDate.now()
        val dao = AppDatabase.get(context).blockDao()
        val firstBlocks = dao.getAllBlocks().first()
        val firstItems = dao.getItems().first()

        provideContent {
            val blockId = currentState(WIDGET_BLOCK_ID)
            val blocks by remember { dao.getAllBlocks() }.collectAsState(firstBlocks)
            val allItems by remember { dao.getItems() }.collectAsState(firstItems)
            val today by widgetToday.collectAsState()

            if (blockId == null) {
                // A new widget: no list is chosen yet, so draw only the empty box.
                Box(modifier = GlanceModifier.fillMaxSize().background(DarkGrey)) {}
            } else {
                WidgetContent(
                    block = blocks.find { it.id == blockId },
                    blockItems = allItems.filter { it.blockId == blockId },
                    today = today
                )
            }
        }
    }
}

/** Glance creates this class by its name, so the release build must not remove its constructor. */
@Keep
class ToggleItemAction : ActionCallback {
    override suspend fun onAction(
        context: Context,
        glanceId: GlanceId,
        parameters: ActionParameters
    ) {
        val itemId = parameters[ITEM_ID] ?: return
        // The checkbox sends its new state itself. The space around it sends NEW_IS_DONE.
        val isChecked = parameters[ToggleableStateKey] ?: parameters[NEW_IS_DONE] ?: return
        val lastDone = if (isChecked) LocalDate.now() else null

        AppDatabase.get(context).blockDao().setLastDone(itemId, lastDone)
        redrawWidgets(context)
    }
}

@Composable
fun WidgetContent(block: Block?, blockItems: List<Item>, today: LocalDate) {
    fun isDone(item: Item) = block != null && block.isDone(item, today)

    val message = when {
        block == null -> "This list was deleted."
        !block.isActive -> "This list is paused."
        blockItems.isEmpty() -> "No tasks yet."
        else -> null
    }

    Column(
        modifier = GlanceModifier
            .fillMaxSize()
            .background(DarkGrey)
            .clickable(actionStartActivity<MainActivity>())
    ) {
        WidgetHeader(
            block = block,
            counter = if (message == null) {
                "${blockItems.count { isDone(it) }}/${blockItems.size}"
            } else {
                ""
            }
        )

        if (message != null) {
            Text(
                text = message,
                style = TextStyle(color = ColorProvider(SoftGrey)),
                modifier = GlanceModifier.padding(horizontal = 16.dp)
            )
        } else {
            val sortedItems = blockItems.sortedBy { isDone(it) }
            LazyColumn(modifier = GlanceModifier.fillMaxWidth().defaultWeight()) {
                items(sortedItems, itemId = { it.id.toLong() }) { item ->
                    WidgetItemRow(
                        item = item,
                        isDone = isDone(item),
                        showLine = item != sortedItems.last()
                    )
                }
            }
        }
    }
}

@Composable
fun WidgetHeader(block: Block?, counter: String) {
    Row(
        verticalAlignment = Alignment.CenterVertically,
        modifier = GlanceModifier
            .fillMaxWidth()
            .padding(start = 16.dp, top = 4.dp, end = 8.dp, bottom = 4.dp)
            .clickable(actionStartActivity<MainActivity>())
    ) {
        Text(
            text = block?.title ?: LocalContext.current.getString(R.string.app_name),
            maxLines = 1,
            style = TextStyle(
                color = ColorProvider(BrightGrey),
                fontSize = 16.sp,
                fontWeight = FontWeight.Medium
            ),
            modifier = GlanceModifier.defaultWeight().padding(vertical = 12.dp)
        )
        Text(
            text = counter,
            style = TextStyle(color = ColorProvider(SoftGrey), fontSize = 13.sp),
            modifier = GlanceModifier.padding(horizontal = 4.dp)
        )
        if (block != null) {
            val blockId = actionParametersOf(BLOCK_ID to block.id)
            if (block.isActive) {
                HeaderIcon(
                    icon = R.drawable.ic_add,
                    description = "Add task",
                    onClick = actionStartActivity<AddItemActivity>(blockId)
                )
            }
            HeaderIcon(
                icon = R.drawable.ic_settings,
                description = "Settings",
                onClick = actionStartActivity<WidgetSettingsActivity>(blockId)
            )
        }
    }
}

@Composable
fun HeaderIcon(@DrawableRes icon: Int, description: String, onClick: Action) {
    Image(
        provider = ImageProvider(icon),
        contentDescription = description,
        colorFilter = ColorFilter.tint(ColorProvider(SoftGrey)),
        // The icon is 18dp. The padding around it can be tapped too.
        modifier = GlanceModifier
            .size(width = 34.dp, height = 48.dp)
            .padding(horizontal = 8.dp, vertical = 15.dp)
            .clickable(onClick)
    )
}

@Composable
fun WidgetItemRow(item: Item, isDone: Boolean, showLine: Boolean) {
    val textColor = if (isDone) DimGrey else BrightGrey
    val toggle = actionRunCallback<ToggleItemAction>(
        actionParametersOf(ITEM_ID to item.id, NEW_IS_DONE to !isDone)
    )

    Column(
        modifier = GlanceModifier
            .fillMaxWidth()
            .padding(horizontal = 12.dp)
            .clickable(actionStartActivity<MainActivity>())
    ) {
        Row(
            modifier = GlanceModifier
                .padding(top = 6.dp, end = 48.dp, bottom = 6.dp)
                .clickable(toggle)
        ) {
            CheckBox(
                checked = isDone,
                onCheckedChange = toggle,
                text = item.text,
                style = TextStyle(color = ColorProvider(textColor)),
                colors = CheckboxDefaults.colors(
                    checkedColor = ColorProvider(BrightGrey),
                    uncheckedColor = ColorProvider(SoftGrey)
                ),
                maxLines = 2
            )
        }
        if (showLine) {
            Spacer(modifier = GlanceModifier.fillMaxWidth().height(1.dp).background(MediumGrey))
        }
    }
}
