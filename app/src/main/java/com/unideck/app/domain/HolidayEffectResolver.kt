package com.unideck.app.domain

import java.time.LocalDate

enum class HolidayEffectType {
    NONE,
    NEW_YEAR_FIREWORKS,
    HOLI_GULAL,
    DIWALI_DIYAS,
    CHRISTMAS_SNOW,
    PATRIOTIC_CONFETTI
}

/**
 * Holiday visual effects and festival banners have been removed so named holidays
 * stay clean and distraction-free.
 */
object HolidayEffectResolver {

    @Suppress("UNUSED_PARAMETER")
    fun resolve(
        date: LocalDate,
        customHolidayName: String? = null
    ): HolidayEffectType = HolidayEffectType.NONE

    @Suppress("UNUSED_PARAMETER")
    fun resolveGreetingLabel(
        date: LocalDate,
        customHolidayName: String? = null,
        effectType: HolidayEffectType = HolidayEffectType.NONE
    ): String? = null
}
