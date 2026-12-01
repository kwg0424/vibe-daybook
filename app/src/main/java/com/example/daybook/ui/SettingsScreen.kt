package com.example.daybook.ui

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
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
import com.example.daybook.data.DateStyle
import com.example.daybook.data.DaySettings
import com.example.daybook.data.MAX_TEXT_SP
import com.example.daybook.data.MIN_TEXT_SP
import com.example.daybook.data.WidgetBackground
import com.example.daybook.data.WidgetClick
import com.example.daybook.data.WidgetLine
import com.example.daybook.util.DayCalc
import com.example.daybook.util.Fmt
import java.time.LocalDate

// 위젯 카드의 라디오 선택지 폭. 모두 같게 해서 줄마다 위치가 세로로 가지런히 맞는다.
private val OPTION_WIDTH = 76.dp

/**
 * 설정 화면. 값은 바뀌는 즉시 저장한다(저장은 호출한 쪽이 맡는다).
 * 위 → 아래: 기념일 목록·추가 / 일반(알림·날짜 표시·기본 달력) / 위젯. "위젯 사용" 을 끄면 그 아래 항목은 회색으로 비활성화된다.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun SettingsScreen(
    settings: DaySettings,
    list: List<Anniversary>,
    today: LocalDate,
    onChange: (DaySettings) -> Unit,
    onNotice: (Boolean) -> Unit,
    onCalendar: (Boolean) -> Unit,
    onAdd: () -> Unit,
    onPick: (Anniversary) -> Unit,
    onPreview: () -> Unit,
    onClose: () -> Unit,
) {
    Scaffold(
        containerColor = Ink,
        topBar = {
            TopAppBar(
                title = { Text("설정", fontWeight = FontWeight.Bold, style = MaterialTheme.typography.titleLarge) },
                actions = { TextButton(onClick = onClose) { Text("닫기") } },
                colors = TopAppBarDefaults.topAppBarColors(containerColor = Ink, titleContentColor = TextPrimary),
            )
        },
    ) { inner ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(inner)
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 16.dp, vertical = 12.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            // 등록한 기념일 목록 + 추가 버튼. 기념일 추가는 여기서만 한다(첫 화면에는 추가 버튼이 없다).
            SectionCard {
                SectionTitle("기념일")
                if (list.isEmpty()) {
                    Text("등록된 기념일이 없습니다", style = MaterialTheme.typography.bodyMedium, color = TextMuted)
                }
                list.forEachIndexed { index, item ->
                    if (index > 0) {
                        HorizontalDivider(color = Surface2)
                    }
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clickable { onPick(item) }
                            .padding(vertical = 6.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(item.title, style = MaterialTheme.typography.bodyLarge, color = TextPrimary)
                            Text(Fmt.date(item.date), style = MaterialTheme.typography.bodySmall, color = TextMuted)
                        }
                        Text(
                            DayCalc.format(item.date, today, item.startFromOne, settings.dateStyle),
                            style = MaterialTheme.typography.bodyLarge,
                            color = TealSoft,
                        )
                    }
                }
                Button(onClick = onAdd, modifier = Modifier.fillMaxWidth()) { Text("＋ 추가") }
            }

            // 기념일 알림 · 날짜 표시 · 기본 달력에 표시를 한 카드에 모았다.
            SectionCard(spacing = 6.dp) {
                SectionTitle("일반")
                ToggleRow("기념일 알림", settings.noticeEnabled, onNotice)
                OptionRow(
                    label = "날짜 표시",
                    options = listOf(DateStyle.DAYS to "365일", DateStyle.YMD to "3개월 7일"),
                    selected = settings.dateStyle,
                    onSelect = { onChange(settings.copy(dateStyle = it)) },
                )
                ToggleRow("기본 달력에 표시", settings.calendarEnabled, onCalendar)
            }

            SectionCard(spacing = 6.dp) {
                // 제목 줄 오른쪽 끝에 버튼이 아니라 글자로 '미리보기' 를 둔다.
                Row(modifier = Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                    Box(modifier = Modifier.weight(1f)) { SectionTitle("위젯") }
                    Text(
                        "미리보기",
                        modifier = Modifier
                            .clickable(onClick = onPreview)
                            .padding(start = 12.dp, top = 4.dp, bottom = 4.dp),
                        style = MaterialTheme.typography.bodyMedium,
                        color = TealSoft,
                    )
                }
                ToggleRow("위젯 사용", settings.widgetEnabled) { onChange(settings.copy(widgetEnabled = it)) }
                DimGroup(enabled = settings.widgetEnabled) {
                    OptionRow(
                        label = "배경 색상",
                        options = listOf(WidgetBackground.BLACK to "검정", WidgetBackground.WHITE to "흰색"),
                        selected = settings.widgetBackground,
                        optionWidth = OPTION_WIDTH,
                        onSelect = { onChange(settings.copy(widgetBackground = it)) },
                    )
                    // 투명도는 5% 씩, 글자 크기는 1 씩 바꾼다.
                    StepperRow("배경 투명도", settings.widgetAlpha, 0, 100, 5, "%") { onChange(settings.copy(widgetAlpha = it)) }
                    StepperRow("글자 크기", settings.widgetTextSp, MIN_TEXT_SP, MAX_TEXT_SP, 1, "") {
                        onChange(settings.copy(widgetTextSp = it))
                    }
                    OptionRow(
                        label = "기념일 표시",
                        options = listOf(WidgetLine.ONE to "한 줄", WidgetLine.TWO to "두 줄"),
                        selected = settings.widgetLine,
                        optionWidth = OPTION_WIDTH,
                        onSelect = { onChange(settings.copy(widgetLine = it)) },
                    )
                    // 위젯을 눌렀을 때 무엇을 열지. 없음(무반응)이 맨 앞이자 기본값.
                    OptionRow(
                        label = "위젯 클릭",
                        options = listOf(
                            WidgetClick.NONE to "없음",
                            WidgetClick.APP to "앱",
                            WidgetClick.CALENDAR to "달력",
                        ),
                        selected = settings.widgetClick,
                        onSelect = { onChange(settings.copy(widgetClick = it)) },
                    )
                }
            }
        }
    }
}
