package com.akitech.akifiles.intelligence.iroka

/**
 * Boundary between AKI FILES and IROKA ZERO.
 *
 * IROKA may assess and recommend. This contract does not execute Android or
 * filesystem operations; AKI FILES remains responsible for platform checks,
 * deterministic policy, explicit user approval, and operation execution.
 */
enum class IrokaDecision { ALLOW, DENY, REQUIRE_APPROVAL, ESCALATE }
enum class IrokaRisk { READ_ONLY, MUTATING, EXTERNAL_DISCLOSURE }
enum class IrokaDataScope { METADATA_ONLY, USER_SELECTED_CONTENT, VAULT_CONTENT }

enum class IrokaAction {
    OPEN_FILE, COPY_FILES, MOVE_FILES, RENAME_FILE, DELETE_FILES, SHARE_FILES,
    IMPORT_TO_VAULT, EXPORT_FROM_VAULT
}

data class IrokaRequest(
    val requestId: String,
    val intent: String,
    val dataScope: IrokaDataScope = IrokaDataScope.METADATA_ONLY,
    val risk: IrokaRisk = IrokaRisk.READ_ONLY,
    val requiresCloudDisclosure: Boolean = false
)

data class IrokaCommand(
    val commandId: String,
    val action: IrokaAction,
    val risk: IrokaRisk,
    val payloadDigest: String,
    val signature: String
)

data class IrokaAssessment(
    val decision: IrokaDecision,
    val policyId: String,
    val explanation: String,
    val command: IrokaCommand? = null
)

/** Implemented by the authenticated IROKA transport adapter when its API is available. */
interface IrokaGateway {
    suspend fun assess(request: IrokaRequest): IrokaAssessment
}

/** Signature verification is supplied by the trusted IROKA integration layer. */
fun interface IrokaCommandVerifier {
    fun isValid(command: IrokaCommand): Boolean
}

data class IrokaRuntimeGuards(
    val androidPermissionGranted: Boolean,
    val vaultUnlocked: Boolean = false,
    val vaultConsentGranted: Boolean = false,
    val cloudDisclosureConsentGranted: Boolean = false,
    val approvedRequestId: String? = null,
    val approvedCommandId: String? = null
)

sealed class IrokaAuthorization {
    object ReadOnlyAllowed : IrokaAuthorization()
    data class CommandApproved(val commandId: String) : IrokaAuthorization()
    data class ApprovalRequired(val approvalId: String) : IrokaAuthorization()
    data class Denied(val reason: String) : IrokaAuthorization()
    data class EscalationRequired(val reason: String) : IrokaAuthorization()
}

/**
 * Applies local AKI FILES guardrails to an IROKA assessment.
 *
 * DENY and ESCALATE cannot be overridden by user approval. Android permission,
 * Vault authentication plus separate Vault consent, and cloud-disclosure consent
 * are independent prerequisites. Consequential commands require approval bound
 * to the exact command ID and a verified signature. A request-level approval
 * without a signed command never authorizes a mutation.
 */
fun authorizeIrokaAssessment(
    request: IrokaRequest,
    assessment: IrokaAssessment,
    guards: IrokaRuntimeGuards,
    commandVerifier: IrokaCommandVerifier
): IrokaAuthorization {
    if (!guards.androidPermissionGranted) {
        return IrokaAuthorization.Denied("Required Android storage permission is unavailable.")
    }

    if (request.dataScope == IrokaDataScope.VAULT_CONTENT &&
        (!guards.vaultUnlocked || !guards.vaultConsentGranted)
    ) {
        return IrokaAuthorization.Denied("Vault access requires an unlocked Vault and separate user consent.")
    }

    if (request.requiresCloudDisclosure && !guards.cloudDisclosureConsentGranted) {
        return IrokaAuthorization.Denied("Cloud disclosure has not been explicitly authorized.")
    }

    val command = assessment.command
    if (command != null && !commandVerifier.isValid(command)) {
        return IrokaAuthorization.Denied("The IROKA command signature could not be verified.")
    }

    fun requireApproval(): IrokaAuthorization {
        val approvalId = command?.commandId ?: request.requestId
        val approved = if (command == null) {
            guards.approvedRequestId == approvalId
        } else {
            guards.approvedCommandId == approvalId
        }
        if (!approved) return IrokaAuthorization.ApprovalRequired(approvalId)

        if (command == null) {
            return if (request.risk == IrokaRisk.READ_ONLY) {
                IrokaAuthorization.ReadOnlyAllowed
            } else {
                IrokaAuthorization.Denied(
                    "IROKA did not return a signed, allow-listed command for this consequential action."
                )
            }
        }
        return IrokaAuthorization.CommandApproved(command.commandId)
    }

    return when (assessment.decision) {
        IrokaDecision.DENY ->
            IrokaAuthorization.Denied(assessment.explanation)

        IrokaDecision.ESCALATE ->
            IrokaAuthorization.EscalationRequired(assessment.explanation)

        IrokaDecision.REQUIRE_APPROVAL -> requireApproval()

        IrokaDecision.ALLOW -> {
            val requestIsConsequential = request.risk != IrokaRisk.READ_ONLY
            val commandIsConsequential = command != null && command.risk != IrokaRisk.READ_ONLY
            if (requestIsConsequential || commandIsConsequential) {
                requireApproval()
            } else {
                IrokaAuthorization.ReadOnlyAllowed
            }
        }
    }
}
