package com.marginalreader.app.ui.settings

import com.marginalreader.app.data.local.SavedItemEntity
import com.marginalreader.app.domain.model.SavedItemType
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.JsonArray
import kotlinx.serialization.json.JsonNull
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.JsonPrimitive
import kotlinx.serialization.json.contentOrNull
import kotlinx.serialization.json.intOrNull
import kotlinx.serialization.json.longOrNull
import org.jsoup.Jsoup
import java.time.Instant
import java.time.ZonedDateTime

/**
 * Parses Marginal Reader v1 and v2 JSON backups into [SavedItemEntity] records.
 * Malformed top-level JSON fails fast before any database writes; individual
 * malformed entries are skipped and counted in [ParsedBackup.failed].
 */
internal object SavedItemsImporter {

    data class ParsedBackup(
        val items: List<SavedItemEntity>,
        val failed: Int,
    )

    private val json = Json { ignoreUnknownKeys = true; isLenient = true }

    fun parse(rawJson: String, nowEpochMs: Long = System.currentTimeMillis()): ParsedBackup {
        val root = runCatching { json.parseToJsonElement(rawJson) }.getOrNull() as? JsonObject
            ?: throw IllegalArgumentException("Backup file is not valid JSON.")
        val itemsArray = root["items"] as? JsonArray
            ?: throw IllegalArgumentException("Backup file is missing an 'items' list.")

        val parsed = mutableListOf<SavedItemEntity>()
        var failed = 0
        for (element in itemsArray) {
            val obj = element as? JsonObject
            val entity = obj?.let { parseItem(it, nowEpochMs) }
            if (entity != null) {
                parsed += entity
            } else {
                failed++
            }
        }
        return ParsedBackup(items = parsed, failed = failed)
    }

    private fun parseItem(obj: JsonObject, nowEpochMs: Long): SavedItemEntity? {
        val id = obj.string("id")?.trim().orEmpty()
        val sourceLink = (obj.string("sourceLink") ?: obj.string("sourceUrl"))?.trim().orEmpty()
        if (id.isBlank() || sourceLink.isBlank()) return null

        val type = obj.string("type")
            ?.trim()
            ?.uppercase()
            ?.let { runCatching { SavedItemType.valueOf(it) }.getOrNull() }
            ?: SavedItemType.POST

        val contentHtml = obj.string("contentHtml").orEmpty()
        val rawExcerpt = obj.string("excerpt").orEmpty()
        val excerpt = rawExcerpt.ifBlank {
            if (contentHtml.isBlank()) ""
            else Jsoup.parse(contentHtml).text().replace(Regex("\\s+"), " ").trim().let { text ->
                if (text.length <= 240) text else text.take(240).substringBeforeLast(' ') + "..."
            }
        }
        val title = obj.string("title").orEmpty().ifBlank {
            if (type == SavedItemType.COMMENT) obj.string("author").orEmpty().ifBlank { "Anonymous" }
            else sourceLink
        }
        val author = obj.string("author").orEmpty()
        val parentTitle = obj.string("parentTitle").orEmpty()
        val categories = obj.string("categories").orEmpty()
        val commentCount = obj.int("commentCount")
        val publishedEpochMs = obj.long("publishedEpochMs")
            ?: parseTimestamp(obj.string("publishedAt"))
        val savedAtEpochMs = obj.long("savedAtEpochMs")
            ?: parseTimestamp(obj.string("savedAt"))
            ?: nowEpochMs

        return SavedItemEntity(
            id = id,
            type = type.name,
            sourceLink = sourceLink,
            title = title,
            author = author,
            publishedEpochMs = publishedEpochMs,
            categoriesCsv = categories,
            contentHtml = contentHtml,
            excerpt = excerpt,
            commentCount = commentCount,
            parentTitle = parentTitle,
            savedAtEpochMs = savedAtEpochMs,
        )
    }

    private fun parseTimestamp(raw: String?): Long? {
        if (raw.isNullOrBlank()) return null
        return runCatching { ZonedDateTime.parse(raw).toInstant().toEpochMilli() }
            .getOrElse { runCatching { Instant.parse(raw).toEpochMilli() }.getOrNull() }
    }

    private fun JsonObject.string(key: String): String? {
        val el = this[key] ?: return null
        if (el is JsonNull) return null
        return (el as? JsonPrimitive)?.contentOrNull
    }

    private fun JsonObject.long(key: String): Long? {
        val el = this[key] ?: return null
        if (el is JsonNull) return null
        return (el as? JsonPrimitive)?.longOrNull
    }

    private fun JsonObject.int(key: String): Int? {
        val el = this[key] ?: return null
        if (el is JsonNull) return null
        return (el as? JsonPrimitive)?.intOrNull
    }
}
