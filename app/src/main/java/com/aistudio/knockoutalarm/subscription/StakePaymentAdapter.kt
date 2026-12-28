package com.aistudio.knockoutalarm.subscription

import com.aistudio.knockoutalarm.model.StakeDestination
import com.aistudio.knockoutalarm.model.StakeReason

/**
 * Result of attempting to record or charge a missed-alarm stake pledge.
 */
sealed class StakeChargeResult {
    data class LoggedLocalPledge(
        val amountCents: Int,
        val destination: StakeDestination,
        val message: String
    ) : StakeChargeResult()

    data class BackendCharged(
        val providerReference: String,
        val amountCents: Int
    ) : StakeChargeResult()

    data class Error(val message: String) : StakeChargeResult()
}

/**
 * Clean payment boundary so real Stripe billing with explicit cardholder mandate consent
 * can be attached later without changing alarm, grace-window, or ledger logic.
 */
interface StakePaymentAdapter {
    val isLiveBillingConnected: Boolean
    val providerDisclosure: String

    suspend fun recordMissedStake(
        alarmId: Long,
        amountCents: Int,
        destination: StakeDestination,
        reason: StakeReason
    ): StakeChargeResult
}

/**
 * Honest default adapter: records an OWED entry in the local Room pledge ledger.
 * Never collects card numbers or pretends money was charged.
 */
class LocalPledgeLedgerAdapter : StakePaymentAdapter {
    override val isLiveBillingConnected: Boolean = false
    override val providerDisclosure: String =
        "Local pledge tracker — no real card is charged without connecting a payment backend."

    override suspend fun recordMissedStake(
        alarmId: Long,
        amountCents: Int,
        destination: StakeDestination,
        reason: StakeReason
    ): StakeChargeResult {
        val dollars = amountCents / 100
        return StakeChargeResult.LoggedLocalPledge(
            amountCents = amountCents,
            destination = destination,
            message = "$$dollars pledge logged (${destination.displayName}). No real card was charged."
        )
    }
}
