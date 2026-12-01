package com.example.daybook.work

import android.Manifest
import android.app.Notification
import android.app.NotificationChannel
import android.app.NotificationManager
import android.content.Context
import android.content.pm.PackageManager
import androidx.core.content.ContextCompat
import com.example.daybook.R
import com.example.daybook.data.AnniversaryStore
import com.example.daybook.data.SettingsStore
import com.example.daybook.util.DayCalc
import com.example.daybook.util.OpenIntents
import java.time.LocalDate

/** 매해 기념일 알림. 오늘이 기념일(시작일과 같은 월·일)인 항목마다 알림을 하나 보낸다. */
object Notice {
    private const val CHANNEL = "anniversary"

    fun post(context: Context) {
        val settings = SettingsStore(context).load()
        if (!settings.noticeEnabled) return
        if (ContextCompat.checkSelfPermission(context, Manifest.permission.POST_NOTIFICATIONS) != PackageManager.PERMISSION_GRANTED) return

        val today = LocalDate.now()
        val manager = context.getSystemService(NotificationManager::class.java)
        manager.createNotificationChannel(
            NotificationChannel(CHANNEL, "기념일 알림", NotificationManager.IMPORTANCE_DEFAULT)
                .apply { description = "기념일 당일 아침에 알려 줍니다." },
        )

        AnniversaryStore(context).load()
            .filter { DayCalc.isAnniversaryToday(it.date, today) }
            .forEach { item ->
                val years = today.year - item.date.year
                val notification = Notification.Builder(context, CHANNEL)
                    .setSmallIcon(R.drawable.ic_stat_check)
                    .setContentTitle("${item.title} ${years}주년")
                    .setContentText(DayCalc.format(item.date, today, item.startFromOne, settings.dateStyle))
                    .setContentIntent(OpenIntents.open(context))
                    .setAutoCancel(true)
                    .build()
                manager.notify(item.id.toInt(), notification)
            }
    }
}
