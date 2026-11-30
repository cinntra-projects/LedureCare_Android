package com.cinntra.ledurecare.feature.admin

import com.cinntra.ledurecare.core.common.AppResult
import com.cinntra.ledurecare.core.network.NetworkModule
import com.cinntra.ledurecare.feature.admin.data.SlaApi
import com.cinntra.ledurecare.feature.admin.data.SlaRepositoryImpl
import com.cinntra.ledurecare.feature.admin.data.SlaUpdateItem
import com.cinntra.ledurecare.feature.admin.data.SlaUpdateRequest
import com.cinntra.ledurecare.feature.admin.domain.SlaSetting
import com.cinntra.ledurecare.feature.admin.ui.SlaUiState
import io.mockk.coEvery
import io.mockk.coVerify
import io.mockk.mockk
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Test

class SlaTest {

    private val json = NetworkModule.provideJson()

    private val answer = """
        {"status": 200, "message": "Success", "data": [
          {"id": 1, "status": "coord", "status_label": "Pending at service coordinator", "sla_days": 1, "is_active": true},
          {"id": 2, "status": "transit", "status_label": "In transit", "sla_days": 2, "is_active": true},
          {"id": 3, "status": "wh", "status_label": "Pending at warehouse", "sla_days": 1, "is_active": true},
          {"id": 4, "status": "admin_approval", "status_label": "Pending admin approval", "sla_days": 1, "is_active": true},
          {"id": 5, "status": "acc", "status_label": "Pending at accounts", "sla_days": 4, "is_active": true},
          {"id": 7, "status": "cn", "status_label": "Credit note created", "sla_days": 0, "is_active": true}],
         "errors": {}}
    """.trimIndent()

    @Test
    fun `the SLA answer is read and the screen shows the five stages in the design's order`() = runTest {
        val api = mockk<SlaApi>()
        coEvery { api.getSla() } returns json.parseToJsonElement(answer)

        val settings = (SlaRepositoryImpl(api, json, Dispatchers.Unconfined).getSla() as AppResult.Success).data
        assertEquals(6, settings.size)

        val stages = SlaUiState(isLoading = false, settings = settings).stages
        assertEquals(listOf("coord", "wh", "transit", "admin_approval", "acc"), stages.map { it.key })
        assertEquals(listOf(1, 2, 3, 4, 5), stages.map { it.number })
        assertEquals(listOf(1, 1, 2, 1, 4), stages.map { it.days })
    }

    @Test
    fun `saving sends every stage, the hidden one too`() = runTest {
        val api = mockk<SlaApi>()
        coEvery { api.updateSla(any()) } returns json.parseToJsonElement(answer)
        val settings = listOf(SlaSetting("coord", "x", 1), SlaSetting("transit", "y", 2), SlaSetting("cn", "z", 0))

        SlaRepositoryImpl(api, json, Dispatchers.Unconfined).updateSla(settings)

        coVerify {
            api.updateSla(SlaUpdateRequest(listOf(SlaUpdateItem("coord", 1), SlaUpdateItem("transit", 2), SlaUpdateItem("cn", 0))))
        }
        assertEquals(
            """{"items":[{"status":"coord","sla_days":1},{"status":"cn","sla_days":0}]}""",
            json.encodeToString(SlaUpdateRequest.serializer(), SlaUpdateRequest(listOf(SlaUpdateItem("coord", 1), SlaUpdateItem("cn", 0)))),
        )
    }
}
