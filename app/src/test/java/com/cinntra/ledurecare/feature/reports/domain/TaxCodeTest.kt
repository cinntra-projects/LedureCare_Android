package com.cinntra.ledurecare.feature.reports.domain

import com.cinntra.ledurecare.core.network.NetworkModule
import com.cinntra.ledurecare.feature.reports.data.toBillToState
import com.cinntra.ledurecare.feature.reports.data.toDealerBilling
import com.cinntra.ledurecare.feature.reports.data.WarehouseAddressDto
import com.cinntra.ledurecare.feature.reports.data.taxState
import com.cinntra.ledurecare.feature.reports.data.locationCity
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class TaxCodeTest {
    private val json = NetworkModule.provideJson()

    @Test
    fun `the same state gives CGST and another state gives IGST, with the rate from gst`() {
        assertEquals("CGST18", taxCodeFor("Haryana", "HR", "18"))
        assertEquals("CGST18", taxCodeFor("Bihar", "BH", "18"))
        assertEquals("IGST18", taxCodeFor("Tamil Nadu", "HR", "18"))
        assertEquals("IGST0", taxCodeFor("Tamil Nadu", "HR", ""))
        assertEquals("IGST5", taxCodeFor("Tamil Nadu", "HR", "5.00"))
    }

    @Test
    fun `no tax code while a state is not known`() {
        assertNull(taxCodeFor("", "HR", "18"))
        assertNull(taxCodeFor("Haryana", null, "18"))
        assertNull(taxCodeFor("Haryana", " ", "18"))
    }

    @Test
    fun `state names and codes match whatever their case`() {
        assertTrue(sameState("Uttar Pradesh", "up"))
        assertTrue(sameState("West Bengal", "WB"))
        assertTrue(sameState("Odisha", "OR"))
        assertTrue(!sameState("Delhi", "HR"))
        assertTrue(sameState("Some Place", "some place")) // unknown names are compared as they are
    }

    @Test
    fun `the warehouse state is the corporate state, else the dispatch state`() {
        assertEquals("Punjab", WarehouseAddressDto(corporateState = "Punjab", dispatchState = "Bihar").taxState())
        assertEquals("Bihar", WarehouseAddressDto(corporateState = "", dispatchState = "Bihar").taxState())
        assertEquals("Maharashtra", WarehouseAddressDto(dispatchState = "Maharashtra").taxState())
        assertEquals("", WarehouseAddressDto().taxState())
    }

    @Test
    fun `the Bill To state is read from the business partner answer`() {
        val answer = json.parseToJsonElement(
            """{"message": "Success", "status": 200, "data": [{"CardCode": "6224", "CardName": "Arora",
                "BPAddresses": [{"AddressType": "bo_ShipTo", "State": "DL"}, {"AddressType": "bo_BillTo", "State": "HR", "City": "Jhajjar"}]}]}"""
        )
        assertEquals("HR", answer.toBillToState(json))
        assertNull(json.parseToJsonElement("""{"data": [{"CardCode": "x", "BPAddresses": [{"AddressType": "bo_BillTo", "State": "None"}]}]}""").toBillToState(json))
    }

    @Test
    fun `the SAP location code is the condition number and the city letter`() {
        assertEquals("131-P", sapLocationCode("Patna", "Defective"))
        assertEquals("132-N", sapLocationCode("noida", "Out of Warranty"))
        assertEquals("133-K", sapLocationCode(" Kolkata ", "Packed Return")) // "packed" is found inside the text
        assertEquals("134-M", sapLocationCode("Pune", "Used"))
        assertEquals("134-J", sapLocationCode("Jaipur", "USED"))
        assertEquals("131-L", sapLocationCode("Lucknow", "defective"))
    }

    @Test
    fun `no SAP location code when the city or the condition is not in the lists`() {
        assertNull(sapLocationCode("Chennai", "Used"))
        assertNull(sapLocationCode("Patna", "Transit Damage"))
        assertNull(sapLocationCode("", "Used"))
        assertNull(sapLocationCode("Patna", ""))
    }

    @Test
    fun `the warehouse city is the dispatch city, else the corporate city`() {
        assertEquals("Patna", WarehouseAddressDto(dispatchCity = "Patna", corporateCity = "Delhi").locationCity())
        assertEquals("Delhi", WarehouseAddressDto(dispatchCity = "", corporateCity = "Delhi").locationCity())
        assertEquals("", WarehouseAddressDto().locationCity())
    }

    @Test
    fun `the dealer's DiscountPercent comes with the Bill To state, number or text, and is null when missing`() {
        fun billing(extra: String) = json.parseToJsonElement(
            """{"data": [{"CardCode": "6224", "BPAddresses": [{"AddressType": "bo_BillTo", "State": "HR"}]$extra}]}"""
        ).toDealerBilling(json)

        assertEquals(DealerBilling("HR", "5"), billing(""","DiscountPercent":"5""""))
        assertEquals(DealerBilling("HR", "2.5"), billing(""","DiscountPercent":2.5"""))
        assertEquals(DealerBilling("HR", null), billing(""","DiscountPercent":null"""))
        assertEquals(DealerBilling("HR", null), billing(""))
    }
}
