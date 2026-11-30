package com.cinntra.ledurecare.feature.reports.data

import com.cinntra.ledurecare.core.common.AppResult
import com.cinntra.ledurecare.core.network.NetworkModule
import com.cinntra.ledurecare.feature.reports.domain.DispatchInput
import io.mockk.coEvery
import io.mockk.coVerify
import io.mockk.mockk
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.test.runTest
import kotlinx.serialization.json.JsonNull
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import java.time.Clock
import java.time.LocalDate

class DispatchTest {

    private val json = NetworkModule.provideJson()

    @Test
    fun `the dispatch body has the keys the server expects`() {
        assertEquals(
            """{"lr_no":"LR123455","transporter_name":"transport name","pickup_date":"2026-11-27","remarks":"test remark"}""",
            json.encodeToString(DispatchRequest.serializer(), DispatchRequest("LR123455", "transport name", "2026-11-27", "test remark")),
        )
    }

    @Test
    fun `a dispatch without images only calls the dispatch endpoint`() = runTest {
        val api = mockk<ReturnsApi>()
        coEvery { api.dispatchReturn(any(), any()) } returns JsonNull
        val repo = DliRepositoryImpl(api, json, Clock.systemUTC(), mockk(relaxed = true), Dispatchers.Unconfined)

        val result = repo.submitDispatch(27, DispatchInput(" transport name ", "LR123455", LocalDate.of(2026, 11, 27), "test remark"))

        assertTrue(result is AppResult.Success)
        coVerify { api.dispatchReturn(27, DispatchRequest("LR123455", "transport name", "2026-11-27", "test remark")) }
        coVerify(exactly = 0) { api.addAttachments(any(), any()) }
    }

    @Test
    fun `mark delivered sends the remarks`() = runTest {
        assertEquals(
            """{"remarks":"test remarks"}""",
            json.encodeToString(MarkDeliveredRequest.serializer(), MarkDeliveredRequest("test remarks")),
        )
        val api = mockk<ReturnsApi>()
        coEvery { api.markDelivered(any(), any()) } returns JsonNull
        val repo = DliRepositoryImpl(api, json, Clock.systemUTC(), mockk(relaxed = true), Dispatchers.Unconfined)

        assertTrue(repo.markDelivered(27, " test remarks ") is AppResult.Success)
        coVerify { api.markDelivered(27, MarkDeliveredRequest("test remarks")) }
    }

    @Test
    fun `the admin decision sends the action and the remarks`() = runTest {
        assertEquals(
            """{"action":"approve","remarks":"test"}""",
            json.encodeToString(AdminDecisionRequest.serializer(), AdminDecisionRequest("approve", "test")),
        )
        val api = mockk<ReturnsApi>()
        coEvery { api.adminDecision(any(), any()) } returns JsonNull
        val repo = DliRepositoryImpl(api, json, Clock.systemUTC(), mockk(relaxed = true), Dispatchers.Unconfined)

        assertTrue(repo.submitAdminDecision(55, true, " test ") is AppResult.Success)
        assertTrue(repo.submitAdminDecision(55, false, "no") is AppResult.Success)

        coVerify { api.adminDecision(55, AdminDecisionRequest("approve", "test")) }
        coVerify { api.adminDecision(55, AdminDecisionRequest("reject", "no")) }
    }
}
