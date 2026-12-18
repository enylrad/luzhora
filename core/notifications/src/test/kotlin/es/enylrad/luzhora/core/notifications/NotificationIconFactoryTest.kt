package es.enylrad.luzhora.core.notifications

import org.junit.Assert.assertEquals
import org.junit.Test

class NotificationIconFactoryTest {

    @Test
    fun formatPriceCentsLabelRoundsAndCompactsValues() {
        assertEquals("0c", formatPriceCentsLabel(0.004))
        assertEquals("9c", formatPriceCentsLabel(0.089))
        assertEquals("14c", formatPriceCentsLabel(0.144))
        assertEquals("15c", formatPriceCentsLabel(0.146))
        assertEquals("99c", formatPriceCentsLabel(0.994))
        assertEquals("100", formatPriceCentsLabel(0.996))
        assertEquals("105", formatPriceCentsLabel(1.052))
        assertEquals("0c", formatPriceCentsLabel(-0.02))
    }
}
