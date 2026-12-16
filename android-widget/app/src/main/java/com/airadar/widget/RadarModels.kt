package com.airadar.widget

import org.json.JSONObject

data class RadarItem(
    val date: String,
    val title: String,
    val tag: String,
    val source: String,
    val url: String
)

data class RadarWeek(
    val id: String,
    val label: String,
    val items: List<RadarItem>
)

data class RadarFeed(
    val updatedAt: String,
    val timezone: String,
    val weeks: List<RadarWeek>
) {
    fun getWeekById(weekId: String): RadarWeek? {
        return weeks.firstOrNull { it.id == weekId } ?: weeks.firstOrNull()
    }

    fun totalItemCount(): Int = weeks.sumOf { it.items.size }

    companion object {
        const val TAB_THIS_WEEK = "this_week"
        const val TAB_UPCOMING = "upcoming"
        const val TAB_LAST_WEEK = "last_week"

        fun fromJson(raw: String): RadarFeed? {
            if (raw.isBlank()) return null
            return try {
                val root = JSONObject(raw)
                val updatedAt = root.optString("updatedAt", "")
                val timezone = root.optString("timezone", "Asia/Ho_Chi_Minh")
                val weeksArr = root.optJSONArray("weeks") ?: return null

                val weeks = mutableListOf<RadarWeek>()
                for (i in 0 until weeksArr.length()) {
                    val wObj = weeksArr.optJSONObject(i) ?: continue
                    val id = wObj.optString("id", "")
                    val label = wObj.optString("label", "")
                    val itemsArr = wObj.optJSONArray("items")
                    val items = mutableListOf<RadarItem>()
                    if (itemsArr != null) {
                        for (j in 0 until itemsArr.length()) {
                            val itemObj = itemsArr.optJSONObject(j) ?: continue
                            val title = itemObj.optString("title", "").trim()
                            if (title.isEmpty()) continue
                            items.add(
                                RadarItem(
                                    date = itemObj.optString("date", "--/--"),
                                    title = title,
                                    tag = itemObj.optString("tag", "news").lowercase(),
                                    source = itemObj.optString("source", ""),
                                    url = itemObj.optString("url", "")
                                )
                            )
                        }
                    }
                    weeks.add(RadarWeek(id = id, label = label, items = items))
                }
                RadarFeed(updatedAt = updatedAt, timezone = timezone, weeks = weeks)
            } catch (_: Exception) {
                null
            }
        }
    }
}
