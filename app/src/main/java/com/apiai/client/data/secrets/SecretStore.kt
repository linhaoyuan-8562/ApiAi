package com.apiai.client.data.secrets

import android.security.keystore.KeyGenParameterSpec
import android.security.keystore.KeyProperties
import android.util.AtomicFile
import java.io.File
import java.security.KeyStore
import javax.crypto.Cipher
import javax.crypto.KeyGenerator
import javax.crypto.SecretKey
import javax.crypto.spec.GCMParameterSpec
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

internal interface SecretStore {
    suspend fun put(id: String, bytes: ByteArray)
    suspend fun read(id: String): ByteArray
    suspend fun delete(id: String)
    suspend fun clear()
}

internal class PrivateStore(
    private val directory: File,
    private val key: () -> SecretKey = ::androidKey,
) : SecretStore {
    private fun file(id: String): AtomicFile {
        require(id.matches(Regex("[a-zA-Z0-9-]+")))
        return AtomicFile(File(directory, id))
    }

    override suspend fun put(id: String, bytes: ByteArray) = withContext(Dispatchers.IO) {
        val encrypted = SecretBox.seal(key(), id, bytes)
        val file = file(id)
        val stream = file.startWrite()
        try {
            stream.write(encrypted)
            file.finishWrite(stream)
        } catch (failure: Exception) {
            file.failWrite(stream)
            throw failure
        }
    }

    override suspend fun read(id: String) = withContext(Dispatchers.IO) {
        SecretBox.open(key(), id, file(id).readFully())
    }

    override suspend fun delete(id: String) = withContext(Dispatchers.IO) {
        val file = file(id)
        file.delete()
        check(!file.baseFile.exists())
    }

    override suspend fun clear() = withContext(Dispatchers.IO) {
        check(directory.deleteRecursively())
    }
}

private fun androidKey(): SecretKey {
    val alias = "apiai-demo-v1"
    val keys = KeyStore.getInstance("AndroidKeyStore").apply { load(null) }
    (keys.getKey(alias, null) as? SecretKey)?.let { return it }
    val spec = KeyGenParameterSpec.Builder(alias, KeyProperties.PURPOSE_ENCRYPT or KeyProperties.PURPOSE_DECRYPT)
        .setBlockModes(KeyProperties.BLOCK_MODE_GCM)
        .setEncryptionPaddings(KeyProperties.ENCRYPTION_PADDING_NONE)
        .setKeySize(256)
        .build()
    return KeyGenerator.getInstance(KeyProperties.KEY_ALGORITHM_AES, "AndroidKeyStore")
        .apply { init(spec) }.generateKey()
}

internal object SecretBox {
    private const val VERSION: Byte = 1
    private const val IV_SIZE = 12

    fun seal(key: SecretKey, id: String, input: ByteArray): ByteArray {
        val cipher = Cipher.getInstance("AES/GCM/NoPadding")
        cipher.init(Cipher.ENCRYPT_MODE, key)
        cipher.updateAAD("mock:$id:$VERSION".encodeToByteArray())
        check(cipher.iv.size == IV_SIZE)
        return byteArrayOf(VERSION) + cipher.iv + cipher.doFinal(input)
    }

    fun open(key: SecretKey, id: String, data: ByteArray): ByteArray {
        require(data.size >= 1 + IV_SIZE + 16 && data.first() == VERSION)
        val cipher = Cipher.getInstance("AES/GCM/NoPadding")
        cipher.init(Cipher.DECRYPT_MODE, key, GCMParameterSpec(128, data, 1, IV_SIZE))
        cipher.updateAAD("mock:$id:$VERSION".encodeToByteArray())
        return cipher.doFinal(data, 1 + IV_SIZE, data.size - 1 - IV_SIZE)
    }
}
