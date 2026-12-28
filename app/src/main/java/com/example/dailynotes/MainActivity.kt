package com.example.dailynotes

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Checkbox
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.tooling.preview.Preview
import com.example.dailynotes.ui.theme.DailyNotesTheme
import java.time.LocalDate

data class DailyTask(val id: Int, val title: String, val lastDone: LocalDate?)

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContent {
            DailyNotesTheme {
                Scaffold(modifier = Modifier.fillMaxSize()) { innerPadding ->
                    DailyScreen(modifier = Modifier.padding(innerPadding))
                }
            }
        }
    }
}

@Composable
fun Greeting(name: String, modifier: Modifier = Modifier) {
    Text(
        text = "Hello $name!",
        modifier = modifier
    )
}

@Composable
fun DailyScreen(modifier: Modifier = Modifier) {
    var tasks by remember {
        mutableStateOf(
            listOf(
                DailyTask(id = 1, title = "Drink water", lastDone = LocalDate.now()),
                DailyTask(id = 2, title = "Touch grass", lastDone = null)
            )
        )
    }

    Column(modifier = modifier) {
        for (task in tasks) {
            TaskRow(
                title = task.title,
                done = task.lastDone == LocalDate.now(),
                onDoneChange = { isChecked ->
                    val newLastDone = if (isChecked) LocalDate.now() else null
                    tasks = tasks.map {
                        if (it.id == task.id) it.copy(lastDone = newLastDone) else it
                    }
                }
            )
        }
    }
}

@Composable
fun TaskRow(title: String, done: Boolean, onDoneChange: (Boolean) -> Unit) {
    Row(verticalAlignment = Alignment.CenterVertically) {
        Checkbox(
            checked = done,
            onCheckedChange = onDoneChange
        )
        Text(text = title)
    }
}

@Preview(showBackground = true)
@Composable
fun GreetingPreview() {
    DailyNotesTheme {
        Greeting("Android")
    }
}