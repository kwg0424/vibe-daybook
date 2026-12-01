package com.example.daybook.work

import android.app.AlarmManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import com.example.daybook.data.SettingsStore
import java.time.LocalTime
import java.time.ZonedDateTime

/**
 * 알람 예약. 알람은 한 번만 울리므로 울릴 때마다 다음 알람을 다시 예약한다.
 *  - 자정: 위젯을 새로 그린다(며칠째인지는 그릴 때 계산하므로 저절로 하루 늘어난다).
 *  - 오전 [NOTICE_HOUR]시: 오늘이 기념일이면 알림을 보낸다(설정이 켜져 있을 때만).
 */
object Alarms {
    const val ACTION_MIDNIGHT = "com.example.daybook.MIDNIGHT"
    const val ACTION_NOTICE = "com.example.daybook.NOTICE"
    const val NOTICE_HOUR = 9

    fun scheduleAll(context: Context) {
        scheduleMidnight(context)
        scheduleNotice(context)
    }

    fun scheduleMidnight(context: Context) {
        // 정각 직후(00:00:01)에 울려 날짜가 확실히 바뀐 뒤에 그린다.
        set(context, ACTION_MIDNIGHT, nextAt(LocalTime.of(0, 0, 1)))
    }

    /** 알림이 꺼져 있으면 예약을 지운다. */
    fun scheduleNotice(context: Context) {
        if (SettingsStore(context).load().noticeEnabled) {
            set(context, ACTION_NOTICE, nextAt(LocalTime.of(NOTICE_HOUR, 0)))
        }
        else {
            context.getSystemService(AlarmManager::class.java).cancel(pending(context, ACTION_NOTICE))
        }
    }

    /** 지금 이후의 가장 가까운 [time] 시각(밀리초). */
    private fun nextAt(time: LocalTime): Long {
        val now = ZonedDateTime.now()
        var at = now.toLocalDate().atTime(time).atZone(now.zone)
        if (!at.isAfter(now)) {
            at = at.plusDays(1)
        }
        return at.toInstant().toEpochMilli()
    }

    private fun set(context: Context, action: String, triggerAt: Long) {
        val manager = context.getSystemService(AlarmManager::class.java)
        val pi = pending(context, action)
        // 정확한 알람 권한이 없으면(사용자가 끔) 조금 늦을 수 있는 알람으로 대신한다.
        if (manager.canScheduleExactAlarms()) {
            manager.setExactAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, triggerAt, pi)
        }
        else {
            manager.setAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, triggerAt, pi)
        }
    }

    private fun pending(context: Context, action: String): PendingIntent = PendingIntent.getBroadcast(
        context,
        action.hashCode(),
        Intent(context, DayAlarmReceiver::class.java).setAction(action),
        PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT,
    )
}
