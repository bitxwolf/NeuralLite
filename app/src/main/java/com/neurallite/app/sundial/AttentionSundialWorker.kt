package com.neurallite.app.sundial

import android.content.Context
import androidx.work.CoroutineWorker
import androidx.work.WorkerParameters

/**
 * Periodic background worker that keeps the Attention Sundial launcher icon
 * synchronized with the current local time-of-day phase.
 */
class AttentionSundialWorker(
    appContext: Context,
    params: WorkerParameters,
) : CoroutineWorker(appContext, params) {

    override suspend fun doWork(): Result {
        AttentionSundialManager.syncIconIfBackgrounded(applicationContext)
        return Result.success()
    }
}
