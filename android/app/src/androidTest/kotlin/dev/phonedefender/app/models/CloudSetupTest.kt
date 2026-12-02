package dev.phonedefender.app.models

import android.content.Context
import android.content.Intent
import androidx.test.platform.app.InstrumentationRegistry
import dev.phonedefender.cloud.*
import dev.phonedefender.core.models.*
import kotlinx.coroutines.runBlocking
import org.junit.Assert.*
import org.junit.Test

internal class ModelTestPreferences(private val context: Context) : AutoCloseable {
    private val names = listOf("model-ledger-v1", "cloud-profile-v1", "cloud-keys-v1")
    private val before = names.associateWith { context.getSharedPreferences(it, Context.MODE_PRIVATE).all.toMap() }
    init { names.forEach { check(context.getSharedPreferences(it, Context.MODE_PRIVATE).edit().clear().commit()) } }
    override fun close() {
        names.forEach { name ->
            val edit = context.getSharedPreferences(name, Context.MODE_PRIVATE).edit().clear()
            before.getValue(name).forEach { (key, value) ->
                when (value) { is String -> edit.putString(key, value); is Boolean -> edit.putBoolean(key, value)
                    is Long -> edit.putLong(key, value); is Int -> edit.putInt(key, value) }
            }
            check(edit.commit())
        }
    }
}

class CloudSetupTest {
    private val context = InstrumentationRegistry.getInstrumentation().targetContext
    @Test fun syntheticSetupNeverCallsNetworkDisablesConsentAndKeepsKeyEncrypted() = runBlocking {
        ModelTestPreferences(context).use {
            AppModelControls.get(context).consent(true)
            val setup = CloudSetup(context)
            setup.save(CloudDialect.OPENAI_COMPATIBLE, "https://example.invalid/v1/chat/completions", "synthetic-model", "synthetic-m5-key")
            assertFalse(AppModelControls.get(context).status().consent)
            assertEquals("synthetic-model", setup.read()!!.model)
            val plain = context.getSharedPreferences("cloud-profile-v1", Context.MODE_PRIVATE).all.toString()
            val encrypted = context.getSharedPreferences("cloud-keys-v1", Context.MODE_PRIVATE).all.toString()
            assertFalse(plain.contains("synthetic-m5-key")); assertFalse(encrypted.contains("synthetic-m5-key"))
            assertArrayEquals("synthetic-m5-key".toByteArray(), KeystoreCloudKeys(context).read(CloudDialect.OPENAI_COMPATIBLE)!!.forStorage())
            setup.remove(); assertNull(setup.read()); assertNull(KeystoreCloudKeys(context).read(CloudDialect.OPENAI_COMPATIBLE))
        }
    }
    @Test fun unsafeEndpointAndInvalidNavigationFailClosed() = runBlocking {
        ModelTestPreferences(context).use {
            try { CloudSetup(context).save(CloudDialect.OPENAI_COMPATIBLE, "http://example.invalid", "model", "synthetic-key"); fail("Must require HTTPS") }
            catch (_: IllegalArgumentException) { }
            assertNull(CloudSetup(context).read())
            assertNull(ExplanationNavigation.parse(Intent()))
            assertNull(ExplanationNavigation.parse(Intent().putExtra("case", "x").putExtra("mode", "LIVE")
                .putExtra("severity", "INFO").putExtra("radio", "shell")))
        }
    }
    @Test fun replacingConfigurationCannotSendNewKeyUsingOldEndpointRevision() = runBlocking {
        ModelTestPreferences(context).use {
            val setup = CloudSetup(context)
            setup.save(CloudDialect.OPENAI_COMPATIBLE, "https://first.invalid/v1/chat/completions", "synthetic-model", "synthetic-old-key")
            val old = setup.read()!!
            setup.save(CloudDialect.OPENAI_COMPATIBLE, "https://second.invalid/v1/chat/completions", "synthetic-model", "synthetic-new-key")
            try { setup.keyFor(old); fail("Stale revision must not acquire the new key") } catch (_: IllegalStateException) { }
            assertArrayEquals("synthetic-new-key".toByteArray(), setup.keyFor(setup.read()!!)!!.forStorage())
            assertFalse(AppModelControls.get(context).status().consent)
        }
    }
}
