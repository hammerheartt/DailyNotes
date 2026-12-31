package com.example.dailynotes.ui

import android.os.SystemClock
import android.view.InputDevice
import android.view.MotionEvent
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.padding
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import androidx.test.core.app.ActivityScenario
import androidx.test.platform.app.InstrumentationRegistry
import com.example.dailynotes.data.Block
import com.example.dailynotes.data.Item
import com.example.dailynotes.ui.theme.DailyNotesTheme
import org.junit.Assert.assertEquals
import org.junit.Test
import java.time.LocalDate

/**
 * Real touches in real time. ScreensTest has a fake clock, and there the timing of the frames
 * is too perfect to find mistakes in the scrolling.
 */
class DragTest {
    private var items by mutableStateOf(
        (1..30).map {
            val more = if (it % 3 == 0) " with a long text".repeat(5) else ""
            Item(id = it, blockId = 1, text = "Task $it$more")
        }
    )

    @Test
    fun taskGoesToTheEndOfALongListAndBack() {
        ActivityScenario.launch(ComponentActivity::class.java).use { scenario ->
            var top = 0f
            var bottom = 0f
            var dp = 0f
            scenario.onActivity { activity ->
                dp = activity.resources.displayMetrics.density
                top = 100 * dp
                bottom = activity.window.decorView.height - 100 * dp
                activity.setContent {
                    DailyNotesTheme {
                        Box(modifier = Modifier.padding(vertical = 100.dp)) {
                            TaskList(
                                block = Block(id = 1, title = "Long"),
                                blockItems = items,
                                today = LocalDate.of(2026, 3, 1),
                                onDoneChange = { _, _ -> },
                                onEdit = {},
                                onDelete = {},
                                onNewOrder = { ids -> items = items.sortedBy { ids.indexOf(it.id) } }
                            )
                        }
                    }
                }
            }
            Thread.sleep(1000)

            // 32dp from the edge is the middle of the first or last row.
            drag(from = top + 32 * dp, to = bottom + 50 * dp)
            assertEquals((2..30).toList() + 1, items.map { it.id })

            drag(from = bottom - 32 * dp, to = top - 50 * dp)
            assertEquals((1..30).toList(), items.map { it.id })
        }
    }

    /** Holds, moves to the other side and stays there while the list scrolls. */
    private fun drag(from: Float, to: Float) {
        val start = SystemClock.uptimeMillis()

        fun touch(action: Int, y: Float) {
            val event = MotionEvent.obtain(start, SystemClock.uptimeMillis(), action, 400f, y, 0)
            event.source = InputDevice.SOURCE_TOUCHSCREEN
            InstrumentationRegistry.getInstrumentation().uiAutomation.injectInputEvent(event, true)
            event.recycle()
        }

        touch(MotionEvent.ACTION_DOWN, from)
        Thread.sleep(700)
        for (step in 1..20) touch(MotionEvent.ACTION_MOVE, from + (to - from) * step / 20)
        // A real finger never stands completely still.
        while (SystemClock.uptimeMillis() < start + 5000) {
            touch(MotionEvent.ACTION_MOVE, to + SystemClock.uptimeMillis() % 3)
        }
        touch(MotionEvent.ACTION_UP, to)
        Thread.sleep(300)
    }
}
