package com.neurallite.app.sundial

import java.time.LocalTime

/**
 * Time-of-day phases for the Attention Sundial adaptive launcher icon.
 *
 * - [MORNING]: 05:00-10:59 (Cold Start)
 * - [MIDDAY]:  11:00-16:59 (Peak Inference — default manifest-enabled alias)
 * - [EVENING]: 17:00-20:59 (Context Wind-down)
 * - [NIGHT]:   21:00-04:59 (Standby / Consolidation)
 */
enum class SundialPhase(
    val aliasSimpleName: String,
    val defaultEnabledInManifest: Boolean,
) {
    MORNING(".MainActivityMorning", defaultEnabledInManifest = false),
    MIDDAY(".MainActivityMidday", defaultEnabledInManifest = true),
    EVENING(".MainActivityEvening", defaultEnabledInManifest = false),
    NIGHT(".MainActivityNight", defaultEnabledInManifest = false);

    companion object {
        fun forTime(time: LocalTime): SundialPhase = forHour(time.hour)

        fun forHour(hour: Int): SundialPhase {
            require(hour in 0..23) { "Hour must be in 0..23, got $hour" }
            return when (hour) {
                in 5..10 -> MORNING
                in 11..16 -> MIDDAY
                in 17..20 -> EVENING
                else -> NIGHT
            }
        }
    }
}
