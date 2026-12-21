package com.apiai.client.domain.model

import kotlinx.coroutines.flow.Flow

internal enum class Eligibility { BLOCKED, REVIEW, APPROVED }
internal enum class Capability { YES, NO, UNKNOWN }
internal enum class Lifecycle { AVAILABLE, RETIRED }
internal enum class CredentialKind { DEMO }
internal enum class CatalogStrategy { FIXED }

internal data class ProviderSpec(
    val providerId: String,
    val label: String,
    val approvedOfficialHost: String?,
    val protocolVersion: String,
    val credentialKind: CredentialKind,
    val eligibility: Eligibility,
    val modelCatalogStrategy: CatalogStrategy,
    val policyVersion: String,
    val checkedAt: Long,
)

internal data class ModelDescriptor(
    val modelId: String,
    val label: String,
    val textChat: Capability,
    val stream: Capability,
    val fetchedAt: Long,
    val lifecycle: Lifecycle = Lifecycle.AVAILABLE,
    val contextWindow: Int? = null,
    val maxOutput: Int? = null,
    val reasonToggle: Capability = Capability.UNKNOWN,
    val approvedSummary: Capability = Capability.UNKNOWN,
    val imageInput: Capability = Capability.UNKNOWN,
    val nativeAttachment: Capability = Capability.UNKNOWN,
    val nativeSearch: Capability = Capability.UNKNOWN,
    val reasoningStatus: Capability = Capability.UNKNOWN,
) {
    val canChat get() = textChat == Capability.YES && lifecycle == Lifecycle.AVAILABLE
}

internal data class Turn(val question: String, val approvedAnswer: String)

internal data class ChatRequest(
    val providerId: String,
    val connectionId: String,
    val model: ModelDescriptor,
    val conversationId: String,
    val requestId: String,
    val history: List<Turn>,
    val question: String,
)

internal sealed interface ProviderEvent {
    data object Accepted : ProviderEvent
    data object Progress : ProviderEvent
    data object Reasoning : ProviderEvent
    data object Reviewing : ProviderEvent
    data class ApprovedText(val text: String) : ProviderEvent

    // Issued only after approval to display this public summary, independently of the answer.
    data class ApprovedSummary(val text: String, val languageTag: String?) : ProviderEvent
    data object Completed : ProviderEvent
    data object Filtered : ProviderEvent
    data object Cancelled : ProviderEvent
    data class Failure(val error: ProviderError) : ProviderEvent
}

internal enum class ProviderError {
    PERMISSION, AUTH, BALANCE, RATE_LIMIT, INVALID_REQUEST, OFFLINE, TIMEOUT, SERVER, INTERRUPTED
}

internal interface ProviderAdapter {
    val spec: ProviderSpec
    suspend fun validate(): Boolean
    suspend fun catalog(): List<ModelDescriptor>

    // One cold stream per request. Cancelling collection cancels the underlying work.
    fun chat(request: ChatRequest): Flow<ProviderEvent>
}
