/* Wire models for the GlassParse AI engine (see engine/pkg/model/model.go and
 * engine/cmd/server/main.go). The dashboard deserialises the engine's JSON
 * directly into these types, so the @SerialName values must match the Go tags. */
package io.glassparse.dashboard.data

import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable

@Serializable
data class ParseResponse(
    val page: ParsePage? = null,
    val entities: List<Entity> = emptyList(),
    val chunks: List<Chunk> = emptyList(),
)

@Serializable
data class ParsePage(
    val url: String = "",
    @SerialName("status_code") val statusCode: Int = 0,
    val mode: String = "",
    val metadata: Metadata = Metadata(),
    val markdown: String = "",
    @SerialName("clean_html") val cleanHtml: String = "",
    val stats: Stats = Stats(),
)

@Serializable
data class Metadata(
    val title: String = "",
    val description: String = "",
    val lang: String = "",
    val canonical: String = "",
    @SerialName("site_name") val siteName: String = "",
    val image: String = "",
    val author: String = "",
    val keywords: List<String> = emptyList(),
)

@Serializable
data class Stats(
    @SerialName("input_bytes") val inputBytes: Long = 0,
    @SerialName("output_bytes") val outputBytes: Long = 0,
    /** output/input, lower is better. */
    @SerialName("compression_ratio") val compressionRatio: Double = 0.0,
    @SerialName("removed_nodes") val removedNodes: Int = 0,
    val headings: Int = 0,
    val links: Int = 0,
    val tables: Int = 0,
    val images: Int = 0,
    @SerialName("nodes_before") val nodesBefore: Int = 0,
    @SerialName("nodes_after") val nodesAfter: Int = 0,
) {
    /** Fraction of the DOM that was dropped, in [0, 1]. */
    val reductionRatio: Double
        get() = (1.0 - compressionRatio).coerceIn(0.0, 1.0)
}

@Serializable
data class Entity(
    val type: String = "",
    val label: String = "",
    val value: String = "",
    val confidence: Double = 0.0,
    val selector: String = "",
    val children: List<Entity> = emptyList(),
)

@Serializable
data class Chunk(
    val id: String = "",
    val tokens: Int = 0,
    val level: Int = 0,
    val section: String = "",
    val markdown: String = "",
    val meta: Map<String, String> = emptyMap(),
)

@Serializable
data class CrawlPage(
    val url: String = "",
    @SerialName("status_code") val statusCode: Int = 0,
    val mode: String = "",
    val title: String = "",
    val markdown: String = "",
    val fingerprint: String = "",
    val entities: List<Entity> = emptyList(),
    val links: List<String> = emptyList(),
)

/** A small, presentation-oriented projection of a [ParseResponse]. */
data class ParseSummary(
    val title: String,
    val prices: List<String>,
    val emails: List<String>,
    val chunkCount: Int,
    val reduction: Double,
) {
    companion object {
        fun from(response: ParseResponse): ParseSummary {
            val page = response.page
            val entities = response.entities
            return ParseSummary(
                title = page?.metadata?.title?.ifBlank { null }
                    ?: page?.url?.ifBlank { null }
                    ?: "(untitled)",
                prices = entities.filter { it.type.equals("price", ignoreCase = true) }.map { it.value },
                emails = entities.filter { it.type.equals("email", ignoreCase = true) }.map { it.value },
                chunkCount = response.chunks.size,
                reduction = page?.stats?.reductionRatio ?: 0.0,
            )
        }
    }
}
