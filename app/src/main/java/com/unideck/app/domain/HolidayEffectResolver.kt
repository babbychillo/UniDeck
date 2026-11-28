package com.unideck.app.domain

import java.time.LocalDate
import java.time.Month

enum class HolidayEffectType {
    NONE,
    NEW_YEAR_FIREWORKS,
    HOLI_GULAL,
    DIWALI_DIYAS,
    CHRISTMAS_SNOW,
    PATRIOTIC_CONFETTI
}

/**
 * 100% offline festive effect resolver combining fixed international/national dates,
 * a 2026–2035 Indian lunar festival table for Holi & Diwali, and keyword matching
 * against custom user-named holidays.
 */
object HolidayEffectResolver {

    // Main festival dates (Dhulandi / Holi color day) for 2026–2035
    private val HOLI_DATES: Set<LocalDate> = setOf(
        LocalDate.of(2026, Month.MARCH, 4),
        LocalDate.of(2027, Month.MARCH, 22),
        LocalDate.of(2028, Month.MARCH, 11),
        LocalDate.of(2029, Month.MARCH, 1),
        LocalDate.of(2030, Month.MARCH, 20),
        LocalDate.of(2031, Month.MARCH, 9),
        LocalDate.of(2032, Month.MARCH, 27),
        LocalDate.of(2033, Month.MARCH, 16),
        LocalDate.of(2034, Month.MARCH, 5),
        LocalDate.of(2035, Month.MARCH, 24)
    )

    // Main Diwali (Lakshmi Puja) dates for 2026–2035
    private val DIWALI_DATES: Set<LocalDate> = setOf(
        LocalDate.of(2026, Month.NOVEMBER, 8),
        LocalDate.of(2027, Month.OCTOBER, 29),
        LocalDate.of(2028, Month.OCTOBER, 17),
        LocalDate.of(2029, Month.NOVEMBER, 5),
        LocalDate.of(2030, Month.OCTOBER, 26),
        LocalDate.of(2031, Month.NOVEMBER, 14),
        LocalDate.of(2032, Month.NOVEMBER, 2),
        LocalDate.of(2033, Month.OCTOBER, 22),
        LocalDate.of(2034, Month.NOVEMBER, 10),
        LocalDate.of(2035, Month.OCTOBER, 30)
    )

    fun resolve(
        date: LocalDate,
        customHolidayName: String? = null
    ): HolidayEffectType {
        // 1. Custom holiday name keywords take priority so user-marked festivals always sparkle
        val normalized = customHolidayName?.trim()?.lowercase().orEmpty()
        if (normalized.isNotEmpty()) {
            when {
                normalized.contains("holi") -> return HolidayEffectType.HOLI_GULAL
                normalized.contains("diwali") || normalized.contains("deepavali") -> return HolidayEffectType.DIWALI_DIYAS
                normalized.contains("christmas") || normalized.contains("xmas") -> return HolidayEffectType.CHRISTMAS_SNOW
                normalized.contains("new year") -> return HolidayEffectType.NEW_YEAR_FIREWORKS
                normalized.contains("republic day") || normalized.contains("independence day") -> return HolidayEffectType.PATRIOTIC_CONFETTI
            }
        }

        // 2. Fixed calendar dates
        when {
            date.month == Month.JANUARY && date.dayOfMonth == 1 -> return HolidayEffectType.NEW_YEAR_FIREWORKS
            date.month == Month.JANUARY && date.dayOfMonth == 26 -> return HolidayEffectType.PATRIOTIC_CONFETTI
            date.month == Month.AUGUST && date.dayOfMonth == 15 -> return HolidayEffectType.PATRIOTIC_CONFETTI
            date.month == Month.DECEMBER && date.dayOfMonth == 25 -> return HolidayEffectType.CHRISTMAS_SNOW
        }

        // 3. Offline lunar festival lookup (2026–2035)
        if (date in HOLI_DATES) return HolidayEffectType.HOLI_GULAL
        if (date in DIWALI_DATES) return HolidayEffectType.DIWALI_DIYAS

        return HolidayEffectType.NONE
    }

    fun resolveGreetingLabel(
        date: LocalDate,
        customHolidayName: String? = null,
        effectType: HolidayEffectType = resolve(date, customHolidayName)
    ): String? {
        return when (effectType) {
            HolidayEffectType.NONE -> null
            HolidayEffectType.DIWALI_DIYAS -> "Happy Diwali! \uD83E\uDE94"
            HolidayEffectType.HOLI_GULAL -> "Happy Holi! \uD83C\uDFA8"
            HolidayEffectType.NEW_YEAR_FIREWORKS -> "Happy New Year! \uD83C\uDF86"
            HolidayEffectType.CHRISTMAS_SNOW -> "Merry Christmas! \uD83C\uDF84"
            HolidayEffectType.PATRIOTIC_CONFETTI -> {
                val normalized = customHolidayName?.trim()?.lowercase().orEmpty()
                val isRepublic = normalized.contains("republic") ||
                    (normalized.isEmpty() && date.month == Month.JANUARY && date.dayOfMonth == 26)
                if (isRepublic) {
                    "Happy Republic Day! \uD83C\uDDEE\uD83C\uDDF3"
                } else {
                    "Happy Independence Day! \uD83C\uDDEE\uD83C\uDDF3"
                }
            }
        }
    }
}
