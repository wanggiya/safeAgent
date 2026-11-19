package dev.phonedefender.app.models

import android.content.Context
import androidx.test.platform.app.InstrumentationRegistry
import dev.phonedefender.cloud.*
import kotlinx.coroutines.runBlocking
import org.junit.Assert.*
import org.junit.Test

/** Synthetic secrets only; restore the original ciphertext without reading real credentials. */
class KeystoreCloudKeysTest {
    private val context = InstrumentationRegistry.getInstrumentation().targetContext
    private val preferences = context.getSharedPreferences("cloud-keys-v1", Context.MODE_PRIVATE)
    private fun withRestoredPreferences(block: suspend () -> Unit) = runBlocking {
        val before = CloudDialect.entries.associateWith { preferences.getString(it.name, null) }
        try { block() } finally {
            val edit = preferences.edit()
            before.forEach { (dialect, value) ->
                if (value == null) edit.remove(dialect.name) else edit.putString(dialect.name, value)
            }
            check(edit.commit())
        }
    }

    @Test fun encryptedRoundTripReopenAndRemoval() = withRestoredPreferences {
        val keys = KeystoreCloudKeys(context)
        keys.remove(CloudDialect.OPENAI_COMPATIBLE)
        assertNull(keys.read(CloudDialect.OPENAI_COMPATIBLE))
        val bytes = "synthetic-keystore-test".toByteArray()
        keys.store(CloudDialect.OPENAI_COMPATIBLE, CloudSecret.of(bytes.toString(Charsets.UTF_8)))
        val first = preferences.getString(CloudDialect.OPENAI_COMPATIBLE.name, null)!!
        assertFalse(first.contains("synthetic-keystore-test"))
        assertArrayEquals(bytes, KeystoreCloudKeys(context).read(CloudDialect.OPENAI_COMPATIBLE)!!.forStorage())
        keys.store(CloudDialect.OPENAI_COMPATIBLE, CloudSecret.of(bytes.toString(Charsets.UTF_8)))
        assertNotEquals(first, preferences.getString(CloudDialect.OPENAI_COMPATIBLE.name, null))
        keys.remove(CloudDialect.OPENAI_COMPATIBLE)
        assertNull(KeystoreCloudKeys(context).read(CloudDialect.OPENAI_COMPATIBLE))
    }

    @Test fun ciphertextCannotMoveBetweenProvidersAndCorruptionFailsClosed() = withRestoredPreferences {
        val keys = KeystoreCloudKeys(context)
        keys.store(CloudDialect.ANTHROPIC, CloudSecret.of("synthetic-provider-test"))
        val encrypted = preferences.getString(CloudDialect.ANTHROPIC.name, null)
        check(preferences.edit().putString(CloudDialect.OPENAI_COMPATIBLE.name, encrypted).commit())
        try { keys.read(CloudDialect.OPENAI_COMPATIBLE); fail("Expected authenticated-decryption failure") }
        catch (safe: CloudException) { assertEquals(CloudFailure.KEY_UNAVAILABLE, safe.reason); assertNull(safe.cause) }
        check(preferences.edit().putString(CloudDialect.ANTHROPIC.name, "corrupted-synthetic-record").commit())
        try { keys.read(CloudDialect.ANTHROPIC); fail("Expected invalid encrypted-record failure") }
        catch (safe: CloudException) { assertEquals("KEY_UNAVAILABLE", safe.message); assertNull(safe.cause) }
    }
}
