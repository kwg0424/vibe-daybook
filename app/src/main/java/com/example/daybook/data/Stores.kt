package com.example.daybook.data

import android.content.Context
import org.json.JSONArray
import org.json.JSONObject
import java.time.LocalDate

/** 설정 저장소. 설정 화면에서 바꾸는 즉시 [save] 로 쓴다. */
class SettingsStore(context: Context) {
    private val prefs = context.applicationContext.getSharedPreferences(PREFS, Context.MODE_PRIVATE)

    fun load(): DaySettings {
        val d = DaySettings()
        return DaySettings(
            noticeEnabled = prefs.getBoolean(KEY_NOTICE, d.noticeEnabled),
            dateStyle = enumOr(prefs.getString(KEY_STYLE, null), d.dateStyle),
            calendarEnabled = prefs.getBoolean(KEY_CALENDAR, d.calendarEnabled),
            widgetEnabled = prefs.getBoolean(KEY_WIDGET, d.widgetEnabled),
            widgetBackground = enumOr(prefs.getString(KEY_BG, null), d.widgetBackground),
            widgetAlpha = prefs.getInt(KEY_ALPHA, d.widgetAlpha).coerceIn(0, 100),
            widgetTextSp = prefs.getInt(KEY_TEXT, d.widgetTextSp).coerceIn(MIN_TEXT_SP, MAX_TEXT_SP),
            widgetLine = enumOr(prefs.getString(KEY_LINE, null), d.widgetLine),
            widgetIds = prefs.getString(KEY_IDS, "").orEmpty().split(",").mapNotNull { it.toLongOrNull() }.take(MAX_WIDGET_ITEMS),
            widgetClick = enumOr(prefs.getString(KEY_CLICK, null), d.widgetClick),
        )
    }

    /** 디스크까지 쓴 결과. false 면 저장 실패다. */
    fun save(s: DaySettings): Boolean = prefs.edit()
        .putBoolean(KEY_NOTICE, s.noticeEnabled)
        .putString(KEY_STYLE, s.dateStyle.name)
        .putBoolean(KEY_CALENDAR, s.calendarEnabled)
        .putBoolean(KEY_WIDGET, s.widgetEnabled)
        .putString(KEY_BG, s.widgetBackground.name)
        .putInt(KEY_ALPHA, s.widgetAlpha.coerceIn(0, 100))
        .putInt(KEY_TEXT, s.widgetTextSp.coerceIn(MIN_TEXT_SP, MAX_TEXT_SP))
        .putString(KEY_LINE, s.widgetLine.name)
        .putString(KEY_IDS, s.widgetIds.take(MAX_WIDGET_ITEMS).joinToString(","))
        .putString(KEY_CLICK, s.widgetClick.name)
        .commit()

    private inline fun <reified T : Enum<T>> enumOr(name: String?, default: T): T =
        runCatching { enumValueOf<T>(name.orEmpty()) }.getOrDefault(default)

    companion object {
        private const val PREFS = "day_settings"
        private const val KEY_NOTICE = "notice_enabled"
        private const val KEY_STYLE = "date_style"
        private const val KEY_CALENDAR = "calendar_enabled"
        private const val KEY_WIDGET = "widget_enabled"
        private const val KEY_BG = "widget_background"
        private const val KEY_ALPHA = "widget_alpha"
        private const val KEY_TEXT = "widget_text_sp"
        private const val KEY_LINE = "widget_line"
        private const val KEY_IDS = "widget_ids"
        private const val KEY_CLICK = "widget_click"
    }
}

/** 기념일 목록 저장소. 최근에 등록한 것이 맨 위에 온다. 항목이 적어서 JSON 한 덩어리로 둔다. */
class AnniversaryStore(context: Context) {
    private val prefs = context.applicationContext.getSharedPreferences(PREFS, Context.MODE_PRIVATE)

    fun load(): List<Anniversary> = runCatching {
        val array = JSONArray(prefs.getString(KEY_LIST, "[]"))
        (0 until array.length()).map { i ->
            val o = array.getJSONObject(i)
            Anniversary(
                id = o.getLong("id"),
                title = o.getString("title"),
                date = LocalDate.ofEpochDay(o.getLong("day")),
                startFromOne = o.optBoolean("one", true),
                // 위젯 제목이 생기기 전에 저장된 기념일은 지금까지 위젯에 나오던 제목을 그대로 쓴다.
                widgetTitle = if (o.has("wt")) o.getString("wt") else o.getString("title"),
                // 이전에 저장한 기념일은 모두 연동 상태로 이어받는다.
                calendarSync = o.optBoolean("cal", true),
            )
        }
    }.getOrDefault(emptyList())

    /** 같은 id 가 있으면 제자리에서 고치고, 없으면 맨 위에 추가한다. */
    fun save(item: Anniversary): Boolean {
        val current = load()
        val index = current.indexOfFirst { it.id == item.id }
        val next = if (index >= 0) current.toMutableList().also { it[index] = item } else listOf(item) + current
        return write(next)
    }

    fun delete(id: Long): Boolean = write(load().filterNot { it.id == id })

    fun newId(): Long = System.currentTimeMillis()

    private fun write(list: List<Anniversary>): Boolean {
        val array = JSONArray()
        list.forEach {
            array.put(
                JSONObject()
                    .put("id", it.id)
                    .put("title", it.title)
                    .put("day", it.date.toEpochDay())
                    .put("one", it.startFromOne)
                    .put("wt", it.widgetTitle)
                    .put("cal", it.calendarSync),
            )
        }
        return prefs.edit().putString(KEY_LIST, array.toString()).commit()
    }

    companion object {
        private const val PREFS = "anniversaries"
        private const val KEY_LIST = "list"
    }
}
