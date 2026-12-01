package com.example.daybook.ui

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.RadioButton
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp

/** parkspot 의 SectionCard 와 같은 둥근 카드. [onClick] 이 있으면 눌러서 열 수 있다. */
@Composable
fun SectionCard(
    modifier: Modifier = Modifier,
    containerColor: Color = Surface1,
    selected: Boolean = false,
    onClick: (() -> Unit)? = null,
    padding: Dp = 16.dp,
    spacing: Dp = 8.dp,
    content: @Composable ColumnScope.() -> Unit,
) {
    val shape = RoundedCornerShape(18.dp)
    // 선택된 카드는 초록 테두리로 강조한다.
    val border = if (selected) BorderStroke(1.5.dp, Teal) else null
    val colors = CardDefaults.cardColors(containerColor = containerColor)
    val body: @Composable ColumnScope.() -> Unit = {
        Column(
            modifier = Modifier.padding(padding),
            verticalArrangement = Arrangement.spacedBy(spacing),
            content = content,
        )
    }
    if (onClick != null) {
        Card(onClick = onClick, modifier = modifier.fillMaxWidth(), shape = shape, colors = colors, border = border, content = body)
    }
    else {
        Card(modifier = modifier.fillMaxWidth(), shape = shape, colors = colors, border = border, content = body)
    }
}

@Composable
fun SectionTitle(text: String) {
    Text(text, style = MaterialTheme.typography.titleSmall, color = TextMuted)
}

/** 제목 + 오른쪽 스위치. 켜고 끄는 건 스위치만 받는다(줄 전체를 눌러도 바뀌지 않는다). */
@Composable
fun ToggleRow(title: String, checked: Boolean, onChange: (Boolean) -> Unit) {
    Row(modifier = Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
        Text(title, modifier = Modifier.weight(1f), style = MaterialTheme.typography.bodyLarge, color = TextPrimary)
        Switch(checked = checked, onCheckedChange = onChange)
    }
}

/** 라벨 + 가로로 놓인 라디오 선택지. [label] 이 없으면 선택지만 왼쪽부터 놓는다. */
@Composable
fun <T> OptionRow(
    label: String?,
    options: List<Pair<T, String>>,
    selected: T,
    alignEnd: Boolean = false,
    optionWidth: Dp? = null,
    onSelect: (T) -> Unit,
) {
    Row(
        modifier = Modifier.fillMaxWidth().heightIn(min = 44.dp),
        verticalAlignment = Alignment.CenterVertically,
        // 라벨이 없을 때 alignEnd 면 선택지를 오른쪽 끝에 붙인다.
        horizontalArrangement = if (alignEnd) Arrangement.spacedBy(14.dp, Alignment.End) else Arrangement.spacedBy(14.dp),
    ) {
        if (label != null) {
            Text(label, modifier = Modifier.weight(1f), style = MaterialTheme.typography.bodyLarge, color = TextPrimary)
        }
        options.forEach { (value, text) ->
            // optionWidth 를 주면 선택지마다 폭이 같아서 여러 줄의 라디오 위치가 세로로 가지런히 맞는다.
            Row(
                modifier = Modifier
                    .then(if (optionWidth != null) Modifier.width(optionWidth) else Modifier)
                    .clickable { onSelect(value) },
                verticalAlignment = Alignment.CenterVertically,
            ) {
                RadioButton(selected = selected == value, onClick = null)
                Text(
                    text,
                    modifier = Modifier.padding(start = 6.dp),
                    style = MaterialTheme.typography.bodyMedium,
                    color = TextPrimary,
                )
            }
        }
    }
}

/** 라벨 ········ ( − ) 값 ( + ) 한 줄. 눌러서 [step] 씩 바꾸고 [min]~[max] 밖으로는 나가지 않는다. */
@Composable
fun StepperRow(label: String, value: Int, min: Int, max: Int, step: Int, unit: String, onChange: (Int) -> Unit) {
    Row(modifier = Modifier.fillMaxWidth().heightIn(min = 44.dp), verticalAlignment = Alignment.CenterVertically) {
        Text(label, modifier = Modifier.weight(1f), style = MaterialTheme.typography.bodyLarge, color = TextPrimary)
        OutlinedButton(
            onClick = { onChange((value - step).coerceAtLeast(min)) },
            enabled = value > min,
            modifier = Modifier.size(38.dp),
            contentPadding = PaddingValues(0.dp),
        ) { Text("−", style = MaterialTheme.typography.titleMedium) }
        Text(
            "$value$unit",
            modifier = Modifier.width(60.dp),
            textAlign = TextAlign.Center,
            style = MaterialTheme.typography.bodyLarge,
            color = TextPrimary,
        )
        OutlinedButton(
            onClick = { onChange((value + step).coerceAtMost(max)) },
            enabled = value < max,
            modifier = Modifier.size(38.dp),
            contentPadding = PaddingValues(0.dp),
        ) { Text("+", style = MaterialTheme.typography.titleMedium) }
    }
}

/** [enabled] 가 false 면 안쪽을 회색(흐리게)으로 보여 주고 누르지 못하게 막는다. 값은 그대로 둔다. */
@Composable
fun DimGroup(enabled: Boolean, content: @Composable ColumnScope.() -> Unit) {
    Box {
        Column(
            modifier = Modifier.alpha(if (enabled) 1f else 0.4f),
            verticalArrangement = Arrangement.spacedBy(6.dp),
            content = content,
        )
        if (!enabled) {
            Box(
                Modifier
                    .matchParentSize()
                    .pointerInput(Unit) {
                        awaitPointerEventScope {
                            while (true) {
                                awaitPointerEvent().changes.forEach { it.consume() }
                            }
                        }
                    },
            )
        }
    }
}
