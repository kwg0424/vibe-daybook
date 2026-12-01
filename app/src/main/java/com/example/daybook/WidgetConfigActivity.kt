package com.example.daybook

import android.appwidget.AppWidgetManager
import android.content.Intent
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.platform.LocalContext
import com.example.daybook.data.AnniversaryStore
import com.example.daybook.data.SettingsStore
import com.example.daybook.data.toggledWidgetIds
import com.example.daybook.ui.DayBookTheme
import com.example.daybook.ui.HomeScreen
import com.example.daybook.work.AppSync
import java.time.LocalDate

/**
 * 위젯을 길게 눌렀을 때 `삭제` 옆에 나오는 `설정`을 누르면 런처가 여는 화면(위젯 재설정).
 * 첫 화면과 같은 목록에서 기념일을 1개나 2개 고르고, 하단 `저장` 을 누르면 위젯에 반영한 뒤 닫힌다.
 * 위젯을 처음 놓을 때는 이 화면을 건너뛴다(configuration_optional) — 빈 위젯을 눌러 고르면 된다.
 */
class WidgetConfigActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()

        val widgetId = intent?.extras?.getInt(AppWidgetManager.EXTRA_APPWIDGET_ID, AppWidgetManager.INVALID_APPWIDGET_ID)
            ?: AppWidgetManager.INVALID_APPWIDGET_ID
        // 저장하기 전에 나가면 취소로 끝난다.
        setResult(RESULT_CANCELED)
        if (widgetId == AppWidgetManager.INVALID_APPWIDGET_ID) {
            finish()
            return
        }

        setContent {
            DayBookTheme {
                ConfigRoot(
                    onSaved = {
                        setResult(RESULT_OK, Intent().putExtra(AppWidgetManager.EXTRA_APPWIDGET_ID, widgetId))
                        finish()
                    },
                    onCancel = { finish() },
                )
            }
        }
    }
}

@Composable
private fun ConfigRoot(onSaved: () -> Unit, onCancel: () -> Unit) {
    val context = LocalContext.current
    val settingsStore = remember { SettingsStore(context) }
    val settings = remember { settingsStore.load() }
    val list = remember { AnniversaryStore(context).load() }
    var picked by remember { mutableStateOf(settings.widgetIds) }

    HomeScreen(
        list = list,
        settings = settings,
        today = LocalDate.now(),
        pickMode = true,
        picked = picked,
        onToggle = { id -> picked = toggledWidgetIds(picked, id) }, // 1개나 2개까지 고른다
        onApply = {
            // 저장 — 고른 기념일을 저장하고 위젯을 새로 그린다.
            settingsStore.save(settings.copy(widgetIds = picked))
            AppSync.apply(context)
            onSaved()
        },
        onCancel = onCancel,
        onSettings = {},
        applyLabel = "저장",
    )
}
