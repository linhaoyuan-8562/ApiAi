package com.apiai.client.data.provider

import com.apiai.client.domain.model.Capability
import com.apiai.client.domain.model.CatalogStrategy
import com.apiai.client.domain.model.ChatRequest
import com.apiai.client.domain.model.CredentialKind
import com.apiai.client.domain.model.Eligibility
import com.apiai.client.domain.model.ModelDescriptor
import com.apiai.client.domain.model.ProviderAdapter
import com.apiai.client.domain.model.ProviderError
import com.apiai.client.domain.model.ProviderEvent
import com.apiai.client.domain.model.ProviderSpec
import kotlinx.coroutines.flow.flow

internal class MockProvider : ProviderAdapter {
    override val spec = ProviderSpec(
        providerId = "mock",
        label = "本地模拟",
        approvedOfficialHost = null,
        protocolVersion = "mock-1",
        credentialKind = CredentialKind.DEMO,
        eligibility = Eligibility.APPROVED,
        modelCatalogStrategy = CatalogStrategy.FIXED,
        policyVersion = "demo-1",
        checkedAt = System.currentTimeMillis(),
    )

    override suspend fun validate() = spec.eligibility == Eligibility.APPROVED

    override suspend fun catalog() = listOf(
        ModelDescriptor("demo", "模拟文字", Capability.YES, Capability.NO, System.currentTimeMillis()),
    )

    override fun chat(request: ChatRequest) = flow {
        if (!validate() || request.providerId != spec.providerId ||
            !request.model.canChat || catalog().none { it.modelId == request.model.modelId }
        ) {
            emit(ProviderEvent.Failure(ProviderError.PERMISSION))
            return@flow
        }
        emit(ProviderEvent.Accepted)
        emit(ProviderEvent.Reviewing)
        emit(ProviderEvent.ApprovedText("这是本地模拟回复。"))
        emit(ProviderEvent.Completed)
    }
}
