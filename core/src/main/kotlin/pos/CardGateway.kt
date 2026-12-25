package pos
import com.devsstream.terminal.LegacyCardTerminal
import kotlinx.coroutines.*

sealed interface CardResult {
    data class Approved(val authCode: String?) : CardResult
    data class Declined(val reason: String) : CardResult
    data object Unknown : CardResult
}

class CardGateway(private val terminal: LegacyCardTerminal, private val timeoutMs: Long = 15_000) {
    /** Persist ref as STARTED before calling. Call only once per ref; after a restart use recover(). */
    suspend fun charge(amountPoisha: Long, ref: String): CardResult {
        check(terminal.attempts(ref) == 0) { "Already charged: use recover()" }
        val result = CompletableDeferred<CardResult>() // a second complete() is ignored
        terminal.charge(amountPoisha, ref, object : LegacyCardTerminal.Callback {
            override fun onApproved(authCode: String) { result.complete(CardResult.Approved(authCode)) }
            override fun onDeclined(reason: String) { result.complete(CardResult.Declined(reason)) }
        })
        return withTimeoutOrNull(timeoutMs) { result.await() } ?: recover(ref)
    }

    /** Never charges. NOT_FOUND stays Unknown: the simulator forgets everything on process death. */
    fun recover(ref: String): CardResult = when (terminal.queryStatus(ref)) {
        "APPROVED" -> CardResult.Approved(null)
        "DECLINED" -> CardResult.Declined("DECLINED")
        else -> CardResult.Unknown
    }
}
