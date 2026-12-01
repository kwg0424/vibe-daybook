package com.example.daybook.util

import com.example.daybook.data.DateStyle
import java.time.LocalDate
import java.time.Period
import java.time.temporal.ChronoUnit

/** 며칠째인지 계산하고 글자로 만든다. Android 에 의존하지 않는 순수 계산이라 단위 테스트로 검증한다. */
object DayCalc {

    /** [start] 부터 [today] 까지 며칠째인지. [fromOne] 이면 시작일 당일이 1일, 아니면 0일. */
    fun count(start: LocalDate, today: LocalDate, fromOne: Boolean): Long =
        ChronoUnit.DAYS.between(start, today) + if (fromOne) 1 else 0

    /**
     * 화면에 보여줄 글자. 숫자에는 쉼표를 쓰지 않는다.
     * 시작일이 아직 오지 않았으면 `D-3` 처럼 남은 날을 보여준다.
     */
    fun format(start: LocalDate, today: LocalDate, fromOne: Boolean, style: DateStyle): String {
        if (today.isBefore(start)) {
            return "D-${ChronoUnit.DAYS.between(today, start)}"
        }
        return when (style) {
            DateStyle.DAYS -> "${count(start, today, fromOne)}일"
            DateStyle.YMD -> ymd(start, today, fromOne)
        }
    }

    /** 1년 11개월 1일 — 0인 단위는 빼고, 자릿수를 맞추지 않는다. 0일부터 센 당일은 `0일`. */
    private fun ymd(start: LocalDate, today: LocalDate, fromOne: Boolean): String {
        // 1일부터 센다는 건 "오늘 하루를 포함한다"는 뜻이라, 끝을 하루 뒤로 잡고 기간을 구한다.
        val end = if (fromOne) today.plusDays(1) else today
        val period = Period.between(start, end)
        val parts = mutableListOf<String>()
        if (period.years > 0) parts += "${period.years}년"
        if (period.months > 0) parts += "${period.months}개월"
        if (period.days > 0) parts += "${period.days}일"
        return if (parts.isEmpty()) "0일" else parts.joinToString(" ")
    }

    /**
     * 오늘 이후(오늘 포함)의 가장 가까운 기념일 날짜. 위젯을 눌러 달력을 열 때 이 날짜를 펼친다.
     * 시작일이 아직 오지 않았으면 시작일 자신이다. 2월 29일은 평년엔 28일로 본다.
     */
    fun nextAnniversary(start: LocalDate, today: LocalDate): LocalDate {
        if (start.isAfter(today)) return start
        fun inYear(year: Int): LocalDate =
            if (start.monthValue == 2 && start.dayOfMonth == 29 && !java.time.Year.isLeap(year.toLong())) {
                LocalDate.of(year, 2, 28)
            }
            else {
                LocalDate.of(year, start.monthValue, start.dayOfMonth)
            }
        val thisYear = inYear(today.year)
        return if (!thisYear.isBefore(today)) thisYear else inYear(today.year + 1)
    }

    /** 오늘이 이 기념일의 "매해 기념일"(시작일과 같은 월·일, 시작 이후의 해)인지. 2월 29일은 평년엔 28일에 챙긴다. */
    fun isAnniversaryToday(start: LocalDate, today: LocalDate): Boolean {
        if (today.year <= start.year) return false
        val leapDay = start.monthValue == 2 && start.dayOfMonth == 29
        return if (leapDay && !today.isLeapYear) {
            today.monthValue == 2 && today.dayOfMonth == 28
        }
        else {
            today.monthValue == start.monthValue && today.dayOfMonth == start.dayOfMonth
        }
    }
}
