package com.example.daybook.util

import java.time.LocalDate
import java.time.format.DateTimeFormatter

object Fmt {
    private val DATE = DateTimeFormatter.ofPattern("yyyy.MM.dd")

    private val DATE_KOREAN = DateTimeFormatter.ofPattern("yyyy년 MM월dd일")

    fun date(date: LocalDate): String = date.format(DATE)

    /** 첫 화면 항목의 날짜. 2026년 12월01일 */
    fun dateKorean(date: LocalDate): String = date.format(DATE_KOREAN)
}
