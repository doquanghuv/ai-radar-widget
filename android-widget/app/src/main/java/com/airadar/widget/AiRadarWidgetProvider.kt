package com.airadar.widget

import android.app.PendingIntent
import android.appwidget.AppWidgetManager
import android.appwidget.AppWidgetProvider
import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.net.Uri
import android.widget.RemoteViews
import androidx.core.content.ContextCompat

class AiRadarWidgetProvider : AppWidgetProvider() {

    override fun onEnabled(context: Context) {
        super.onEnabled(context)
        RadarSyncWorker.schedulePeriodicSync(context)
    }

    override fun onUpdate(
        context: Context,
        appWidgetManager: AppWidgetManager,
        appWidgetIds: IntArray
    ) {
        super.onUpdate(context, appWidgetManager, appWidgetIds)
        RadarSyncWorker.schedulePeriodicSync(context)

        for (appWidgetId in appWidgetIds) {
            updateAppWidget(context, appWidgetManager, appWidgetId)
        }
        @Suppress("DEPRECATION")
        appWidgetManager.notifyAppWidgetViewDataChanged(appWidgetIds, R.id.widget_list)

        if (RadarPrefs.getCachedJson(context).isBlank()) {
            RadarSyncWorker.enqueueOneTimeSync(context)
        }
    }

    override fun onReceive(context: Context, intent: Intent) {
        super.onReceive(context, intent)
        when (intent.action) {
            ACTION_TAB_THIS_WEEK -> handleTabSwitch(context, RadarFeed.TAB_THIS_WEEK)
            ACTION_TAB_UPCOMING -> handleTabSwitch(context, RadarFeed.TAB_UPCOMING)
            ACTION_TAB_LAST_WEEK -> handleTabSwitch(context, RadarFeed.TAB_LAST_WEEK)

            ACTION_REFRESH -> {
                refreshAllWidgets(context, statusOverride = "Đang cập nhật...")
                RadarSyncWorker.enqueueOneTimeSync(context)
            }

            ACTION_OPEN_URL -> {
                val url = intent.getStringExtra(EXTRA_URL)?.trim().orEmpty()
                if (url.startsWith("http://") || url.startsWith("https://")) {
                    val browserIntent = Intent(Intent.ACTION_VIEW, Uri.parse(url)).apply {
                        addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                    }
                    try {
                        context.startActivity(browserIntent)
                    } catch (_: Exception) {
                        // Ignore if no browser is available
                    }
                }
            }
        }
    }

    private fun handleTabSwitch(context: Context, tabId: String) {
        RadarPrefs.setSelectedTab(context, tabId)
        refreshAllWidgets(context)
    }

    companion object {
        const val ACTION_TAB_THIS_WEEK = "com.airadar.widget.ACTION_TAB_THIS_WEEK"
        const val ACTION_TAB_UPCOMING = "com.airadar.widget.ACTION_TAB_UPCOMING"
        const val ACTION_TAB_LAST_WEEK = "com.airadar.widget.ACTION_TAB_LAST_WEEK"
        const val ACTION_REFRESH = "com.airadar.widget.ACTION_REFRESH"
        const val ACTION_OPEN_URL = "com.airadar.widget.ACTION_OPEN_URL"
        const val EXTRA_URL = "extra_url"

        private const val REQ_TAB_THIS_WEEK = 101
        private const val REQ_TAB_UPCOMING = 102
        private const val REQ_TAB_LAST_WEEK = 103
        private const val REQ_REFRESH = 104
        private const val REQ_OPEN_CONFIG = 200
        private const val REQ_ITEM_TEMPLATE_BASE = 300

        fun refreshAllWidgets(context: Context, statusOverride: String? = null) {
            val appWidgetManager = AppWidgetManager.getInstance(context)
            val component = ComponentName(context, AiRadarWidgetProvider::class.java)
            val ids = appWidgetManager.getAppWidgetIds(component)
            if (ids.isEmpty()) return

            for (id in ids) {
                updateAppWidget(context, appWidgetManager, id, statusOverride)
            }
            @Suppress("DEPRECATION")
            appWidgetManager.notifyAppWidgetViewDataChanged(ids, R.id.widget_list)
        }

        private fun updateAppWidget(
            context: Context,
            appWidgetManager: AppWidgetManager,
            appWidgetId: Int,
            statusOverride: String? = null
        ) {
            val views = RemoteViews(context.packageName, R.layout.widget_ai_radar)
            val feed = RadarFeed.fromJson(RadarPrefs.getCachedJson(context))
            val selectedTab = RadarPrefs.getSelectedTab(context)

            val updatedText = when {
                !statusOverride.isNullOrBlank() -> statusOverride
                feed != null && feed.updatedAt.isNotBlank() -> feed.updatedAt
                else -> "Chưa đồng bộ"
            }
            views.setTextViewText(R.id.widget_updated_at, updatedText)

            val activeWeek = feed?.getWeekById(selectedTab)
            val weekLabel = activeWeek?.label?.takeIf { it.isNotBlank() } ?: when (selectedTab) {
                RadarFeed.TAB_UPCOMING -> "Các tuần tới"
                RadarFeed.TAB_LAST_WEEK -> "Tuần trước"
                else -> "Tuần này"
            }
            views.setTextViewText(R.id.widget_week_label, weekLabel)

            // Explicit PendingIntents with distinct actions and requestCodes for all 3 tabs
            bindTabButton(
                context = context,
                views = views,
                viewId = R.id.tab_this_week,
                action = ACTION_TAB_THIS_WEEK,
                isSelected = selectedTab == RadarFeed.TAB_THIS_WEEK,
                requestCode = REQ_TAB_THIS_WEEK
            )
            bindTabButton(
                context = context,
                views = views,
                viewId = R.id.tab_upcoming,
                action = ACTION_TAB_UPCOMING,
                isSelected = selectedTab == RadarFeed.TAB_UPCOMING,
                requestCode = REQ_TAB_UPCOMING
            )
            bindTabButton(
                context = context,
                views = views,
                viewId = R.id.tab_last_week,
                action = ACTION_TAB_LAST_WEEK,
                isSelected = selectedTab == RadarFeed.TAB_LAST_WEEK,
                requestCode = REQ_TAB_LAST_WEEK
            )

            // Header title opens MainActivity for quick configuration
            val configIntent = Intent(context, MainActivity::class.java).apply {
                addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            }
            val configPendingIntent = PendingIntent.getActivity(
                context,
                REQ_OPEN_CONFIG,
                configIntent,
                PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
            )
            views.setOnClickPendingIntent(R.id.widget_title, configPendingIntent)

            // Explicit PendingIntent for manual Refresh button (requestCode 104)
            val refreshIntent = Intent(context, AiRadarWidgetProvider::class.java).apply {
                action = ACTION_REFRESH
            }
            val refreshPendingIntent = PendingIntent.getBroadcast(
                context,
                REQ_REFRESH,
                refreshIntent,
                PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
            )
            views.setOnClickPendingIntent(R.id.btn_refresh, refreshPendingIntent)

            // ListView adapter
            val serviceIntent = Intent(context, AiRadarRemoteViewsService::class.java).apply {
                putExtra(AppWidgetManager.EXTRA_APPWIDGET_ID, appWidgetId)
                data = Uri.parse("airadar://widget/$appWidgetId")
            }
            @Suppress("DEPRECATION")
            views.setRemoteAdapter(R.id.widget_list, serviceIntent)
            views.setEmptyView(R.id.widget_list, R.id.widget_empty)

            // Explicit template PendingIntent with FLAG_MUTABLE (required on Android 12+ for fillInIntent)
            val openUrlTemplate = Intent(context, AiRadarWidgetProvider::class.java).apply {
                action = ACTION_OPEN_URL
            }
            val openUrlPendingIntent = PendingIntent.getBroadcast(
                context,
                REQ_ITEM_TEMPLATE_BASE + appWidgetId,
                openUrlTemplate,
                PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_MUTABLE
            )
            views.setPendingIntentTemplate(R.id.widget_list, openUrlPendingIntent)

            appWidgetManager.updateAppWidget(appWidgetId, views)
        }

        private fun bindTabButton(
            context: Context,
            views: RemoteViews,
            viewId: Int,
            action: String,
            isSelected: Boolean,
            requestCode: Int
        ) {
            val bgRes = if (isSelected) R.drawable.tab_active_bg else R.drawable.tab_inactive_bg
            val textColor = ContextCompat.getColor(
                context,
                if (isSelected) R.color.text_primary else R.color.text_secondary
            )
            views.setInt(viewId, "setBackgroundResource", bgRes)
            views.setTextColor(viewId, textColor)

            val tabIntent = Intent(context, AiRadarWidgetProvider::class.java).apply {
                this.action = action
            }
            val tabPendingIntent = PendingIntent.getBroadcast(
                context,
                requestCode,
                tabIntent,
                PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
            )
            views.setOnClickPendingIntent(viewId, tabPendingIntent)
        }
    }
}
