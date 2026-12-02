package dev.phonedefender.app.models

import android.content.Context
import android.content.pm.ApplicationInfo
import android.net.ConnectivityManager
import android.net.NetworkCapabilities
import dev.phonedefender.cloud.*
import dev.phonedefender.core.*
import dev.phonedefender.core.models.*
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import java.net.URI
import java.util.UUID

class CloudProfile(val dialect: CloudDialect, val endpoint: String, val model: String, val revision: String) {
    fun config() = CloudConfig(dialect, URI(endpoint), model)
    override fun toString() = "CloudProfile(configuration redacted)"
}
class CloudSetup(context: Context) {
    private val app = context.applicationContext
    private val prefs = app.getSharedPreferences("cloud-profile-v1", Context.MODE_PRIVATE)
    fun read(): CloudProfile? { return try {
        val revision = prefs.getString("revision", null) ?: return null
        val endpoint = prefs.getString("endpoint", null) ?: return null
        val model = prefs.getString("model", null) ?: return null
        val dialect = CloudDialect.valueOf(prefs.getString("dialect", "")!!)
        require(endpoint.length <= 256 && UUID.fromString(revision).toString() == revision)
        CloudProfile(dialect, endpoint, model, revision).also { it.config() }
    } catch (_: Exception) { null } }
    suspend fun save(dialect: CloudDialect, endpoint: String, model: String, key: String) = lock.withLock {
        require(endpoint.length <= 256)
        CloudConfig(dialect, URI(endpoint), model)
        val secret = CloudSecret.of(key)
        // Disable/cancel before changing destination or credentials. Saving never sends a request.
        AppModelControls.get(app).consent(false)
        withContext(Dispatchers.IO) { check(prefs.edit().clear().commit()) }
        KeystoreCloudKeys(app).store(dialect, secret)
        withContext(Dispatchers.IO) {
            check(prefs.edit().putString("dialect", dialect.name).putString("endpoint", endpoint)
                .putString("model", model).putString("revision", UUID.randomUUID().toString()).commit())
        }
    }
    suspend fun remove() = lock.withLock {
        AppModelControls.get(app).consent(false)
        withContext(Dispatchers.IO) { check(prefs.edit().clear().commit()) }
        CloudDialect.entries.forEach { KeystoreCloudKeys(app).remove(it) }
    }
    /** Bind the credential to the exact profile revision under the same setup lock as save/remove.
     * A stale screen/router must never send a newly replaced key to an old endpoint.
     */
    internal suspend fun keyFor(profile: CloudProfile): CloudSecret? = lock.withLock {
        val current = read()
        check(current != null && current.revision == profile.revision && current.endpoint == profile.endpoint &&
            current.model == profile.model && current.dialect == profile.dialect)
        KeystoreCloudKeys(app).read(profile.dialect)
    }
    companion object { private val lock = Mutex() }
}

class ExplanationRuntime(val router: ModelRouter, val online: () -> Boolean)
object AppExplanations {
    /** Debuggable instrumentation only; no Intent, file or model output can set this hook. */
    @Volatile internal var debugOverride: ExplanationRuntime? = null
    private var revision: String? = null
    private var cached: ExplanationRuntime? = null
    fun get(context: Context): ExplanationRuntime = synchronized(this) {
        val app = context.applicationContext
        if (app.applicationInfo.flags and ApplicationInfo.FLAG_DEBUGGABLE != 0)
            debugOverride?.let { return@synchronized it }
        val profile = CloudSetup(app).read()
        if (cached != null && revision == profile?.revision) return@synchronized cached!!
        val cloud = profile?.let {
            object : ModelProvider {
                override suspend fun respond(role: Role, context: InvestigationContext): String =
                    // One M1 provider/attempt per M4-reserved call; persistent router budget remains authoritative.
                    CloudProvider(it.config(), CloudKeySource { dialect ->
                        check(dialect == it.dialect)
                        CloudSetup(app).keyFor(it)
                    }).respond(role, context)
            }
        }
        val clock = object : Clock { override fun nowMillis() = System.currentTimeMillis() }
        revision = profile?.revision
        ExplanationRuntime(ModelRouter(AppModelControls.get(app), clock, cloud), {
            val manager = app.getSystemService(ConnectivityManager::class.java)
            val capabilities = manager.getNetworkCapabilities(manager.activeNetwork)
            capabilities?.hasCapability(NetworkCapabilities.NET_CAPABILITY_INTERNET) == true &&
                capabilities.hasCapability(NetworkCapabilities.NET_CAPABILITY_VALIDATED)
        }).also { cached = it }
    }
}
