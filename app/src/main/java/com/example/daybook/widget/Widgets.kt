package com.example.daybook.widget

import android.appwidget.AppWidgetManager
import android.appwidget.AppWidgetProvider
import android.content.ComponentName
import android.content.Context
import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Paint
import android.graphics.Typeface
import android.os.Bundle
import android.util.TypedValue
import android.view.View
import android.widget.RemoteViews
import com.example.daybook.R
import com.example.daybook.data.Anniversary
import com.example.daybook.data.AnniversaryStore
import com.example.daybook.data.DaySettings
import com.example.daybook.data.MAX_WIDGET_ITEMS
import com.example.daybook.data.SettingsStore
import com.example.daybook.data.WidgetBackground
import com.example.daybook.data.WidgetClick
import com.example.daybook.data.WidgetLine
import com.example.daybook.util.DayCalc
import com.example.daybook.util.OpenIntents
import com.example.daybook.work.Alarms
import java.time.LocalDate
import kotlin.math.ceil
import kotlin.math.max

/**
 * 위젯(과 미리보기)에 그릴 한 칸. [id] 가 null 이면 안내 문구다.
 * [pick] 이 true 면 "표시할 기념일이 없다"는 안내라서, 누르면 '기념일 선택' 화면으로 앱을 연다.
 */
data class WidgetItem(
    val id: Long?,
    val title: String,
    val value: String,
    val pick: Boolean = false,
    /** 눌러서 달력을 열 때 펼칠 날짜(다가오는 기념일). 안내 문구에는 없다. */
    val calendarDate: LocalDate? = null,
)

object WidgetModel {
    /**
     * 위젯에 보일 칸들. 설정이 꺼져 있으면 안내, 기념일이 없으면 안내,
     * 아니면 고른 기념일(최대 2개) — 고른 개수가 곧 보이는 개수다. 하나도 안 골랐으면 고르라는 안내를 보여 준다.
     */
    fun items(settings: DaySettings, list: List<Anniversary>, today: LocalDate): List<WidgetItem> {
        if (!settings.widgetEnabled) return listOf(WidgetItem(null, "설정에서 위젯 사용을 켜 주세요", ""))
        if (list.isEmpty()) return listOf(WidgetItem(null, "기념일을 추가해 주세요", ""))
        val picked = settings.widgetIds.mapNotNull { id -> list.firstOrNull { it.id == id } }.take(MAX_WIDGET_ITEMS)
        if (picked.isEmpty()) return listOf(WidgetItem(null, "기념일을 선택해 주세요", "", pick = true))
        return picked.map {
            // 위젯에는 위젯 전용 제목을 쓴다. 비어 있으면 제목 없이 날짜만 나온다.
            WidgetItem(
                id = it.id,
                title = it.widgetTitle,
                value = DayCalc.format(it.date, today, it.startFromOne, settings.dateStyle),
                calendarDate = DayCalc.nextAnniversary(it.date, today),
            )
        }
    }
}

/**
 * 글자를 테두리와 함께 비트맵으로 그린다. 위젯의 TextView 그림자는 번져서 흐릿하게 나오므로,
 * 글자 둘레를 모든 방향으로 단단하게 칠한 외곽선을 만들려면 직접 그려야 한다.
 * 배경이 검정이면 흰 글자+검정 테두리, 흰색이면 검정 글자+흰 테두리다.
 */
object OutlineText {

    fun render(context: Context, item: WidgetItem, settings: DaySettings, maxWidthPx: Int): Bitmap {
        val metrics = context.resources.displayMetrics
        val textPx = TypedValue.applyDimension(TypedValue.COMPLEX_UNIT_SP, settings.widgetTextSp.toFloat(), metrics)
        val dark = settings.widgetBackground == WidgetBackground.BLACK

        // 테두리 반지름: 글자 크기에 비례하되 너무 얇아지지 않게 1.5dp 이상. 그 80% 두께로 그린다.
        val radius = 0.8f * max(1.5f * metrics.density, textPx * 0.1f)
        val pad = ceil(radius).toInt() + 1

        val fill = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = if (dark) Color.WHITE else Color.BLACK
            textSize = textPx
            typeface = Typeface.DEFAULT_BOLD
            style = Paint.Style.FILL
        }
        val stroke = Paint(fill).apply {
            color = if (dark) Color.BLACK else Color.WHITE
            style = Paint.Style.STROKE
            strokeWidth = radius * 2 // 선은 가운데를 기준으로 퍼지므로 바깥쪽 절반만 테두리로 보인다
            strokeJoin = Paint.Join.ROUND
            strokeCap = Paint.Cap.ROUND
        }

        val avail = (maxWidthPx - 2 * pad).coerceAtLeast(textPx.toInt()).toFloat()
        val lines = when {
            // 위젯 제목을 비워 둔 기념일은 날짜(며칠째)만 보여준다.
            item.title.isBlank() && item.value.isNotBlank() -> listOf(item.value)
            item.value.isBlank() -> listOf(fit(item.title, avail, fill))
            settings.widgetLine == WidgetLine.ONE -> {
                // 제목과 날짜 사이를 넉넉히 띄운다(공백 세 칸).
                val tail = "   ${item.value}"
                listOf(fit(item.title, avail - fill.measureText(tail), fill) + tail)
            }
            else -> listOf(fit(item.title, avail, fill), item.value)
        }

        val metricsFont = fill.fontMetrics
        val lineHeight = metricsFont.descent - metricsFont.ascent
        // 두 줄일 때 윗줄과 아랫줄 사이를 벌린다(줄 높이의 13%).
        val lineGap = lineHeight * 0.13f
        val width = ceil(lines.maxOf { fill.measureText(it) }).toInt() + 2 * pad
        val height = ceil(lineHeight * lines.size + lineGap * (lines.size - 1)).toInt() + 2 * pad

        val bitmap = Bitmap.createBitmap(width, height, Bitmap.Config.ARGB_8888)
        val canvas = Canvas(bitmap)
        lines.forEachIndexed { index, line ->
            val x = (width - fill.measureText(line)) / 2f // 줄마다 가운데 정렬
            val y = pad + (lineHeight + lineGap) * index - metricsFont.ascent
            canvas.drawText(line, x, y, stroke) // 먼저 테두리를 칠하고
            canvas.drawText(line, x, y, fill)   // 그 위에 글자를 올린다
        }
        return bitmap
    }

    /** 폭에 안 맞으면 끝을 잘라 … 를 붙인다. */
    private fun fit(text: String, avail: Float, paint: Paint): String {
        if (paint.measureText(text) <= avail) return text
        var t = text
        while (t.isNotEmpty() && paint.measureText("$t…") > avail) {
            t = t.dropLast(1)
        }
        return "$t…"
    }
}

object Widgets {
    private const val PADDING_DP = 6
    private const val DEFAULT_WIDTH_DP = 160

    /** 설정·기념일·날짜가 바뀌었을 때 놓여 있는 위젯을 모두 새로 그린다. */
    fun updateAll(context: Context) {
        val app = context.applicationContext
        val manager = AppWidgetManager.getInstance(app)
        val ids = manager.getAppWidgetIds(ComponentName(app, DayWidget::class.java))
        ids.forEach { manager.updateAppWidget(it, build(app, manager.getAppWidgetOptions(it))) }
    }

    fun build(context: Context, options: Bundle?): RemoteViews {
        val settings = SettingsStore(context).load()
        val items = WidgetModel.items(settings, AnniversaryStore(context).load(), LocalDate.now())

        // 위젯 한 칸의 가로 폭(px). 칸이 둘이고 좌우로 놓이면 반으로 나눈다.
        val density = context.resources.displayMetrics.density
        val widthDp = options?.getInt(AppWidgetManager.OPTION_APPWIDGET_MIN_WIDTH, 0)?.takeIf { it > 0 } ?: DEFAULT_WIDTH_DP
        val innerPx = ((widthDp - 2 * PADDING_DP) * density).toInt()
        val sideBySide = settings.widgetLine == WidgetLine.TWO && items.size > 1
        val cellPx = if (sideBySide) innerPx / items.size else innerPx

        val views = RemoteViews(
            context.packageName,
            if (settings.widgetLine == WidgetLine.ONE) R.layout.widget_rows else R.layout.widget_cols,
        )

        // 배경색은 흰색 둥근 사각형에 색을 입히고, 투명도로 농도를 맞춘다. 0 이면 완전 투명.
        val background = if (settings.widgetBackground == WidgetBackground.BLACK) Color.BLACK else Color.WHITE
        views.setInt(R.id.widget_bg, "setColorFilter", background)
        views.setInt(R.id.widget_bg, "setImageAlpha", settings.widgetAlpha * 255 / 100)

        listOf(R.id.item1, R.id.item2).forEachIndexed { index, viewId ->
            val item = items.getOrNull(index)
            if (item == null) {
                views.setViewVisibility(viewId, View.GONE)
                return@forEachIndexed
            }
            views.setViewVisibility(viewId, View.VISIBLE)
            views.setImageViewBitmap(viewId, OutlineText.render(context, item, settings, cellPx))
            views.setContentDescription(viewId, "${item.title} ${item.value}".trim())
            // 표시할 기념일이 없을 때는 설정과 상관없이 눌러서 '기념일 선택' 화면을 연다.
            // 그 외에는 설정에 따라 무반응 / 앱 열기 / 기본 달력 열기. 무반응이면 클릭 동작을 '비운다'.
            // 위젯 레이아웃이 그대로면 런처가 새 RemoteViews 의 동작만 덧씌우므로(reapply), 단순히 안 다는 것만으로는
            // 이전에 달린 클릭이 남아서 다른 설정을 바꿔 레이아웃이 다시 만들어질 때까지 계속 열렸다.
            val click = when {
                item.pick -> OpenIntents.pick(context)
                settings.widgetClick == WidgetClick.APP -> OpenIntents.open(context)
                settings.widgetClick == WidgetClick.CALENDAR -> OpenIntents.calendar(context, item.calendarDate ?: LocalDate.now())
                else -> null
            }
            views.setOnClickPendingIntent(viewId, click)
        }
        return views
    }
}

/** 바탕화면 위젯. 그리는 일은 [Widgets] 가 한다. */
class DayWidget : AppWidgetProvider() {
    override fun onUpdate(context: Context, manager: AppWidgetManager, appWidgetIds: IntArray) {
        appWidgetIds.forEach { manager.updateAppWidget(it, Widgets.build(context, manager.getAppWidgetOptions(it))) }
    }

    // 위젯 크기를 바꾸면 칸 폭에 맞춰 글자를 다시 그린다.
    override fun onAppWidgetOptionsChanged(context: Context, manager: AppWidgetManager, appWidgetId: Int, newOptions: Bundle) {
        manager.updateAppWidget(appWidgetId, Widgets.build(context, newOptions))
    }

    // 첫 위젯이 놓이면 자정 알람을 예약한다.
    override fun onEnabled(context: Context) {
        Alarms.scheduleAll(context)
    }
}
