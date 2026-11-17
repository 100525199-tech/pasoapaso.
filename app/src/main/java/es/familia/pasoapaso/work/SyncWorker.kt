package es.familia.pasoapaso.work

import android.content.Context
import androidx.work.CoroutineWorker
import androidx.work.ExistingPeriodicWorkPolicy
import androidx.work.PeriodicWorkRequestBuilder
import androidx.work.WorkManager
import androidx.work.WorkerParameters
import es.familia.pasoapaso.data.Repo
import es.familia.pasoapaso.health.HealthSync
import java.util.concurrent.TimeUnit

/** Cada ~30 minutos: lee pasos, lanza recordatorios y recoge los mensajes de la familia. */
class SyncWorker(ctx: Context, params: WorkerParameters) : CoroutineWorker(ctx, params) {
    override suspend fun doWork(): Result {
        return try {
            Repo.init(applicationContext)
            HealthSync.sync(applicationContext)
            Events.run(applicationContext)
            Result.success()
        } catch (e: Exception) {
            Result.success()
        }
    }

    companion object {
        fun schedule(ctx: Context) {
            val req = PeriodicWorkRequestBuilder<SyncWorker>(30, TimeUnit.MINUTES).build()
            WorkManager.getInstance(ctx).enqueueUniquePeriodicWork(
                "pasoapaso-sync", ExistingPeriodicWorkPolicy.KEEP, req
            )
        }
    }
}
