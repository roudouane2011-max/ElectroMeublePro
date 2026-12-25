package com.electrofurniture.mobile.data.sync

import android.content.Context
import android.util.Log
import androidx.work.CoroutineWorker
import androidx.work.WorkerParameters

class SyncWorker(
    appContext: Context,
    workerParams: WorkerParameters
) : CoroutineWorker(appContext, workerParams) {

    override suspend fun doWork(): Result {
        val syncEngine = SyncEngine(applicationContext)
        return try {
            val syncResult = syncEngine.performFullSync()
            if (syncResult.isSuccess) {
                Log.d("SyncWorker", "Background sync completed successfully: ${syncResult.getOrNull()}")
                Result.success()
            } else {
                Log.w("SyncWorker", "Background sync failed: ${syncResult.exceptionOrNull()?.message}")
                Result.retry()
            }
        } catch (e: Exception) {
            Log.e("SyncWorker", "Exception in background sync worker", e)
            Result.retry()
        }
    }
}
