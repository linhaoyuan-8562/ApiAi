package com.apiai.client.data.provider

import java.io.InputStream
import kotlinx.coroutines.currentCoroutineContext
import kotlinx.coroutines.ensureActive
import kotlinx.coroutines.flow.flow

// Bound the entire event, including ignored fields. An incomplete final frame is discarded.
internal fun eventFrames(input: InputStream) = flow {
    input.bufferedReader(Charsets.UTF_8).use { reader ->
        val line = StringBuilder()
        val fields = mutableListOf<String>()
        var size = 0
        while (true) {
            currentCoroutineContext().ensureActive()
            val ch = reader.read()
            if (ch < 0) break
            require(++size <= 65536)
            if (ch != 10) {
                line.append(ch.toChar())
                continue
            }
            val value = line.toString().removeSuffix("\r")
            line.clear()
            if (value.isEmpty()) {
                if (fields.isNotEmpty()) emit(fields.joinToString("\n"))
                fields.clear()
                size = 0
            } else if (value.startsWith("data:")) {
                fields.add(value.substring(5).removePrefix(" "))
            }
        }
    }
}
