package com.airadar.widget

import android.annotation.SuppressLint
import android.content.Context
import android.content.SharedPreferences

object RadarPrefs {
    private const val PREFS_NAME = "ai_radar_widget_prefs"
    private const val KEY_FEED_URL = "feed_url"
    private const val KEY_CACHED_JSON = "cached_json"
    private const val KEY_SELECTED_TAB = "selected_tab"
    private const val KEY_LAST_SYNC_STATUS = "last_sync_status"

    const val DEFAULT_FEED_URL =
        "https://<USERNAME>.github.io/ai-radar-widget/ai-events.json"

    private fun prefs(context: Context): SharedPreferences {
        return context.applicationContext.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
    }

    fun getFeedUrl(context: Context): String {
        return prefs(context).getString(KEY_FEED_URL, DEFAULT_FEED_URL) ?: DEFAULT_FEED_URL
    }

    @SuppressLint("ApplySharedPref")
    fun setFeedUrl(context: Context, url: String) {
        prefs(context).edit().putString(KEY_FEED_URL, url.trim()).commit()
    }

    fun getCachedJson(context: Context): String {
        return prefs(context).getString(KEY_CACHED_JSON, "") ?: ""
    }

    @SuppressLint("ApplySharedPref")
    fun setCachedJson(context: Context, json: String) {
        prefs(context).edit().putString(KEY_CACHED_JSON, json).commit()
    }

    fun getSelectedTab(context: Context): String {
        return prefs(context).getString(KEY_SELECTED_TAB, RadarFeed.TAB_THIS_WEEK)
            ?: RadarFeed.TAB_THIS_WEEK
    }

    @SuppressLint("ApplySharedPref")
    fun setSelectedTab(context: Context, tabId: String) {
        prefs(context).edit().putString(KEY_SELECTED_TAB, tabId).commit()
    }

    fun getLastSyncStatus(context: Context): String {
        return prefs(context).getString(KEY_LAST_SYNC_STATUS, "") ?: ""
    }

    @SuppressLint("ApplySharedPref")
    fun setLastSyncStatus(context: Context, status: String) {
        prefs(context).edit().putString(KEY_LAST_SYNC_STATUS, status).commit()
    }
}
