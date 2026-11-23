package com.cinntra.ledurecare.feature.audit.domain

import com.cinntra.ledurecare.core.session.AccessTokenProvider
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class ChallanUrlTest {

    private fun tokens(value: String?) = object : AccessTokenProvider {
        override suspend fun token() = value
    }

    @Test
    fun `the challan page is the server, the return id and the user's token`() {
        assertEquals("http://host:8107/challan/51?token=a.b.c", challanUrl("http://host:8107/", 51, "a.b.c"))
        assertEquals("http://host:8107/challan/51?token=a.b.c", challanUrl("http://host:8107", 51, "a.b.c"))
    }

    @Test
    fun `the token is read from the session when the url is built`() = runTest {
        assertEquals(
            "http://host:8107/challan/7?token=tok",
            GetChallanUrlUseCase(tokens("tok")).invoke(7, "http://host:8107/"),
        )
    }

    @Test
    fun `without a session there is no url`() = runTest {
        assertNull(GetChallanUrlUseCase(tokens(null)).invoke(7, "http://host:8107/"))
        assertNull(GetChallanUrlUseCase(tokens("")).invoke(7, "http://host:8107/"))
    }
}
