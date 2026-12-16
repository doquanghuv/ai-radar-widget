package com.airadar.widget

import android.app.NotificationChannel
import android.app.NotificationManager
import android.content.Context
import android.os.Build
import androidx.core.app.NotificationCompat
import androidx.work.Constraints
import androidx.work.ExistingPeriodicWorkPolicy
import androidx.work.ExistingWorkPolicy
import androidx.work.ForegroundInfo
import androidx.work.NetworkType
import androidx.work.OneTimeWorkRequest
import androidx.work.OneTimeWorkRequestBuilder
import androidx.work.OutOfQuotaPolicy
import androidx.work.PeriodicWorkRequestBuilder
import androidx.work.WorkManager
import androidx.work.Worker
import androidx.work.WorkerParameters
import java.io.BufferedReader
import java.io.InputStreamReader
import java.net.HttpURLConnection
import java.net.URL
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import java.util.concurrent.TimeUnit

class RadarSyncWorker(
    appContext: Context,
    workerParams: WorkerParameters
) : Worker(appContext, workerParams) {

    override fun getForegroundInfo(): ForegroundInfo {
        val channelId = "ai_radar_sync_channel"
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            val nm = applicationContext.getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
            val channel = NotificationChannel(
                channelId,
                "AI Radar Sync",
                NotificationManager.IMPORTANCE_LOW
            )
            nm.createNotificationChannel(channel)
        }

        val notification = NotificationCompat.Builder(applicationContext, channelId)
            .setSmallIcon(R.drawable.ic_refresh)
            .setContentTitle("AI Radar")
            .setContentText("Đang đồng bộ tin tức AI...")
            .setOngoing(true)
            .setSilent(true)
            .build()

        return ForegroundInfo(SYNC_NOTIFICATION_ID, notification)
    }

    override fun doWork(): Result {
        val urlStr = RadarPrefs.getFeedUrl(applicationContext).trim()
        val nowLabel = SimpleDateFormat("dd/MM HH:mm", Locale.getDefault()).format(Date())

        if (urlStr.isEmpty() || urlStr.contains("<USERNAME>") ||
            (!urlStr.startsWith("http://") && !urlStr.startsWith("https://"))
        ) {
            RadarPrefs.setLastSyncStatus(
                applicationContext,
                "[$nowLabel] URL chưa hợp lệ. Hãy thay <USERNAME> bằng tên GitHub của bạn."
            )
            AiRadarWidgetProvider.refreshAllWidgets(applicationContext)
            return Result.failure()
        }

        var conn: HttpURLConnection? = null
        return try {
            val url = URL(urlStr)
            conn = (url.openConnection() as HttpURLConnection).apply {
                requestMethod = "GET"
                connectTimeout = 15_000
                readTimeout = 15_000
                useCaches = false
                setRequestProperty("Accept", "application/json")
                setRequestProperty("User-Agent", "AiRadarWidget-Android/1.0")
            }

            val code = conn.responseCode
            if (code !in 200..299) {
                RadarPrefs.setLastSyncStatus(
                    applicationContext,
                    "[$nowLabel] Lỗi HTTP $code khi tải dữ liệu."
                )
                AiRadarWidgetProvider.refreshAllWidgets(applicationContext)
                return Result.retry()
            }

            val body = BufferedReader(InputStreamReader(conn.inputStream, Charsets.UTF_8)).use {
                it.readText()
            }

            val parsed = RadarFeed.fromJson(body)
            if (parsed == null) {
                RadarPrefs.setLastSyncStatus(
                    applicationContext,
                    "[$nowLabel] Dữ liệu JSON không đúng định dạng."
                )
                AiRadarWidgetProvider.refreshAllWidgets(applicationContext)
                return Result.failure()
            }

            RadarPrefs.setCachedJson(applicationContext, body)
            RadarPrefs.setLastSyncStatus(
                applicationContext,
                "[$nowLabel] Thành công (${parsed.totalItemCount()} mục • Feed: ${parsed.updatedAt})"
            )
            AiRadarWidgetProvider.refreshAllWidgets(applicationContext)
            Result.success()
        } catch (e: Exception) {
            RadarPrefs.setLastSyncStatus(
                applicationContext,
                "[$nowLabel] Lỗi mạng: ${e.localizedMessage ?: "Không thể kết nối"}"
            )
            AiRadarWidgetProvider.refreshAllWidgets(applicationContext)
            Result.retry()
        } finally {
            conn?.disconnect()
        }
    }

    companion object {
        private const val PERIODIC_WORK_NAME = "ai_radar_periodic_sync"
        private const val ONE_TIME_WORK_NAME = "ai_radar_manual_sync"
        private const val SYNC_NOTIFICATION_ID = 1001

        fun schedulePeriodicSync(context: Context) {
            val constraints = Constraints.Builder()
                .setRequiredNetworkType(NetworkType.CONNECTED)
                .build()

            val request = PeriodicWorkRequestBuilder<RadarSyncWorker>(12, TimeUnit.HOURS)
                .setConstraints(constraints)
                .build()

            WorkManager.getInstance(context.applicationContext).enqueueUniquePeriodicWork(
                PERIODIC_WORK_NAME,
                ExistingPeriodicWorkPolicy.KEEP,
                request
            )
        }

        fun enqueueOneTimeSync(context: Context): OneTimeWorkRequest {
            val constraints = Constraints.Builder()
                .setRequiredNetworkType(NetworkType.CONNECTED)
                .build()

            val request = OneTimeWorkRequestBuilder<RadarSyncWorker>()
                .setConstraints(constraints)
                .setExpedited(OutOfQuotaPolicy.RUN_AS_NON_EXPEDITED_WORK_REQUEST)
                .build()

            WorkManager.getInstance(context.applicationContext).enqueueUniqueWork(
                ONE_TIME_WORK_NAME,
                ExistingWorkPolicy.REPLACE,
                request
            )
            return request
        }
    }
}
