package com.neurallite.app.sundial

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import java.time.LocalTime

class AttentionSundialTest {

    @Test
    fun `forTime maps boundary timestamps to expected sundial phases`() {
        assertEquals(SundialPhase.NIGHT, SundialPhase.forTime(LocalTime.of(0, 0)))
        assertEquals(SundialPhase.NIGHT, SundialPhase.forTime(LocalTime.of(4, 59)))
        assertEquals(SundialPhase.MORNING, SundialPhase.forTime(LocalTime.of(5, 0)))
        assertEquals(SundialPhase.MORNING, SundialPhase.forTime(LocalTime.of(10, 59)))
        assertEquals(SundialPhase.MIDDAY, SundialPhase.forTime(LocalTime.of(11, 0)))
        assertEquals(SundialPhase.MIDDAY, SundialPhase.forTime(LocalTime.of(16, 59)))
        assertEquals(SundialPhase.EVENING, SundialPhase.forTime(LocalTime.of(17, 0)))
        assertEquals(SundialPhase.EVENING, SundialPhase.forTime(LocalTime.of(20, 59)))
        assertEquals(SundialPhase.NIGHT, SundialPhase.forTime(LocalTime.of(21, 0)))
        assertEquals(SundialPhase.NIGHT, SundialPhase.forTime(LocalTime.of(23, 59)))
    }

    @Test
    fun `applyPhaseWithGateway is a no-op when target alias is already solely enabled`() {
        val states = mutableMapOf(
            SundialPhase.MORNING to false,
            SundialPhase.MIDDAY to true,
            SundialPhase.EVENING to false,
            SundialPhase.NIGHT to false,
        )
        val operations = mutableListOf<Pair<SundialPhase, Boolean>>()

        val changed = AttentionSundialManager.applyPhaseWithGateway(
            targetPhase = SundialPhase.MIDDAY,
            gateway = object : AttentionSundialManager.AliasGateway {
                override fun isEnabled(phase: SundialPhase): Boolean = states[phase] == true
                override fun setEnabled(phase: SundialPhase, enabled: Boolean) {
                    operations.add(phase to enabled)
                    states[phase] = enabled
                }
            }
        )

        assertFalse(changed)
        assertTrue(operations.isEmpty())
    }

    @Test
    fun `applyPhaseWithGateway enables new alias before disabling old alias`() {
        val states = mutableMapOf(
            SundialPhase.MORNING to false,
            SundialPhase.MIDDAY to true,
            SundialPhase.EVENING to false,
            SundialPhase.NIGHT to false,
        )
        val operations = mutableListOf<Pair<SundialPhase, Boolean>>()

        val changed = AttentionSundialManager.applyPhaseWithGateway(
            targetPhase = SundialPhase.EVENING,
            gateway = object : AttentionSundialManager.AliasGateway {
                override fun isEnabled(phase: SundialPhase): Boolean = states[phase] == true
                override fun setEnabled(phase: SundialPhase, enabled: Boolean) {
                    operations.add(phase to enabled)
                    states[phase] = enabled
                }
            }
        )

        assertTrue(changed)
        assertEquals(
            listOf(
                SundialPhase.EVENING to true,
                SundialPhase.MIDDAY to false,
            ),
            operations
        )
        assertEquals(true, states[SundialPhase.EVENING])
        assertEquals(false, states[SundialPhase.MIDDAY])
    }
}
