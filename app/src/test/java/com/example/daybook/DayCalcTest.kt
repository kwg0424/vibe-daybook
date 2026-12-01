package com.example.daybook

import com.example.daybook.data.DateStyle
import com.example.daybook.util.DayCalc
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import java.time.LocalDate

class DayCalcTest {
    private val today = LocalDate.of(2026, 11, 30)

    @Test
    fun `1일부터 세면 시작일 당일이 1일`() {
        assertEquals("1일", DayCalc.format(today, today, true, DateStyle.DAYS))
    }

    @Test
    fun `0일부터 세면 시작일 당일이 0일`() {
        assertEquals("0일", DayCalc.format(today, today, false, DateStyle.DAYS))
    }

    @Test
    fun `쉼표 없이 보여준다`() {
        val start = today.minusDays(1233)
        assertEquals("1234일", DayCalc.format(start, today, true, DateStyle.DAYS))
    }

    @Test
    fun `일 수는 하루씩 늘어난다`() {
        val start = LocalDate.of(2026, 1, 1)
        val a = DayCalc.count(start, LocalDate.of(2026, 11, 30), true)
        val b = DayCalc.count(start, LocalDate.of(2026, 12, 1), true)
        assertEquals(1, b - a)
    }

    @Test
    fun `년 개월 일은 0인 단위를 빼고 자릿수를 맞추지 않는다`() {
        assertEquals("2년 3개월 7일", DayCalc.format(LocalDate.of(2024, 8, 24), today, true, DateStyle.YMD))
        assertEquals("5개월", DayCalc.format(LocalDate.of(2026, 6, 30), today.minusDays(0), false, DateStyle.YMD))
        assertEquals("1년 1일", DayCalc.format(LocalDate.of(2025, 11, 30), today, true, DateStyle.YMD))
        assertEquals("1일", DayCalc.format(today, today, true, DateStyle.YMD))
        assertEquals("0일", DayCalc.format(today, today, false, DateStyle.YMD))
    }

    @Test
    fun `시작일 전이면 남은 날을 보여준다`() {
        assertEquals("D-3", DayCalc.format(today.plusDays(3), today, true, DateStyle.DAYS))
        assertEquals("D-3", DayCalc.format(today.plusDays(3), today, true, DateStyle.YMD))
    }

    @Test
    fun `매해 기념일 판정`() {
        val start = LocalDate.of(2024, 8, 24)
        assertTrue(DayCalc.isAnniversaryToday(start, LocalDate.of(2026, 8, 24)))
        assertFalse(DayCalc.isAnniversaryToday(start, LocalDate.of(2024, 8, 24)))
        assertFalse(DayCalc.isAnniversaryToday(start, LocalDate.of(2026, 8, 25)))
    }

    @Test
    fun `다가오는 기념일 날짜`() {
        val start = LocalDate.of(2024, 12, 24)
        assertEquals(LocalDate.of(2026, 12, 24), DayCalc.nextAnniversary(start, LocalDate.of(2026, 11, 30)))
        assertEquals(LocalDate.of(2026, 12, 24), DayCalc.nextAnniversary(start, LocalDate.of(2026, 12, 24)))
        assertEquals(LocalDate.of(2027, 12, 24), DayCalc.nextAnniversary(start, LocalDate.of(2026, 12, 25)))
        // 시작일이 아직 안 왔으면 시작일 자신
        assertEquals(LocalDate.of(2027, 1, 5), DayCalc.nextAnniversary(LocalDate.of(2027, 1, 5), LocalDate.of(2026, 11, 30)))
        // 2월 29일은 평년엔 28일
        assertEquals(LocalDate.of(2027, 2, 28), DayCalc.nextAnniversary(LocalDate.of(2024, 2, 29), LocalDate.of(2026, 12, 1)))
    }

    @Test
    fun `2월 29일은 평년엔 28일에 챙긴다`() {
        val start = LocalDate.of(2024, 2, 29)
        assertTrue(DayCalc.isAnniversaryToday(start, LocalDate.of(2026, 2, 28)))
        assertTrue(DayCalc.isAnniversaryToday(start, LocalDate.of(2028, 2, 29)))
        assertFalse(DayCalc.isAnniversaryToday(start, LocalDate.of(2028, 2, 28)))
    }
}
