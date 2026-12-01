package com.example.daybook.ui

import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.unit.dp
import com.example.daybook.data.Anniversary
import com.example.daybook.data.DaySettings
import com.example.daybook.data.WidgetBackground
import com.example.daybook.data.WidgetLine
import com.example.daybook.widget.OutlineText
import com.example.daybook.widget.WidgetModel
import java.time.LocalDate

/**
 * 위젯 미리보기 팝업. 실제 위젯을 그리는 [OutlineText] 를 그대로 써서 미리보기와 위젯이 어긋나지 않는다.
 * 투명 배경이 어떻게 보이는지 확인할 수 있도록 밝은/어두운 바탕을 바꿔 볼 수 있다.
 */
@Composable
fun WidgetPreviewDialog(settings: DaySettings, list: List<Anniversary>, onClose: () -> Unit) {
    val context = LocalContext.current
    val density = LocalDensity.current
    var darkBackdrop by remember { mutableStateOf(true) }

    AlertDialog(
        onDismissRequest = onClose,
        containerColor = Surface1,
        title = { Text("위젯 미리보기", style = MaterialTheme.typography.titleMedium, color = TextPrimary) },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                val backdrop = if (darkBackdrop) {
                    listOf(Color(0xFF1B2420), Color(0xFF3A5247))
                }
                else {
                    listOf(Color(0xFFF1F5F3), Color(0xFFB9CFC4))
                }
                BoxWithConstraints(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(150.dp)
                        .clip(RoundedCornerShape(14.dp))
                        .background(Brush.linearGradient(backdrop)),
                ) {
                    val widgetWidth = maxWidth * 0.92f
                    val innerPx = with(density) { (widgetWidth - 12.dp).roundToPx() }

                    val items = remember(settings, list) { WidgetModel.items(settings, list, LocalDate.now()) }
                    val sideBySide = settings.widgetLine == WidgetLine.TWO && items.size > 1
                    val cellPx = if (sideBySide) innerPx / items.size else innerPx
                    val images = remember(items, settings, cellPx) {
                        items.map { OutlineText.render(context, it, settings, cellPx).asImageBitmap() }
                    }

                    val base = if (settings.widgetBackground == WidgetBackground.BLACK) Color.Black else Color.White
                    Box(
                        modifier = Modifier
                            .align(Alignment.Center)
                            .width(widgetWidth)
                            .heightIn(min = 48.dp)
                            .background(base.copy(alpha = settings.widgetAlpha / 100f), RoundedCornerShape(16.dp))
                            .padding(6.dp),
                        contentAlignment = Alignment.Center,
                    ) {
                        if (settings.widgetLine == WidgetLine.ONE) {
                            Column(horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.Center) {
                                images.forEach { Image(bitmap = it, contentDescription = null) }
                            }
                        }
                        else {
                            Row(modifier = Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                                images.forEach {
                                    Box(Modifier.weight(1f), contentAlignment = Alignment.Center) {
                                        Image(bitmap = it, contentDescription = null)
                                    }
                                }
                            }
                        }
                    }
                }
                OptionRow(
                    label = null,
                    options = listOf(false to "밝은 배경", true to "어두운 배경"),
                    selected = darkBackdrop,
                    onSelect = { darkBackdrop = it },
                )
            }
        },
        confirmButton = { TextButton(onClick = onClose) { Text("닫기") } },
    )
}
