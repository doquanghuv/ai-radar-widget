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

        if (RadarPrefs.getCachedJson(context).isBlank()) {
            RadarSyncWorker.enqueueOneTimeSync(context)
        }
    }

    override fun onReceive(context: Context, intent: Intent) {
        super.onReceive(context, intent)
        when (intent.action) {
            ACTION_REFRESH -> {
                RadarSyncWorker.enqueueOneTimeSync(context)
                refreshAllWidgets(context)
            }

            ACTION_SELECT_TAB -> {
                val tabId = intent.getStringExtra(EXTRA_TAB_ID) ?: RadarFeed.TAB_THIS_WEEK
                RadarPrefs.setSelectedTab(context, tabId)
                refreshAllWidgets(context)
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

    companion object {
        const val ACTION_REFRESH = "com.airadar.widget.ACTION_REFRESH"
        const val ACTION_SELECT_TAB = "com.airadar.widget.ACTION_SELECT_TAB"
        const val ACTION_OPEN_URL = "com.airadar.widget.ACTION_OPEN_URL"
        const val EXTRA_TAB_ID = "extra_tab_id"
        const val EXTRA_URL = "extra_url"

        fun refreshAllWidgets(context: Context) {
            val appWidgetManager = AppWidgetManager.getInstance(context)
            val component = ComponentName(context, AiRadarWidgetProvider::class.java)
            val ids = appWidgetManager.getAppWidgetIds(component)
            if (ids.isEmpty()) return

            for (id in ids) {
                updateAppWidget(context, appWidgetManager, id)
            }
            @Suppress("DEPRECATION")
            appWidgetManager.notifyAppWidgetViewDataChanged(ids, R.id.widget_list)
        }

        private fun updateAppWidget(
            context: Context,
            appWidgetManager: AppWidgetManager,
            appWidgetId: Int
        ) {
            val views = RemoteViews(context.packageName, R.layout.widget_ai_radar)
            val feed = RadarFeed.fromJson(RadarPrefs.getCachedJson(context))
            val selectedTab = RadarPrefs.getSelectedTab(context)

            val updatedText = if (feed != null && feed.updatedAt.isNotBlank()) {
                feed.updatedAt
            } else {
                "Chưa đồng bộ"
            }
            views.setTextViewText(R.id.widget_updated_at, updatedText)

            val activeWeek = feed?.getWeekById(selectedTab)
            val weekLabel = activeWeek?.label?.takeIf { it.isNotBlank() } ?: when (selectedTab) {
                RadarFeed.TAB_UPCOMING -> "Các tuần tới"
                RadarFeed.TAB_LAST_WEEK -> "Tuần trước"
                else -> "Tuần này"
            }
            views.setTextViewText(R.id.widget_week_label, weekLabel)

            // Style active/inactive tab buttons
            bindTabButton(
                context,
                views,
                R.id.tab_this_week,
                RadarFeed.TAB_THIS_WEEK,
                selectedTab == RadarFeed.TAB_THIS_WEEK,
                101
            )
            bindTabButton(
                context,
                views,
                R.id.tab_upcoming,
                RadarFeed.TAB_UPCOMING,
                selectedTab == RadarFeed.TAB_UPCOMING,
                102
            )
            bindTabButton(
                context,
                views,
                R.id.tab_last_week,
                RadarFeed.TAB_LAST_WEEK,
                selectedTab == RadarFeed.TAB_LAST_WEEK,
                103
            )

            // Header title opens MainActivity for quick configuration
            val configIntent = Intent(context, MainActivity::class.java).apply {
                addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            }
            val configPendingIntent = PendingIntent.getActivity(
                context,
                200,
                configIntent,
                PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
            )
            views.setOnClickPendingIntent(R.id.widget_title, configPendingIntent)

            // Manual refresh button (FLAG_IMMUTABLE)
            val refreshIntent = Intent(context, AiRadarWidgetProvider::class.java).apply {
                action = ACTION_REFRESH
            }
            val refreshPendingIntent = PendingIntent.getBroadcast(
                context,
                201,
                refreshIntent,
                PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
            )
            views.setOnClickPendingIntent(R.id.btn_refresh, refreshPendingIntent)

            // ListView adapter
            val serviceIntent = Intent(context, AiRadarRemoteViewsService::class.java).apply {
                putExtra(AppWidgetManager.EXTRA_APPWIDGET_ID, appWidgetId)
                data = Uri.parse(toUri(Intent.URI_INTENT_SCHEME))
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
                300 + appWidgetId,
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
            tabId: String,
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
                action = ACTION_SELECT_TAB
                putExtra(EXTRA_TAB_ID, tabId)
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
