package com.airadar.widget

import android.content.Context
import android.content.Intent
import android.os.Binder
import android.widget.RemoteViews
import android.widget.RemoteViewsService
import androidx.core.content.ContextCompat

class AiRadarRemoteViewsService : RemoteViewsService() {
    override fun onGetViewFactory(intent: Intent): RemoteViewsFactory {
        return AiRadarRemoteViewsFactory(applicationContext)
    }
}

private class AiRadarRemoteViewsFactory(
    private val context: Context
) : RemoteViewsService.RemoteViewsFactory {

    private var items: List<RadarItem> = emptyList()

    override fun onCreate() {
        loadFromCache()
    }

    override fun onDataSetChanged() {
        loadFromCache()
    }

    override fun onDestroy() {
        items = emptyList()
    }

    override fun getCount(): Int = items.size

    override fun getViewAt(position: Int): RemoteViews {
        val views = RemoteViews(context.packageName, R.layout.widget_event_item)
        if (position !in items.indices) return views

        val item = items[position]
        views.setTextViewText(R.id.item_date, item.date)
        views.setTextViewText(R.id.item_title, item.title)
        views.setTextViewText(R.id.item_source, item.source)

        val (tagLabel, badgeBg, badgeColorRes) = when (item.tag) {
            "release" -> Triple("RELEASE", R.drawable.badge_release, R.color.tag_release_text)
            "tool" -> Triple("TOOL", R.drawable.badge_tool, R.color.tag_tool_text)
            "event" -> Triple("EVENT", R.drawable.badge_event, R.color.tag_event_text)
            else -> Triple("NEWS", R.drawable.badge_news, R.color.tag_news_text)
        }

        views.setTextViewText(R.id.item_tag, tagLabel)
        views.setInt(R.id.item_tag, "setBackgroundResource", badgeBg)
        views.setTextColor(R.id.item_tag, ContextCompat.getColor(context, badgeColorRes))

        val fillInIntent = Intent().apply {
            putExtra(AiRadarWidgetProvider.EXTRA_URL, item.url)
        }
        views.setOnClickFillInIntent(R.id.item_root, fillInIntent)

        return views
    }

    override fun getLoadingView(): RemoteViews? = null

    override fun getViewTypeCount(): Int = 1

    override fun getItemId(position: Int): Long = position.toLong()

    override fun hasStableIds(): Boolean = false

    private fun loadFromCache() {
        val token = Binder.clearCallingIdentity()
        try {
            val cached = RadarPrefs.getCachedJson(context)
            val feed = RadarFeed.fromJson(cached)
            val selectedTab = RadarPrefs.getSelectedTab(context)
            items = feed?.getWeekById(selectedTab)?.items ?: emptyList()
        } finally {
            Binder.restoreCallingIdentity(token)
        }
    }
}
