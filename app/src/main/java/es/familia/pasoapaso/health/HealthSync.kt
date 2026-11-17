package es.familia.pasoapaso.health

import android.content.Context
import androidx.health.connect.client.HealthConnectClient
import androidx.health.connect.client.permission.HealthPermission
import androidx.health.connect.client.records.StepsRecord
import androidx.health.connect.client.request.AggregateRequest
import androidx.health.connect.client.time.TimeRangeFilter
import es.familia.pasoapaso.data.Repo
import java.time.Instant
import java.time.LocalDate
import java.time.ZoneId

/** Lee los pasos de Health Connect (donde Samsung Health los comparte). */
object HealthSync {
    const val PROVIDER = "com.google.android.apps.healthdata"
    val READ_STEPS: String = HealthPermission.getReadPermission(StepsRecord::class)
    const val BACKGROUND = "android.permission.health.READ_HEALTH_DATA_IN_BACKGROUND"
    val PERMISSIONS: Set<String> = setOf(READ_STEPS, BACKGROUND)

    fun sdkStatus(ctx: Context): Int = try {
        HealthConnectClient.getSdkStatus(ctx, PROVIDER)
    } catch (e: Exception) {
        HealthConnectClient.SDK_UNAVAILABLE
    }

    fun available(ctx: Context): Boolean = sdkStatus(ctx) == HealthConnectClient.SDK_AVAILABLE

    fun needsUpdate(ctx: Context): Boolean =
        sdkStatus(ctx) == HealthConnectClient.SDK_UNAVAILABLE_PROVIDER_UPDATE_REQUIRED

    suspend fun hasPermission(ctx: Context): Boolean {
        if (!available(ctx)) return false
        return try {
            HealthConnectClient.getOrCreate(ctx).permissionController.getGrantedPermissions().contains(READ_STEPS)
        } catch (e: Exception) {
            false
        }
    }

    suspend fun stepsFor(ctx: Context, date: LocalDate): Long? {
        return try {
            val client = HealthConnectClient.getOrCreate(ctx)
            val zone = ZoneId.systemDefault()
            val start = date.atStartOfDay(zone).toInstant()
            var end = date.plusDays(1).atStartOfDay(zone).toInstant()
            val now = Instant.now()
            if (end.isAfter(now)) end = now
            if (!end.isAfter(start)) return 0L
            val resp = client.aggregate(
                AggregateRequest(
                    metrics = setOf(StepsRecord.COUNT_TOTAL),
                    timeRangeFilter = TimeRangeFilter.between(start, end)
                )
            )
            resp[StepsRecord.COUNT_TOTAL] ?: 0L
        } catch (e: Exception) {
            null
        }
    }

    /** Actualiza hoy y ayer. Devuelve true si se pudo leer de Health Connect. */
    suspend fun sync(ctx: Context): Boolean {
        val s0 = Repo.state
        if (!s0.setupDone || !available(ctx)) return false
        val today = LocalDate.now()
        var ok = false
        for (d in listOf(today.minusDays(1), today)) {
            if (d.isBefore(Repo.state.startDate)) continue
            val key = d.toString()
            if (Repo.state.manual.contains(key)) continue
            val n = stepsFor(ctx, d) ?: continue
            ok = true
            val v = n.coerceAtMost(200_000L).toInt()
            if (Repo.state.days[key] != v) Repo.update { days[key] = v }
        }
        if (ok) Repo.update { lastSync = System.currentTimeMillis() }
        return ok
    }
}
