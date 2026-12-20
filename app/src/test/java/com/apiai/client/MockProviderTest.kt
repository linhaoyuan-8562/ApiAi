package com.apiai.client

import com.apiai.client.data.provider.MockProvider
import com.apiai.client.domain.model.Capability
import com.apiai.client.domain.model.ChatRequest
import com.apiai.client.domain.model.ProviderError
import com.apiai.client.domain.model.ProviderEvent
import kotlinx.coroutines.flow.take
import kotlinx.coroutines.flow.toList
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class MockProviderTest {
    private val provider = MockProvider()

    private suspend fun request() = ChatRequest(
        "mock", "connection", provider.catalog().single(), "session", "request", emptyList(), "合成输入",
    )

    @Test fun onlySyntheticOutputAfterReview() = runTest {
        assertNull(provider.spec.approvedOfficialHost)
        assertTrue(provider.validate())
        assertEquals(
            listOf(
                ProviderEvent.Accepted,
                ProviderEvent.Reviewing,
                ProviderEvent.ApprovedText("这是本地模拟回复。"),
                ProviderEvent.Completed,
            ),
            provider.chat(request()).toList(),
        )
    }

    @Test fun unknownProviderOrCapabilityFailsClosed() = runTest {
        val valid = request()
        val invalid = listOf(
            valid.copy(providerId = "other"),
            valid.copy(model = valid.model.copy(textChat = Capability.UNKNOWN)),
            valid.copy(model = valid.model.copy(modelId = "unknown")),
        )
        invalid.forEach {
            assertEquals(listOf(ProviderEvent.Failure(ProviderError.PERMISSION)), provider.chat(it).toList())
        }
    }

    @Test fun stoppingCollectionBeforeApprovalProducesNoText() = runTest {
        assertEquals(listOf(ProviderEvent.Accepted), provider.chat(request()).take(1).toList())
    }
}
