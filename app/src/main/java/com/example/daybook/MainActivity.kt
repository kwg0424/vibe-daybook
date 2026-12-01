package com.example.daybook

import android.content.Intent
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.MutableState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.platform.LocalContext
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import com.example.daybook.data.AnniversaryStore
import com.example.daybook.data.SettingsStore
import com.example.daybook.data.toggledWidgetIds
import com.example.daybook.ui.DayBookTheme
import com.example.daybook.ui.HomeScreen
import com.example.daybook.util.OpenIntents
import com.example.daybook.work.AppSync
import java.time.LocalDate

/**
 * 첫 화면. 그냥 열면 기념일 목록만 보이고, 위젯(표시할 기념일이 없을 때)이나 설정에서 들어오면
 * '위젯에 표시할 기념일 선택' 모드로 열린다. 기념일 추가·수정·삭제는 설정 화면에서 한다.
 */
class MainActivity : ComponentActivity() {
    /** 선택 모드인지. 선택 모드 요청(extra)이 있을 때만 true 이고, 그냥 앱을 켜면 false 다. */
    private val pickMode = mutableStateOf(false)

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        pickMode.value = intent.getBooleanExtra(OpenIntents.EXTRA_PICK, false)
        setContent {
            DayBookTheme { DayBookRoot(pickMode) }
        }
    }

    // singleTop 이라 앱이 이미 열려 있을 때 위젯·설정에서 들어오면 여기로 온다.
    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        setIntent(intent)
        pickMode.value = intent.getBooleanExtra(OpenIntents.EXTRA_PICK, false)
    }

    // 선택 도중 앱을 떠났다가 런처 아이콘으로 다시 들어오면 선택 모드가 아닌 평소 화면으로 보이게 한다.
    override fun onStop() {
        super.onStop()
        pickMode.value = false
    }
}

@Composable
private fun DayBookRoot(pickMode: MutableState<Boolean>) {
    val context = LocalContext.current
    val store = remember { AnniversaryStore(context) }
    val settingsStore = remember { SettingsStore(context) }

    var list by remember { mutableStateOf(store.load()) }
    var settings by remember { mutableStateOf(settingsStore.load()) }
    var today by remember { mutableStateOf(LocalDate.now()) }
    // 선택 모드에서 고르는 중인 기념일. `추가` 를 누르기 전까지는 위젯에 반영되지 않는다.
    var picked by remember { mutableStateOf(settings.widgetIds) }

    // 설정 화면을 다녀오거나 날짜가 바뀐 뒤 돌아오면 목록·설정·오늘 날짜를 다시 읽는다.
    val lifecycleOwner = LocalLifecycleOwner.current
    DisposableEffect(lifecycleOwner) {
        val observer = LifecycleEventObserver { _, event ->
            if (event == Lifecycle.Event.ON_RESUME) {
                list = store.load()
                settings = settingsStore.load()
                today = LocalDate.now()
            }
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose { lifecycleOwner.lifecycle.removeObserver(observer) }
    }

    // 선택 모드에 들어올 때마다 지금 위젯에 설정된 기념일로 시작한다.
    LaunchedEffect(pickMode.value) {
        if (pickMode.value) {
            picked = settingsStore.load().widgetIds
        }
    }

    HomeScreen(
        list = list,
        settings = settings,
        today = today,
        pickMode = pickMode.value,
        picked = picked,
        onToggle = { id -> picked = toggledWidgetIds(picked, id) },
        // `추가` — 고른 기념일을 저장하고 위젯을 새로 그린 뒤 앱을 닫아 바탕화면으로 돌아간다.
        onApply = {
            settings = settings.copy(widgetIds = picked)
            settingsStore.save(settings)
            AppSync.apply(context)
            pickMode.value = false
            (context as? ComponentActivity)?.finish()
        },
        onCancel = { pickMode.value = false },
        onSettings = { context.startActivity(Intent(context, SettingsActivity::class.java)) },
    )
}
