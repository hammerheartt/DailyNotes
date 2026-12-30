package com.example.dailynotes

import android.content.Context
import androidx.work.CoroutineWorker
import androidx.work.ExistingWorkPolicy
import androidx.work.OneTimeWorkRequestBuilder
import androidx.work.WorkManager
import androidx.work.WorkerParameters
import com.example.dailynotes.widget.redrawWidgets
import java.time.Duration
import java.time.ZonedDateTime

private const val MIDNIGHT_WORK = "midnightWork"

/**
 * Redraws the widgets after midnight, so yesterday's ticks disappear.
 * Don't rename or move this class: Android remembers the booked job by the full class name.
 */
class MidnightWorker(context: Context, params: WorkerParameters) :
    CoroutineWorker(context, params) {

    override suspend fun doWork(): Result {
        // A clock change starts this job even without widgets. Then don't book the next night.
        if (!hasWidgets(applicationContext)) return Result.success()

        redrawWidgets(applicationContext)
        // This job is still running, so the next one has to wait in line behind it.
        scheduleMidnightWork(applicationContext, ExistingWorkPolicy.APPEND_OR_REPLACE)
        return Result.success()
    }
}

/** Books the next redraw. By default it does nothing if one is already booked. */
fun scheduleMidnightWork(
    context: Context,
    ifAlreadyBooked: ExistingWorkPolicy = ExistingWorkPolicy.KEEP
) {
    val now = ZonedDateTime.now()
    // One minute after midnight, so it can never run while it is still yesterday.
    val nextRun = now.toLocalDate().plusDays(1).atTime(0, 1).atZone(now.zone)

    val request = OneTimeWorkRequestBuilder<MidnightWorker>()
        .setInitialDelay(Duration.between(now, nextRun))
        .build()
    WorkManager.getInstance(context).enqueueUniqueWork(MIDNIGHT_WORK, ifAlreadyBooked, request)
}

/** For when the clock changes: redraws now, and the job then books the next night at the right time. */
fun runMidnightWorkNow(context: Context) {
    WorkManager.getInstance(context).enqueueUniqueWork(
        MIDNIGHT_WORK,
        ExistingWorkPolicy.REPLACE,
        OneTimeWorkRequestBuilder<MidnightWorker>().build()
    )
}

fun cancelMidnightWork(context: Context) {
    WorkManager.getInstance(context).cancelUniqueWork(MIDNIGHT_WORK)
}
