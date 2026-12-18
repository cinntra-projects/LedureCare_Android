package com.cinntra.ledurecare.feature.reports.data

import com.cinntra.ledurecare.core.network.NetworkModule
import com.cinntra.ledurecare.feature.reports.domain.SapStatus
import org.junit.Assert.assertEquals
import org.junit.Test
import java.time.LocalDate

class SapStatusTest {

    private val json = NetworkModule.provideJson()

    private fun status(field: String): SapStatus {
        val body = """{"id": 1, "dli_no": "D1", "status": "sap", "bp_code": "9" $field}"""
        return json.decodeFromString(ReturnListDto.serializer(), body).toDomain(LocalDate.of(2026, 12, 18))!!.sapStatus
    }

    @Test
    fun `1 is yes, 0 is no and an empty text is N-A, whether it arrives as text or as a number`() {
        assertEquals(SapStatus.Yes, status(""","sap_push_status": "1""""))
        assertEquals(SapStatus.No, status(""","sap_push_status": "0""""))
        assertEquals(SapStatus.Yes, status(""","sap_push_status": 1"""))
        assertEquals(SapStatus.No, status(""","sap_push_status": 0"""))
        assertEquals(SapStatus.NotAvailable, status(""","sap_push_status": """""))
        assertEquals(SapStatus.NotAvailable, status(""))
        assertEquals(SapStatus.NotAvailable, status(""","sap_push_status": null"""))
    }

    @Test
    fun `true and false still work, and any other text is N-A`() {
        assertEquals(SapStatus.Yes, status(""","sap_push_status": true"""))
        assertEquals(SapStatus.No, status(""","sap_push_status": false"""))
        assertEquals(SapStatus.NotAvailable, status(""","sap_push_status": "2""""))
    }
}
