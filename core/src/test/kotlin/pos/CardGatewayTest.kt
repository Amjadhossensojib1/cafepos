package pos

import com.devsstream.terminal.LegacyCardTerminal
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class CardGatewayTest {
    private val terminal = LegacyCardTerminal()
    private val gateway = CardGateway(terminal)

    @Test fun tc11_declined() = runBlocking {
        val result = gateway.charge(101300L, "ref-11")
        assertEquals(CardResult.Declined("INSUFFICIENT_FUNDS"), result)
    }

    @Test fun tc12_lostCallback_usesQueryStatus() = runBlocking {
        val result = gateway.charge(107700L, "ref-12")
        assertTrue(result is CardResult.Approved)
        assertEquals(1, terminal.attempts("ref-12"))
    }

    @Test fun tc13_duplicateCallback_chargesOnce() = runBlocking {
        val result = gateway.charge(105500L, "ref-13")
        Thread.sleep(2_000) // wait for the second callback
        assertTrue(result is CardResult.Approved)
        assertEquals(1, terminal.attempts("ref-13"))
    }
}