package com.example.daybook.data

import java.time.LocalDate

/** 날짜 표시 방법. 365일 / 2년 03개월 07일 */
enum class DateStyle { DAYS, YMD }

/** 위젯 한 기념일의 줄 수. ONE = '제목 날짜', TWO = '제목\n날짜' */
enum class WidgetLine { ONE, TWO }

enum class WidgetBackground { BLACK, WHITE }

/** 위젯의 기념일을 눌렀을 때의 동작. 무반응이 맨 앞이자 기본값이다. */
enum class WidgetClick { NONE, APP, CALENDAR }

const val MIN_TEXT_SP = 10
const val MAX_TEXT_SP = 20
const val DEFAULT_TEXT_SP = 12

/** 위젯에 한 번에 보일 수 있는 기념일 수. */
const val MAX_WIDGET_ITEMS = 2

/** 기념일 [id] 를 눌렀을 때 바뀌는 선택 목록. 이미 골랐으면 해제하고, 최대 개수를 넘으면 가장 먼저 고른 것을 뺀다. */
fun toggledWidgetIds(current: List<Long>, id: Long): List<Long> =
    if (id in current) current - id else (current + id).takeLast(MAX_WIDGET_ITEMS)

/**
 * 기념일 하나. 며칠째인지는 저장하지 않고 [date] 에서 그릴 때마다 계산한다(그래서 자정에 저절로 1일 늘어난다).
 * [startFromOne] 이 true 면 시작일 당일을 1일로, false 면 0일로 센다.
 */
data class Anniversary(
    val id: Long,
    val title: String,
    val date: LocalDate,
    val startFromOne: Boolean = true,
    /** 위젯에만 나올 제목. 비워 두면 위젯에 제목 없이 날짜(며칠째)만 나온다. */
    val widgetTitle: String = "",
    /** 기본 달력에 연동할지(설정의 "기본 달력에 연동"이 켜져 있을 때). 끄면 이 기념일은 기본 달력에 나오지 않는다. */
    val calendarSync: Boolean = true,
)

data class DaySettings(
    /** 매해 기념일 당일 아침에 알림을 보낼지. */
    val noticeEnabled: Boolean = false,
    val dateStyle: DateStyle = DateStyle.DAYS,
    /** 기념일을 기기 달력(삼성 달력·구글 달력 등)에 매해 반복 일정으로 넣을지. */
    val calendarEnabled: Boolean = false,
    val widgetEnabled: Boolean = true,
    val widgetBackground: WidgetBackground = WidgetBackground.BLACK,
    /** 배경 투명도 0~100 중 "불투명한 정도". 0 이면 완전 투명. */
    val widgetAlpha: Int = 0,
    val widgetTextSp: Int = DEFAULT_TEXT_SP,
    val widgetLine: WidgetLine = WidgetLine.ONE,
    /** 위젯에 보일 기념일 id(최대 [MAX_WIDGET_ITEMS]개). 고른 개수가 곧 위젯에 보이는 개수다. */
    val widgetIds: List<Long> = emptyList(),
    /** 위젯의 기념일을 누르면 무엇을 할지: 무반응 / DayBook 앱 열기 / 기본 달력(그 기념일 날짜) 열기. */
    val widgetClick: WidgetClick = WidgetClick.NONE,
)
