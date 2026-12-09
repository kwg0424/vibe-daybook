package com.example.daybook.ui

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.DatePicker
import androidx.compose.material3.DatePickerDialog
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberDatePickerState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import com.example.daybook.data.Anniversary
import com.example.daybook.data.DateStyle
import com.example.daybook.util.DayCalc
import com.example.daybook.util.Fmt
import java.time.LocalDate

private const val DAY_MILLIS = 86_400_000L

/**
 * 기념일 추가/수정 팝업. [initial] 이 null 이면 추가, 있으면 수정(삭제 버튼 표시).
 *  - 제목: 앱 목록과 알림, 달력에 쓰는 제목.
 *  - 위젯 표시: 위젯에만 나올 제목(선택). 비워 두면 위젯에는 제목 없이 날짜만 나온다.
 *  - 시작: 시작일 당일을 1일로 셀지 0일로 셀지.
 * 삭제 버튼은 왼쪽에 두고, 누르면 한 번 더 확인한다.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun AnniversaryDialog(
    initial: Anniversary?,
    style: DateStyle,
    onSave: (title: String, widgetTitle: String, date: LocalDate, fromOne: Boolean, calendarSync: Boolean) -> Unit,
    onDelete: (() -> Unit)?,
    onDismiss: () -> Unit,
) {
    var title by remember { mutableStateOf(initial?.title.orEmpty()) }
    var widgetTitle by remember { mutableStateOf(initial?.widgetTitle.orEmpty()) }
    var date by remember { mutableStateOf(initial?.date ?: LocalDate.now()) }
    var fromOne by remember { mutableStateOf(initial?.startFromOne ?: true) }
    var calendarSync by remember { mutableStateOf(initial?.calendarSync ?: true) }
    var picking by remember { mutableStateOf(false) }
    var confirmingDelete by remember { mutableStateOf(false) }

    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = Surface1,
        title = {
            Text(
                if (initial == null) "기념일 추가" else "기념일 수정",
                style = MaterialTheme.typography.titleMedium,
                color = TextPrimary,
            )
        },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                OutlinedTextField(
                    value = title,
                    onValueChange = { title = it.take(30) },
                    label = { Text("제목") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth(),
                )
                OutlinedTextField(
                    value = widgetTitle,
                    onValueChange = { widgetTitle = it.take(30) },
                    label = { Text("위젯 표시") },
                    supportingText = { Text("위젯에만 나올 제목 · 비우면 날짜만 나옵니다") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth(),
                )
                Row(modifier = Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                    Text("날짜", modifier = Modifier.weight(1f), style = MaterialTheme.typography.bodyLarge, color = TextPrimary)
                    OutlinedButton(onClick = { picking = true }) { Text(Fmt.date(date)) }
                }
                OptionRow(
                    label = "시작",
                    options = listOf(true to "1일부터", false to "0일부터"),
                    selected = fromOne,
                    onSelect = { fromOne = it },
                )
                // 기본값은 켬. 끄면 이 기념일은 기본 달력에 나오지 않는다(설정의 "기본 달력에 연동"이 켜져 있을 때).
                ToggleRow("기본 달력 연동", calendarSync) { calendarSync = it }
                // 날짜·시작을 바꾸는 즉시 지금 기준 결과를 보여 준다. 날짜 표시 설정의 형식을 따른다.
                Text(
                    "오늘 기준 ${DayCalc.format(date, LocalDate.now(), fromOne, style)}",
                    style = MaterialTheme.typography.bodyMedium,
                    color = TealSoft,
                )
            }
        },
        confirmButton = {
            // 삭제는 왼쪽 끝에, 취소·저장은 오른쪽에 둔다.
            Row(modifier = Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                if (onDelete != null) {
                    TextButton(onClick = { confirmingDelete = true }) { Text("삭제", color = Danger) }
                }
                Spacer(Modifier.weight(1f))
                TextButton(onClick = onDismiss) { Text("취소") }
                TextButton(
                    onClick = { onSave(title.trim(), widgetTitle.trim(), date, fromOne, calendarSync) },
                    enabled = title.isNotBlank(),
                ) { Text("저장") }
            }
        },
    )

    if (confirmingDelete && onDelete != null) {
        AlertDialog(
            onDismissRequest = { confirmingDelete = false },
            containerColor = Surface1,
            title = { Text("삭제할까요?", style = MaterialTheme.typography.titleMedium, color = TextPrimary) },
            text = {
                Text(
                    "'${initial?.title.orEmpty()}' 기념일을 삭제합니다. 되돌릴 수 없습니다.",
                    style = MaterialTheme.typography.bodyMedium,
                    color = TextMuted,
                )
            },
            confirmButton = {
                TextButton(onClick = {
                    confirmingDelete = false
                    onDelete()
                }) { Text("삭제", color = Danger) }
            },
            dismissButton = { TextButton(onClick = { confirmingDelete = false }) { Text("취소") } },
        )
    }

    if (picking) {
        // 날짜 선택기는 UTC 자정 기준 밀리초로 주고받는다.
        val state = rememberDatePickerState(initialSelectedDateMillis = date.toEpochDay() * DAY_MILLIS)
        DatePickerDialog(
            onDismissRequest = { picking = false },
            confirmButton = {
                TextButton(onClick = {
                    state.selectedDateMillis?.let { date = LocalDate.ofEpochDay(Math.floorDiv(it, DAY_MILLIS)) }
                    picking = false
                }) { Text("확인") }
            },
            dismissButton = { TextButton(onClick = { picking = false }) { Text("취소") } },
        ) {
            DatePicker(state = state)
        }
    }
}
