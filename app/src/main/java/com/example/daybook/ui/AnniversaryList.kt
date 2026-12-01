package com.example.daybook.ui

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.daybook.data.Anniversary
import com.example.daybook.data.DaySettings
import com.example.daybook.util.DayCalc
import com.example.daybook.util.Fmt
import java.time.LocalDate

/**
 * 기념일 목록. 한 항목이 두 줄: 왼쪽은 제목과 회색 날짜, 오른쪽의 며칠째는 두 줄 높이를 채워 세로 가운데에 크게 놓는다.
 * [selectable] 일 때만(위젯에 표시할 기념일을 고르는 선택 모드) 눌러서 [picked] 를 바꾼다(체크는 초록 테두리와 ✓).
 * 그냥 앱을 열었을 때는 선택되지 않고, 눌러도 반응하지 않는다.
 */
@Composable
fun AnniversaryList(
    list: List<Anniversary>,
    settings: DaySettings,
    today: LocalDate,
    selectable: Boolean,
    picked: List<Long>,
    onToggle: (Long) -> Unit,
    modifier: Modifier = Modifier,
) {
    LazyColumn(
        modifier = modifier.fillMaxSize(),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        items(list, key = { it.id }) { item ->
            val isPicked = selectable && item.id in picked
            SectionCard(
                selected = isPicked,
                onClick = if (selectable) ({ onToggle(item.id) }) else null,
            ) {
                Row(modifier = Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                    Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                        Text(
                            (if (isPicked) "✓ " else "") + item.title,
                            style = MaterialTheme.typography.titleMedium,
                            color = if (isPicked) TealSoft else TextPrimary,
                            fontWeight = FontWeight.Bold,
                        )
                        Text(Fmt.dateKorean(item.date), style = MaterialTheme.typography.bodySmall, color = TextMuted)
                    }
                    Text(
                        DayCalc.format(item.date, today, item.startFromOne, settings.dateStyle),
                        modifier = Modifier.padding(start = 12.dp),
                        style = MaterialTheme.typography.headlineSmall,
                        color = TealSoft,
                        fontWeight = FontWeight.Bold,
                    )
                }
            }
        }
    }
}
