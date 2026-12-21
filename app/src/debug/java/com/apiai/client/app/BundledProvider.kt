package com.apiai.client.app

import com.apiai.client.domain.model.ProviderAdapter
import com.apiai.client.data.provider.MockProvider

internal fun bundledProvider(): ProviderAdapter = MockProvider()
internal fun demoCredential(): String = "synthetic-demo"
