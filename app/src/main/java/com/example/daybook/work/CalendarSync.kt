package com.example.daybook.work

import android.Manifest
import android.content.ContentUris
import android.content.ContentValues
import android.content.ContentResolver
import android.content.Context
import android.content.pm.PackageManager
import android.net.Uri
import android.provider.CalendarContract
import android.provider.CalendarContract.Calendars
import android.provider.CalendarContract.Events
import androidx.core.content.ContextCompat
import com.example.daybook.data.Anniversary
import com.example.daybook.data.DaySettings
import java.time.ZoneOffset
import java.util.TimeZone

/**
 * 기념일을 기기 달력에 넣는다. 삼성 달력·구글 달력은 모두 안드로이드 캘린더 제공자(CalendarContract)를 읽어서
 * 보여주므로, 거기에 들어간 일정은 어느 달력 앱에서든 보인다.
 *
 * 구글 계정 달력을 건드리지 않도록 기기 안에서만 쓰는 로컬 달력 "DayBook" 을 따로 만들어 넣는다
 * (서버로 동기화되지 않는다). 기념일은 시작일의 월·일에 매해 반복되는 종일 일정이다.
 * 항목이 적어서 동기화는 "그 달력의 일정을 모두 지우고 다시 넣는" 단순한 방식으로 한다.
 */
object CalendarSync {
    private const val ACCOUNT = "DayBook"
    // 앱 아이콘과 같은 갈색
    private const val COLOR = 0xFF8B5E3C.toInt()

    val PERMISSIONS = arrayOf(Manifest.permission.READ_CALENDAR, Manifest.permission.WRITE_CALENDAR)

    fun hasPermission(context: Context): Boolean = PERMISSIONS.all {
        ContextCompat.checkSelfPermission(context, it) == PackageManager.PERMISSION_GRANTED
    }

    /** 설정이 켜져 있으면 일정을 맞추고, 꺼져 있으면 DayBook 달력을 지운다. 권한이 없으면 아무것도 하지 않는다. */
    fun apply(context: Context, settings: DaySettings, list: List<Anniversary>) {
        if (!hasPermission(context)) return
        runCatching {
            val resolver = context.contentResolver
            if (settings.calendarEnabled) sync(resolver, list) else remove(resolver)
        }
    }

    // 로컬 달력은 동기화 어댑터 방식으로 만들고 지워야 바로 반영된다.
    private fun asSyncAdapter(base: Uri): Uri = base.buildUpon()
        .appendQueryParameter(CalendarContract.CALLER_IS_SYNCADAPTER, "true")
        .appendQueryParameter(Calendars.ACCOUNT_NAME, ACCOUNT)
        .appendQueryParameter(Calendars.ACCOUNT_TYPE, CalendarContract.ACCOUNT_TYPE_LOCAL)
        .build()

    private fun findCalendarId(resolver: ContentResolver): Long? {
        resolver.query(
            Calendars.CONTENT_URI,
            arrayOf(Calendars._ID),
            "${Calendars.ACCOUNT_NAME}=? AND ${Calendars.ACCOUNT_TYPE}=?",
            arrayOf(ACCOUNT, CalendarContract.ACCOUNT_TYPE_LOCAL),
            null,
        )?.use { cursor ->
            if (cursor.moveToFirst()) return cursor.getLong(0)
        }
        return null
    }

    private fun ensureCalendar(resolver: ContentResolver): Long? {
        findCalendarId(resolver)?.let { return it }
        val values = ContentValues().apply {
            put(Calendars.ACCOUNT_NAME, ACCOUNT)
            put(Calendars.ACCOUNT_TYPE, CalendarContract.ACCOUNT_TYPE_LOCAL)
            put(Calendars.NAME, "daybook")
            put(Calendars.CALENDAR_DISPLAY_NAME, "DayBook")
            put(Calendars.CALENDAR_COLOR, COLOR)
            put(Calendars.CALENDAR_ACCESS_LEVEL, Calendars.CAL_ACCESS_OWNER)
            put(Calendars.OWNER_ACCOUNT, ACCOUNT)
            put(Calendars.VISIBLE, 1)
            put(Calendars.SYNC_EVENTS, 1)
            put(Calendars.CALENDAR_TIME_ZONE, TimeZone.getDefault().id)
        }
        val uri = resolver.insert(asSyncAdapter(Calendars.CONTENT_URI), values) ?: return null
        return ContentUris.parseId(uri)
    }

    private fun sync(resolver: ContentResolver, list: List<Anniversary>) {
        val calendarId = ensureCalendar(resolver) ?: return
        resolver.delete(asSyncAdapter(Events.CONTENT_URI), "${Events.CALENDAR_ID}=?", arrayOf(calendarId.toString()))
        // 기념일마다 "기본 달력 연동"을 끈 것은 달력에 넣지 않는다.
        list.filter { it.calendarSync }.forEach { item ->
            val values = ContentValues().apply {
                put(Events.CALENDAR_ID, calendarId)
                put(Events.TITLE, item.title)
                // 종일 일정은 UTC 자정 기준으로 넣는다. 반복 일정은 종료 시각 대신 길이(DURATION)를 쓴다.
                put(Events.DTSTART, item.date.atStartOfDay(ZoneOffset.UTC).toInstant().toEpochMilli())
                put(Events.DURATION, "P1D")
                put(Events.ALL_DAY, 1)
                put(Events.EVENT_TIMEZONE, "UTC")
                put(Events.RRULE, "FREQ=YEARLY")
            }
            resolver.insert(asSyncAdapter(Events.CONTENT_URI), values)
        }
    }

    private fun remove(resolver: ContentResolver) {
        val id = findCalendarId(resolver) ?: return
        resolver.delete(asSyncAdapter(Calendars.CONTENT_URI), "${Calendars._ID}=?", arrayOf(id.toString()))
    }
}
