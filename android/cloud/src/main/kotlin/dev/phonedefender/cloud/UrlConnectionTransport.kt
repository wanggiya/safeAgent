package dev.phonedefender.cloud

import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.async
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.ensureActive
import java.io.ByteArrayOutputStream
import java.net.HttpURLConnection
import java.net.SocketTimeoutException
import java.net.URI

/** Platform TLS validation/hostname checks remain enabled. No redirects, explicit retries or raw logging. */
internal class UrlConnectionTransport(
    private val testEndpoint: URI? = null
) : CloudTransport {
    init {
        // Explicit numeric loopback only. Not exposed by CloudProvider's public constructor.
        require(testEndpoint == null || (testEndpoint.scheme == "http" &&
            testEndpoint.host == "127.0.0.1" && testEndpoint.rawUserInfo == null))
    }
    override suspend fun post(config: CloudConfig, secret: CloudSecret, body: ByteArray): WireResponse = coroutineScope {
        val connection = (testEndpoint?.toURL() ?: config.endpoint.toURL()).openConnection() as HttpURLConnection
        connection.instanceFollowRedirects = false
        connection.useCaches = false
        connection.connectTimeout = config.timeoutMillis.toInt()
        connection.readTimeout = config.timeoutMillis.toInt()
        connection.requestMethod = "POST"
        connection.doOutput = true
        connection.setFixedLengthStreamingMode(body.size)
        connection.setRequestProperty("Content-Type", "application/json")
        connection.setRequestProperty("Accept", "application/json")
        connection.setRequestProperty("Accept-Encoding", "identity")
        if (config.dialect == CloudDialect.OPENAI_COMPATIBLE) {
            connection.setRequestProperty("Authorization", "Bearer ${secret.value}")
        } else {
            connection.setRequestProperty("x-api-key", secret.value)
            connection.setRequestProperty("anthropic-version", "2023-06-01")
        }
        val worker = async(Dispatchers.IO) {
            try {
                ensureActive()
                connection.outputStream.use { it.write(body) }
                val status = connection.responseCode
                // Never read provider error bodies; they may echo sensitive inputs or credentials.
                if (status != 200) return@async WireResponse(status, byteArrayOf())
                if (connection.contentLengthLong > CloudWire.MAX_RESPONSE_BYTES)
                    throw CloudException(CloudFailure.TOO_LARGE)
                val type = connection.contentType?.substringBefore(';')?.trim()
                if (type != "application/json") throw CloudException(CloudFailure.INVALID_RESPONSE)
                if (connection.contentEncoding?.let { it != "identity" } == true)
                    throw CloudException(CloudFailure.INVALID_RESPONSE)
                val bytes = ByteArrayOutputStream()
                connection.inputStream.use { stream ->
                    val buffer = ByteArray(2048)
                    while (true) {
                        ensureActive()
                        val count = stream.read(buffer)
                        if (count == -1) break
                        if (bytes.size() + count > CloudWire.MAX_RESPONSE_BYTES)
                            throw CloudException(CloudFailure.TOO_LARGE)
                        bytes.write(buffer, 0, count)
                    }
                }
                WireResponse(status, bytes.toByteArray())
            } catch (_: SocketTimeoutException) {
                ensureActive()
                throw CloudException(CloudFailure.TIMEOUT)
            } catch (error: Exception) {
                // Closing a cancelled socket throws IOException; it must not mask the deadline/cancellation.
                ensureActive()
                throw error
            }
        }
        try { worker.await() } finally {
            // Disconnect before coroutineScope joins the blocked reader on cancellation.
            runCatching { connection.disconnect() }
            worker.cancel()
        }
    }
}
