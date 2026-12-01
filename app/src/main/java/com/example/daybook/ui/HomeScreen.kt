package com.example.daybook.ui

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Button
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.daybook.data.Anniversary
import com.example.daybook.data.DaySettings
import com.example.daybook.data.MAX_WIDGET_ITEMS
import java.time.LocalDate

/**
 * 첫 화면 — 추가해 둔 기념일 목록. 그냥 열었을 때는 눌러도 반응이 없다(추가·수정·삭제는 설정에서 한다).
 *
 * [pickMode] 는 위젯에 표시할 기념일을 고르는 선택 모드다(표시할 기념일이 없는 위젯을 누르거나 설정에서 들어온다).
 * 이때만 항목을 눌러 [picked] 를 바꾸고(최대 [MAX_WIDGET_ITEMS]개), 하단 `추가` 버튼을 누르면 위젯에 나타난다.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun HomeScreen(
    list: List<Anniversary>,
    settings: DaySettings,
    today: LocalDate,
    pickMode: Boolean,
    picked: List<Long>,
    onToggle: (Long) -> Unit,
    onApply: () -> Unit,
    onCancel: () -> Unit,
    onSettings: () -> Unit,
    applyLabel: String = "추가",
) {
    Scaffold(
        containerColor = Ink,
        topBar = {
            TopAppBar(
                title = {
                    Text(
                        if (pickMode) "위젯에 표시할 기념일" else "DayBook",
                        fontWeight = FontWeight.Bold,
                        style = MaterialTheme.typography.titleLarge,
                    )
                },
                actions = {
                    if (pickMode) {
                        TextButton(onClick = onCancel) { Text("취소") }
                    }
                    else {
                        TextButton(onClick = onSettings) { Text("설정") }
                    }
                },
                colors = TopAppBarDefaults.topAppBarColors(containerColor = Ink, titleContentColor = TextPrimary),
            )
        },
        bottomBar = {
            // 선택 모드의 하단 `추가` 버튼(가로폭 100%). 누르면 고른 기념일이 위젯에 나타난다.
            if (pickMode && list.isNotEmpty()) {
                Box(modifier = Modifier.fillMaxWidth().navigationBarsPadding().padding(16.dp)) {
                    Button(onClick = onApply, modifier = Modifier.fillMaxWidth()) { Text(applyLabel) }
                }
            }
        },
    ) { inner ->
        if (list.isEmpty()) {
            Box(Modifier.fillMaxSize().padding(inner), contentAlignment = Alignment.Center) {
                Text(
                    if (pickMode) "설정에서 기념일을 먼저 추가해 주세요" else "설정에서 기념일을 추가해 주세요",
                    style = MaterialTheme.typography.bodyMedium,
                    color = TextMuted,
                )
            }
        }
        else {
            Column(modifier = Modifier.fillMaxSize().padding(inner)) {
                if (pickMode) {
                    Text(
                        "눌러서 고르세요 · 최대 ${MAX_WIDGET_ITEMS}개",
                        modifier = Modifier.padding(start = 16.dp, end = 16.dp, top = 8.dp),
                        style = MaterialTheme.typography.bodySmall,
                        color = TextMuted,
                    )
                }
                AnniversaryList(
                    list = list,
                    settings = settings,
                    today = today,
                    selectable = pickMode,
                    picked = picked,
                    onToggle = onToggle,
                )
            }
        }
    }
}
