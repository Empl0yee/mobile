package com.example.dorm.work

import android.content.Context
import androidx.work.*
import com.example.dorm.data.booking.BookingRepository
import kotlinx.coroutines.CancellationException
import java.util.concurrent.TimeUnit

class SyncWorker(ctx: Context, params: WorkerParameters) : CoroutineWorker(ctx, params) {
    override suspend fun doWork(): Result = try {
        if (BookingRepository(applicationContext).syncPending()) Result.success() else Result.retry()
    } catch (e: CancellationException) {
        throw e
    } catch (_: Exception) {
        Result.retry()
    }
}

object SyncScheduler {
    fun enqueue(ctx: Context) {
        val req = OneTimeWorkRequestBuilder<SyncWorker>()
            .setConstraints(Constraints.Builder().setRequiredNetworkType(NetworkType.CONNECTED).build())
            .setBackoffCriteria(BackoffPolicy.LINEAR, 15, TimeUnit.SECONDS).build()
        WorkManager.getInstance(ctx).enqueueUniqueWork(
            "dorm_sync_bookings",
            ExistingWorkPolicy.KEEP,
            req
        )
    }
}
