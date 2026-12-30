package com.marginalreader.app.ui.settings

import com.marginalreader.app.domain.model.SavedItem
import kotlinx.coroutines.ensureActive
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.buildJsonObject
import kotlinx.serialization.json.put
import java.io.File
import kotlin.coroutines.coroutineContext

/** Writes a bounded page at a time so export memory doesn't grow with the library. */
internal object SavedItemsExporter {
    const val PAGE_SIZE = 50

    private val json = Json

    suspend fun write(
        file: File,
        loadPage: suspend (limit: Int, offset: Int) -> List<SavedItem>,
    ): Int {
        var offset = 0
        var itemCount = 0
        var firstItem = true

        file.bufferedWriter().use { writer ->
            writer.appendLine("{")
            writer.appendLine("  \"app\": \"Marginal Reader\",")
            writer.appendLine("  \"schemaVersion\": $SCHEMA_VERSION,")
            writer.appendLine("  \"exportedAtEpochMs\": ${System.currentTimeMillis()},")
            writer.appendLine("  \"items\": [")

            while (true) {
                coroutineContext.ensureActive()
                val page = loadPage(PAGE_SIZE, offset)
                if (page.isEmpty()) break

                page.forEach { item ->
                    if (!firstItem) writer.appendLine(",")
                    writer.append("    ")
                    writer.append(json.encodeToString(JsonObject.serializer(), item.toExportJson()))
                    firstItem = false
                    itemCount++
                }

                offset += page.size
                if (page.size < PAGE_SIZE) break
            }

            if (!firstItem) writer.appendLine()
            writer.appendLine("  ],")
            writer.appendLine("  \"itemCount\": $itemCount")
            writer.appendLine("}")
        }

        return itemCount
    }

    const val SCHEMA_VERSION = 2

    private fun SavedItem.toExportJson(): JsonObject = buildJsonObject {
        put("id", id)
        put("type", type.name)
        put("sourceLink", sourceLink)
        put("title", title)
        put("author", author)
        put("parentTitle", parentTitle)
        put("excerpt", excerpt)
        put("savedAtEpochMs", savedAtEpochMs)
        put("contentHtml", contentHtml.ifBlank { post?.contentHtml.orEmpty() })
        put("publishedEpochMs", publishedEpochMs ?: post?.publishedAt?.toInstant()?.toEpochMilli())
        put("publishedAt", post?.publishedAt?.toString())
        put("categories", post?.categories?.joinToString("|").orEmpty())
        put("commentCount", post?.commentCount)
    }
}
