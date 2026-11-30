package com.cinntra.ledurecare.feature.reports.ui

import org.junit.Assert.assertEquals
import org.junit.Test

class MoneyFormatTest {
    @Test
    fun `amounts and percentages are shown as on the web`() {
        assertEquals("₹864", money("864.0"))
        assertEquals("₹86.4", money("86.4"))
        assertEquals("₹777.6", money("777.60"))
        assertEquals("₹480", money("480.00"))
        assertEquals("10%", percent("10.0"))
        assertEquals("", money(""))
    }
}
