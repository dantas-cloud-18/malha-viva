package br.malhaviva.core.data.net

import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import java.io.IOException

class HealthProbeTest {
    private val base = "https://a.trycloudflare.com/"

    @Test
    fun recordsStatusAndCallsHealthEndpoint() =
        runBlocking {
            var url = ""
            val probe =
                HealthProbe({ req ->
                    url = req.url
                    HttpResponse(200, """{"status":"ok"}""")
                }, { base }, { 42L })
            assertNull(probe.last)
            val status = probe.check()
            assertEquals("https://a.trycloudflare.com/v1/health", url)
            assertTrue(status.ok)
            assertEquals(status, probe.last)
        }

    @Test
    fun recordsNetworkFailureWithoutThrowing() =
        runBlocking {
            val probe = HealthProbe({ throw IOException("sem rede") }, { base }, { 7L })
            val status = probe.check()
            assertFalse(status.ok)
            assertNull(status.httpStatus)
            assertEquals("IOException", status.failure)
        }

    @Test
    fun describesEachCase() {
        val time = { _: Long -> "15:42:10" }
        assertEquals("ainda não testado", null.describe(time))
        assertEquals("200 (OK) às 15:42:10", HealthStatus(1, 200, null).describe(time))
        assertEquals("530 às 15:42:10", HealthStatus(1, 530, null).describe(time))
        assertEquals("sem resposta (IOException) às 15:42:10", HealthStatus(1, null, "IOException").describe(time))
    }
}
