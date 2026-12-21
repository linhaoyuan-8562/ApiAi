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
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.firstOrNull

internal enum class Outcome { APPROVE, REFUSE, DISCONNECT, FAIL }

internal class MockProvider(
    private val outcome: Outcome = Outcome.APPROVE,
    private val failure: ProviderError = ProviderError.SERVER,
    private val interval: Long = 350,
    private val permitted: Boolean = true,
    private val directory: (() -> List<ModelDescriptor>)? = null,
    private val formatSummary: ProviderEvent.ApprovedSummary? =
        ProviderEvent.ApprovedSummary("合成示例演示表格、代码块与公式的排版。", "zh-CN"),
) : ProviderAdapter {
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

    override suspend fun validate() = permitted && spec.eligibility == Eligibility.APPROVED

    override suspend fun catalog() = directory?.invoke() ?: listOf(
        ModelDescriptor("demo", "模拟文字", Capability.YES, Capability.YES, System.currentTimeMillis()),
        ModelDescriptor(
            "demo-format", "模拟排版", Capability.YES, Capability.YES, System.currentTimeMillis(),
            approvedSummary = Capability.YES, reasoningStatus = Capability.YES,
        ),
    )

    override fun chat(request: ChatRequest) = flow {
        if (!validate() || request.providerId != spec.providerId ||
            !request.model.canChat || catalog().none { it.modelId == request.model.modelId }
        ) {
            emit(ProviderEvent.Failure(ProviderError.PERMISSION))
            return@flow
        }
        delay(interval)
        emit(ProviderEvent.Accepted)
        if (request.model.reasoningStatus == Capability.YES) emit(ProviderEvent.Reasoning)
        delay(interval)
        if (outcome == Outcome.FAIL) {
            emit(ProviderEvent.Failure(failure))
            return@flow
        }
        val reply = if (request.model.modelId == "demo-format") {
            "## 本地排版示例\n\n**合成文本**与公式 $" + "x^2 + y^2$ 。\n\n" +
                "| 项目 | 状态 |\n|---|---|\n| 模拟 | 完成 |\n\n" +
                "```kotlin\nval demo = true\n```"
        } else if (request.history.isEmpty()) "这是本地模拟回复。"
            else "这是本地模拟回复。本次请求包含 ${request.history.size} 轮已完成对话。"
        val end = when (outcome) {
            Outcome.REFUSE -> "[FILTERED]"
            Outcome.DISCONNECT -> ""
            else -> "[DONE]"
        }
        val payload = reply.replace("\n", "\r\ndata: ")
        val frames = ": mock\r\ndata: $payload\r\n\r\ndata: $end\n\ndata: late\n\n"
        val candidate = StringBuilder()
        val terminal = eventFrames(frames.byteInputStream()).firstOrNull { value ->
            when (value) {
                "[DONE]", "[FILTERED]" -> true
                else -> {
                    if (value.isNotEmpty()) candidate.append(value)
                    false
                }
            }
        }
        if (terminal == null) return@flow
        emit(ProviderEvent.Reviewing)
        delay(interval)
        if (terminal == "[FILTERED]") {
            candidate.clear()
            emit(ProviderEvent.Filtered)
            return@flow
        }
        if (request.model.modelId == "demo-format") formatSummary?.let { emit(it) }
        emit(ProviderEvent.ApprovedText(candidate.toString()))
        emit(ProviderEvent.Completed)
    }
}
