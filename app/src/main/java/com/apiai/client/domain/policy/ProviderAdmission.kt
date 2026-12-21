package com.apiai.client.domain.policy

import com.apiai.client.domain.model.CredentialKind
import com.apiai.client.domain.model.Eligibility
import com.apiai.client.domain.model.ProviderSpec

internal object ProviderAdmission {
    fun permitsDemo(spec: ProviderSpec): Boolean =
        spec.eligibility == Eligibility.APPROVED &&
            spec.credentialKind == CredentialKind.DEMO &&
            spec.approvedOfficialHost == null
}
