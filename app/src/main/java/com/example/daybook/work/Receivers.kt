package com.example.daybook.work

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import com.example.daybook.data.AnniversaryStore
import com.example.daybook.data.SettingsStore
import com.example.daybook.widget.Widgets

/** 자정·아침 알람을 받는다. 처리하고 나면 다음 알람을 다시 예약한다. */
class DayAlarmReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent) {
        when (intent.action) {
            Alarms.ACTION_MIDNIGHT -> {
                Widgets.updateAll(context)
                Alarms.scheduleMidnight(context)
            }
            Alarms.ACTION_NOTICE -> {
                Notice.post(context)
                Alarms.scheduleNotice(context)
            }
        }
    }
}

/** 부팅·앱 업데이트·시간 변경 뒤에는 예약된 알람이 사라지거나 어긋나므로 다시 예약하고 위젯을 새로 그린다. */
class DayBootReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent) {
        Alarms.scheduleAll(context)
        Widgets.updateAll(context)
    }
}

/** 기념일·설정이 바뀌었을 때 위젯과 알람을 새 값에 맞춘다. */
object AppSync {
    fun apply(context: Context) {
        val app = context.applicationContext
        Widgets.updateAll(app)
        Alarms.scheduleAll(app)
        CalendarSync.apply(app, SettingsStore(app).load(), AnniversaryStore(app).load())
    }
}
