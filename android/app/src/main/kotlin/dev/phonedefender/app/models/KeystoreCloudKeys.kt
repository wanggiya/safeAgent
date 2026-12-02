package dev.phonedefender.app.models

import android.content.Context
import android.security.keystore.KeyGenParameterSpec
import android.security.keystore.KeyProperties
import android.util.Base64
import dev.phonedefender.cloud.CloudDialect
import dev.phonedefender.cloud.CloudException
import dev.phonedefender.cloud.CloudFailure
import dev.phonedefender.cloud.CloudKeySource
import dev.phonedefender.cloud.CloudSecret
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.security.KeyStore
import javax.crypto.Cipher
import javax.crypto.KeyGenerator
import javax.crypto.SecretKey
import javax.crypto.spec.GCMParameterSpec

/** Dormant personal-use storage; no UI and no production caller until M4/M5 consent integration.
 * API credentials are AES-GCM ciphertext in private preferences; the wrapping key is non-exportable
 * Android Keystore material. Backup is disabled for the app. Root/process compromise is not prevented.
 */
class KeystoreCloudKeys(context: Context) : CloudKeySource {
    private val preferences = context.applicationContext.getSharedPreferences("cloud-keys-v1", Context.MODE_PRIVATE)
    override suspend fun read(dialect: CloudDialect): CloudSecret? = withContext(Dispatchers.IO) {
        synchronized(lock) {
            safe {
                val encoded = preferences.getString(dialect.name, null) ?: return@safe null
                if (encoded.length > 1024) throw CloudException(CloudFailure.KEY_UNAVAILABLE)
                val bytes = Base64.decode(encoded, Base64.NO_WRAP)
                if (bytes.size !in 29..540) throw CloudException(CloudFailure.KEY_UNAVAILABLE)
                val key = keyStore().getKey(ALIAS, null) as? SecretKey
                    ?: throw CloudException(CloudFailure.KEY_UNAVAILABLE)
                val cipher = Cipher.getInstance("AES/GCM/NoPadding")
                cipher.init(Cipher.DECRYPT_MODE, key, GCMParameterSpec(128, bytes.copyOfRange(0, 12)))
                cipher.updateAAD(dialect.name.toByteArray(Charsets.UTF_8))
                val clear = cipher.doFinal(bytes.copyOfRange(12, bytes.size))
                try { CloudSecret.of(clear.toString(Charsets.UTF_8)) } finally { clear.fill(0) }
            }
        }
    }

    suspend fun store(dialect: CloudDialect, secret: CloudSecret) = withContext(Dispatchers.IO) {
        synchronized(lock) {
            safe {
                val store = keyStore()
                val key = store.getKey(ALIAS, null) as? SecretKey ?: KeyGenerator.getInstance(
                    KeyProperties.KEY_ALGORITHM_AES, "AndroidKeyStore"
                ).apply {
                    init(KeyGenParameterSpec.Builder(ALIAS,
                        KeyProperties.PURPOSE_ENCRYPT or KeyProperties.PURPOSE_DECRYPT)
                        .setKeySize(256).setBlockModes(KeyProperties.BLOCK_MODE_GCM)
                        .setEncryptionPaddings(KeyProperties.ENCRYPTION_PADDING_NONE)
                        .setRandomizedEncryptionRequired(true).build())
                }.generateKey()
                val cipher = Cipher.getInstance("AES/GCM/NoPadding")
                cipher.init(Cipher.ENCRYPT_MODE, key)
                cipher.updateAAD(dialect.name.toByteArray(Charsets.UTF_8))
                // Copy bytes explicitly; never use the redacted diagnostic toString as a credential.
                val clear = secretBytes(secret)
                val encrypted = try { cipher.doFinal(clear) } finally { clear.fill(0) }
                val encoded = Base64.encodeToString(cipher.iv + encrypted, Base64.NO_WRAP)
                if (!preferences.edit().putString(dialect.name, encoded).commit())
                    throw CloudException(CloudFailure.KEY_UNAVAILABLE)
            }
        }
    }

    suspend fun remove(dialect: CloudDialect) = withContext(Dispatchers.IO) {
        synchronized(lock) {
            if (!preferences.edit().remove(dialect.name).commit()) throw CloudException(CloudFailure.KEY_UNAVAILABLE)
        }
    }

    private fun keyStore() = KeyStore.getInstance("AndroidKeyStore").apply { load(null) }
    private inline fun <T> safe(block: () -> T): T = try { block() } catch (safe: CloudException) {
        throw safe
    } catch (_: Exception) { throw CloudException(CloudFailure.KEY_UNAVAILABLE) }

    companion object {
        private val lock = Any()
        private const val ALIAS = "safeAgent.cloud.wrap.v1"
        private fun secretBytes(secret: CloudSecret): ByteArray = secret.forStorage()
    }
}
