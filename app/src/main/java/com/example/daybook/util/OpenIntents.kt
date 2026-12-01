package com.example.daybook.util

import android.app.PendingIntent
import android.content.ContentUris
import android.content.Context
import android.content.Intent
import android.provider.CalendarContract
import com.example.daybook.MainActivity
import java.time.LocalDate
import java.time.ZoneId

/** 위젯·알림·설정에서 앱을 여는 인텐트. */
object OpenIntents {
    /** true 면 앱이 '위젯에 표시할 기념일 선택' 화면으로 열린다. 그냥 앱을 켤 때는 없다. */
    const val EXTRA_PICK = "pick_widget_items"

    private fun base(context: Context, action: String): Intent = Intent(context, MainActivity::class.java)
        .setAction(action)
        .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP)

    /** 첫 화면을 연다. */
    fun open(context: Context): PendingIntent = PendingIntent.getActivity(
        context,
        0,
        base(context, "open-main"),
        PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT,
    )

    /** 기념일 선택 화면을 연다(위젯이 비어 있을 때 위젯을 누른 경우). */
    fun pick(context: Context): PendingIntent = PendingIntent.getActivity(
        context,
        1,
        pickIntent(context),
        PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT,
    )

    fun pickIntent(context: Context): Intent = base(context, "pick-widget").putExtra(EXTRA_PICK, true)

    /** 기기의 기본 달력(삼성 달력 등)을 [date] 날짜로 펼쳐서 연다. 달력 권한은 필요 없다. */
    fun calendar(context: Context, date: LocalDate): PendingIntent {
        val millis = date.atStartOfDay(ZoneId.systemDefault()).toInstant().toEpochMilli()
        val uri = CalendarContract.CONTENT_URI.buildUpon().appendPath("time").let {
            ContentUris.appendId(it, millis)
            it.build()
        }
        return PendingIntent.getActivity(
            context,
            date.toEpochDay().toInt(),
            Intent(Intent.ACTION_VIEW, uri).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK),
            PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT,
        )
    }
}
