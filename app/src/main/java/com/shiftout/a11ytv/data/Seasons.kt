package com.shiftout.a11ytv.data

import com.shiftout.a11ytv.ui.theme.A11yPalette
import java.time.DayOfWeek
import java.time.LocalDate
import java.time.temporal.TemporalAdjusters

/**
 * Which theme the Seasonal option shows on a given day.
 *
 * Holidays win over seasons, in this order:
 *  - December: Christmas. October: Halloween. February: Valentine's Day.
 *  - March 14-17: Saint Patrick's Day.
 *  - Easter week: the Monday before Easter Sunday through Easter Monday (Western Easter).
 *  - GAAD week: Monday to Sunday around Global Accessibility Awareness Day, the third
 *    Thursday of May.
 * Otherwise the season (northern-hemisphere months): Winter (Jan), Spring (Mar-May),
 * Summer (Jun-Aug), Autumn (Sep, Nov).
 */
object Seasons {

    fun themeFor(date: LocalDate): A11yPalette {
        val year = date.year
        val easter = easterSunday(year)
        val gaad = gaadDay(year)
        return when {
            date.monthValue == 12 -> A11yPalette.CHRISTMAS
            date.monthValue == 10 -> A11yPalette.HALLOWEEN
            date.monthValue == 2 -> A11yPalette.VALENTINE
            date.monthValue == 3 && date.dayOfMonth in 14..17 -> A11yPalette.ST_PATRICK
            date in easter.minusDays(6)..easter.plusDays(1) -> A11yPalette.EASTER
            date in gaad.minusDays(3)..gaad.plusDays(3) -> A11yPalette.GAAD
            date.monthValue in 3..5 -> A11yPalette.SPRING
            date.monthValue in 6..8 -> A11yPalette.SUMMER
            date.monthValue in 9..11 -> A11yPalette.AUTUMN
            else -> A11yPalette.WINTER
        }
    }

    /** Global Accessibility Awareness Day: the third Thursday of May. */
    fun gaadDay(year: Int): LocalDate =
        LocalDate.of(year, 5, 1).with(TemporalAdjusters.dayOfWeekInMonth(3, DayOfWeek.THURSDAY))

    /** Western (Gregorian) Easter Sunday, by the anonymous Gregorian algorithm. */
    fun easterSunday(year: Int): LocalDate {
        val a = year % 19
        val b = year / 100
        val c = year % 100
        val d = b / 4
        val e = b % 4
        val f = (b + 8) / 25
        val g = (b - f + 1) / 3
        val h = (19 * a + b - d - g + 15) % 30
        val i = c / 4
        val k = c % 4
        val l = (32 + 2 * e + 2 * i - h - k) % 7
        val m = (a + 11 * h + 22 * l) / 451
        val month = (h + l - 7 * m + 114) / 31
        val day = ((h + l - 7 * m + 114) % 31) + 1
        return LocalDate.of(year, month, day)
    }
}
