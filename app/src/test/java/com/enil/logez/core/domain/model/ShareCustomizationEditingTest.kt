package com.enil.logez.core.domain.model

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class ShareCustomizationEditingTest {
    private val strength = ShareTemplateRegistry.defaultChoice(WorkoutKind.STRENGTH).customization

    @Test
    fun `changing background or text tone changes only that option`() {
        val lime = strength.withBackground(ShareBackground.LIME)
        assertEquals(ShareBackground.LIME, lime.background)
        assertEquals(strength.copy(background = ShareBackground.LIME), lime)

        val dark = strength.withTextTone(ShareTextTone.DARK)
        assertEquals(strength.copy(textTone = ShareTextTone.DARK), dark)
    }

    @Test
    fun `toggling a metric removes it when on and adds it back when off`() {
        val off = strength.withMetricToggled(ShareMetric.SETS)
        assertFalse(ShareMetric.SETS in off.metrics)
        assertEquals(strength.metrics - ShareMetric.SETS, off.metrics)

        val on = off.withMetricToggled(ShareMetric.SETS)
        assertEquals(strength, on)
    }

    @Test
    fun `toggling a detail removes it when on and adds it back when off`() {
        // Start time is the one detail that is off by default.
        assertFalse(ShareDetail.START_TIME in strength.details)
        val on = strength.withDetailToggled(ShareDetail.START_TIME)
        assertTrue(ShareDetail.START_TIME in on.details)
        assertEquals(strength, on.withDetailToggled(ShareDetail.START_TIME))
    }

    @Test
    fun `number metric can be changed`() {
        assertEquals(ShareMetric.REPS, strength.withNumberMetric(ShareMetric.REPS).numberMetric)
    }

    @Test
    fun `only the clear background offers a text tone`() {
        assertTrue(ShareBackground.CLEAR.usesTextTone())
        assertFalse(ShareBackground.DARK.usesTextTone())
        assertFalse(ShareBackground.LIME.usesTextTone())
        assertFalse(ShareBackground.LIGHT.usesTextTone())
    }

    @Test
    fun `reset restores the defaults for the kind but keeps the chosen template`() {
        val tweaked =
            ShareTemplateChoice(
                template = ShareTemplate.GLASS,
                customization =
                    strength
                        .withBackground(ShareBackground.CLEAR)
                        .withTextTone(ShareTextTone.DARK)
                        .withMetricToggled(ShareMetric.VOLUME)
                        .withDetailToggled(ShareDetail.START_TIME),
            )

        val reset = tweaked.withDefaultCustomization(WorkoutKind.STRENGTH)

        assertEquals(ShareTemplate.GLASS, reset.template)
        assertEquals(strength, reset.customization)
    }

    @Test
    fun `reset uses the defaults of the workout kind it is given`() {
        val gpsDefaults = ShareTemplateRegistry.defaultChoice(WorkoutKind.GPS_TRACKED).customization
        val reset = ShareTemplateChoice(ShareTemplate.STACK, strength).withDefaultCustomization(WorkoutKind.GPS_TRACKED)
        assertEquals(gpsDefaults, reset.customization)
    }
}
