package com.akitech.akifiles.intelligence.iroka

import org.junit.Assert.assertEquals
import org.junit.Test

class IrokaContractsTest {
    private val validVerifier = IrokaCommandVerifier { it.signature == "valid-signature" }

    private fun request(
        scope: IrokaDataScope = IrokaDataScope.METADATA_ONLY,
        risk: IrokaRisk = IrokaRisk.READ_ONLY,
        cloud: Boolean = false
    ) = IrokaRequest("request-1", "Find documents", scope, risk, cloud)

    private fun assessment(
        decision: IrokaDecision = IrokaDecision.ALLOW,
        command: IrokaCommand? = null
    ) = IrokaAssessment(decision, "GOVERNED_KERNEL", "Policy assessment", command)

    private fun guards(
        permission: Boolean = true,
        vaultUnlocked: Boolean = false,
        vaultConsent: Boolean = false,
        cloudConsent: Boolean = false,
        approvedRequest: String? = null,
        approvedCommand: String? = null
    ) = IrokaRuntimeGuards(
        permission, vaultUnlocked, vaultConsent, cloudConsent, approvedRequest, approvedCommand
    )

    private fun command(
        id: String = "command-1",
        risk: IrokaRisk = IrokaRisk.MUTATING,
        signature: String = "valid-signature"
    ) = IrokaCommand(id, IrokaAction.MOVE_FILES, risk, "sha256:payload", signature)

    @Test fun denyCannotBeOverriddenByApproval() {
        assertEquals(
            IrokaAuthorization.Denied("Policy assessment"),
            authorizeIrokaAssessment(
                request(), assessment(IrokaDecision.DENY),
                guards(approvedRequest = "request-1"), validVerifier
            )
        )
    }

    @Test fun escalationRemainsEscalated() {
        assertEquals(
            IrokaAuthorization.EscalationRequired("Policy assessment"),
            authorizeIrokaAssessment(request(), assessment(IrokaDecision.ESCALATE), guards(), validVerifier)
        )
    }

    @Test fun readOnlyAllowDoesNotRequireMutationApproval() {
        assertEquals(
            IrokaAuthorization.ReadOnlyAllowed,
            authorizeIrokaAssessment(request(), assessment(), guards(), validVerifier)
        )
    }

    @Test fun mutatingAllowRequiresApprovalBoundToExactCommand() {
        val command = command()
        assertEquals(
            IrokaAuthorization.ApprovalRequired("command-1"),
            authorizeIrokaAssessment(request(), assessment(command = command), guards(), validVerifier)
        )
        assertEquals(
            IrokaAuthorization.CommandApproved("command-1"),
            authorizeIrokaAssessment(
                request(), assessment(command = command),
                guards(approvedCommand = "command-1"), validVerifier
            )
        )
    }

    @Test fun mismatchedCommandApprovalDoesNotAuthorize() {
        assertEquals(
            IrokaAuthorization.ApprovalRequired("command-1"),
            authorizeIrokaAssessment(
                request(), assessment(command = command()),
                guards(approvedCommand = "different-command"), validVerifier
            )
        )
    }

    @Test fun requestApprovalCannotAuthorizeMutationWithoutSignedCommand() {
        assertEquals(
            IrokaAuthorization.Denied(
                "IROKA did not return a signed, allow-listed command for this consequential action."
            ),
            authorizeIrokaAssessment(
                request(risk = IrokaRisk.MUTATING),
                assessment(IrokaDecision.REQUIRE_APPROVAL),
                guards(approvedRequest = "request-1"), validVerifier
            )
        )
    }

    @Test fun invalidCommandSignatureIsDenied() {
        assertEquals(
            IrokaAuthorization.Denied("The IROKA command signature could not be verified."),
            authorizeIrokaAssessment(
                request(), assessment(command = command(signature = "invalid")),
                guards(approvedCommand = "command-1"), validVerifier
            )
        )
    }

    @Test fun missingAndroidPermissionDeniesAssessment() {
        assertEquals(
            IrokaAuthorization.Denied("Required Android storage permission is unavailable."),
            authorizeIrokaAssessment(request(), assessment(), guards(permission = false), validVerifier)
        )
    }

    @Test fun vaultRequiresUnlockAndSeparateConsent() {
        val vaultRequest = request(scope = IrokaDataScope.VAULT_CONTENT)
        assertEquals(
            IrokaAuthorization.Denied("Vault access requires an unlocked Vault and separate user consent."),
            authorizeIrokaAssessment(
                vaultRequest, assessment(), guards(vaultUnlocked = true), validVerifier
            )
        )
        assertEquals(
            IrokaAuthorization.ReadOnlyAllowed,
            authorizeIrokaAssessment(
                vaultRequest, assessment(),
                guards(vaultUnlocked = true, vaultConsent = true), validVerifier
            )
        )
    }

    @Test fun cloudDisclosureRequiresExplicitConsent() {
        val cloudRequest = request(cloud = true)
        assertEquals(
            IrokaAuthorization.Denied("Cloud disclosure has not been explicitly authorized."),
            authorizeIrokaAssessment(cloudRequest, assessment(), guards(), validVerifier)
        )
        assertEquals(
            IrokaAuthorization.ReadOnlyAllowed,
            authorizeIrokaAssessment(
                cloudRequest, assessment(), guards(cloudConsent = true), validVerifier
            )
        )
    }

    @Test fun requireApprovalUsesRequestIdWhenNoCommandIsReturned() {
        assertEquals(
            IrokaAuthorization.ApprovalRequired("request-1"),
            authorizeIrokaAssessment(
                request(), assessment(IrokaDecision.REQUIRE_APPROVAL), guards(), validVerifier
            )
        )
    }
}
