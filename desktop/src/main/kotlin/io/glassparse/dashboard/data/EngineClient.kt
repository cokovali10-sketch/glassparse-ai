/* HTTP client for the GlassParse AI Go engine.
 *
 * The engine listens on 127.0.0.1:8080 by default; override with the
 * GLASSPARSE_ENGINE environment variable (for example when it runs in Docker). */
package io.glassparse.dashboard.data

import io.ktor.client.HttpClient
import io.ktor.client.call.body
import io.ktor.client.engine.okhttp.OkHttp
import io.ktor.client.plugins.HttpTimeout
import io.ktor.client.plugins.contentnegotiation.ContentNegotiation
import io.ktor.client.request.parameter
import io.ktor.client.request.post
import io.ktor.client.statement.HttpResponse
import io.ktor.http.isSuccess
import io.ktor.serialization.kotlinx.json.json
import kotlinx.serialization.json.Json

class EngineClient(
    private val baseUrl: String = System.getenv("GLASSPARSE_ENGINE")
        ?.trim()?.trimEnd('/')
        ?.takeIf { it.isNotEmpty() }
        ?: "http://127.0.0.1:8080",
) {
    private val json = Json {
        ignoreUnknownKeys = true
        isLenient = true
        explicitNulls = false
    }

    private val client = HttpClient(OkHttp) {
        install(ContentNegotiation) { json(json) }
        install(HttpTimeout) {
            requestTimeoutMillis = 120_000
            connectTimeoutMillis = 10_000
            socketTimeoutMillis = 120_000
        }
    }

    /** POST /api/parse - clean a page, extract entities and produce RAG chunks. */
    suspend fun parse(url: String, headless: Boolean = false): ParseResponse {
        val response = client.post("$baseUrl/api/parse") {
            parameter("url", url)
            if (headless) parameter("headless", "1")
        }
        ensureSuccess(response)
        return response.body()
    }

    /** POST /api/crawl - walk a site (honouring robots.txt) and return its pages. */
    suspend fun crawl(url: String, maxPages: Int = 10): List<CrawlPage> {
        val response = client.post("$baseUrl/api/crawl") {
            parameter("url", url)
            parameter("max_pages", maxPages.coerceAtLeast(1))
        }
        ensureSuccess(response)
        return response.body()
    }

    private suspend fun ensureSuccess(response: HttpResponse) {
        if (response.status.isSuccess()) return
        val detail = runCatching { response.body<String>() }.getOrNull()
        throw IllegalStateException(
            "engine returned ${response.status.value}" +
                if (detail.isNullOrBlank()) "" else ": ${detail.take(300)}",
        )
    }
}
