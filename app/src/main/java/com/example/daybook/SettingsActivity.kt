package com.example.daybook

import android.Manifest
import android.content.pm.PackageManager
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.platform.LocalContext
import androidx.core.content.ContextCompat
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import com.example.daybook.data.Anniversary
import com.example.daybook.data.AnniversaryStore
import com.example.daybook.data.DaySettings
import com.example.daybook.data.SettingsStore
import com.example.daybook.ui.AnniversaryDialog
import com.example.daybook.ui.DayBookTheme
import com.example.daybook.ui.SettingsScreen
import com.example.daybook.ui.WidgetPreviewDialog
import com.example.daybook.work.AppSync
import com.example.daybook.work.CalendarSync
import kotlinx.coroutines.delay
import java.time.LocalDate

class SettingsActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContent {
            DayBookTheme { SettingsRoot(onClose = { finish() }) }
        }
    }
}

@Composable
private fun SettingsRoot(onClose: () -> Unit) {
    val context = LocalContext.current
    val settingsStore = remember { SettingsStore(context) }
    val store = remember { AnniversaryStore(context) }

    var settings by remember { mutableStateOf(settingsStore.load()) }
    var lastSaved by remember { mutableStateOf(settings) }
    var list by remember { mutableStateOf(store.load()) }
    var adding by remember { mutableStateOf(false) }
    var editing by remember { mutableStateOf<Anniversary?>(null) }
    var preview by remember { mutableStateOf(false) }
    val latest by rememberUpdatedState(settings)

    fun persist(value: DaySettings) {
        if (value == lastSaved) return
        settingsStore.save(value)
        lastSaved = value
        AppSync.apply(context) // 위젯을 새로 그리고 알람을 다시 예약한다
    }

    // 바꾸는 즉시 저장한다(슬라이더를 끌 때 매번 쓰지 않도록 잠깐 멈추면 저장).
    LaunchedEffect(settings) {
        delay(250)
        persist(settings)
    }
    // 대기 중에 화면을 닫거나 뒤로 가도 마지막 변경이 사라지지 않게 한다.
    val lifecycleOwner = LocalLifecycleOwner.current
    DisposableEffect(lifecycleOwner) {
        val observer = LifecycleEventObserver { _, event ->
            if (event == Lifecycle.Event.ON_PAUSE) persist(latest)
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose { lifecycleOwner.lifecycle.removeObserver(observer) }
    }

    // 알림을 켤 때 알림 권한이 없으면 묻고, 거부하면 다시 끈다.
    val askNotification = rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) { granted ->
        if (!granted) settings = settings.copy(noticeEnabled = false)
    }

    // 달력에 표시를 켤 때 달력 권한이 없으면 묻고, 거부하면 다시 끈다.
    val askCalendar = rememberLauncherForActivityResult(ActivityResultContracts.RequestMultiplePermissions()) { result ->
        if (result.values.any { !it }) settings = settings.copy(calendarEnabled = false)
        else AppSync.apply(context) // 방금 허용됐으니 바로 일정을 넣는다
    }

    SettingsScreen(
        settings = settings,
        list = list,
        today = LocalDate.now(),
        onChange = { settings = it },
        onNotice = { on ->
            settings = settings.copy(noticeEnabled = on)
            val granted = ContextCompat.checkSelfPermission(context, Manifest.permission.POST_NOTIFICATIONS) ==
                PackageManager.PERMISSION_GRANTED
            if (on && !granted) {
                askNotification.launch(Manifest.permission.POST_NOTIFICATIONS)
            }
        },
        onCalendar = { on ->
            settings = settings.copy(calendarEnabled = on)
            if (on && !CalendarSync.hasPermission(context)) {
                askCalendar.launch(CalendarSync.PERMISSIONS)
            }
        },
        onAdd = { adding = true },
        onPick = { editing = it },
        onPreview = { preview = true },
        onClose = onClose,
    )

    if (adding) {
        AnniversaryDialog(
            initial = null,
            style = settings.dateStyle,
            onSave = { title, widgetTitle, date, fromOne, calendarSync ->
                store.save(Anniversary(store.newId(), title, date, fromOne, widgetTitle, calendarSync))
                list = store.load()
                AppSync.apply(context)
                adding = false
            },
            onDelete = null,
            onDismiss = { adding = false },
        )
    }

    // 목록의 기념일을 누르면 첫 화면과 같은 수정/삭제 팝업이 열린다.
    editing?.let { item ->
        AnniversaryDialog(
            initial = item,
            style = settings.dateStyle,
            onSave = { title, widgetTitle, date, fromOne, calendarSync ->
                store.save(item.copy(title = title, widgetTitle = widgetTitle, date = date, startFromOne = fromOne, calendarSync = calendarSync))
                list = store.load()
                AppSync.apply(context)
                editing = null
            },
            onDelete = {
                store.delete(item.id)
                list = store.load()
                AppSync.apply(context)
                editing = null
            },
            onDismiss = { editing = null },
        )
    }

    if (preview) {
        WidgetPreviewDialog(settings = settings, list = list, onClose = { preview = false })
    }
}
