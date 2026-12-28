package com.taskflow.app.core.deeplink

import com.taskflow.app.core.data.Priority
import java.net.URLDecoder
import java.nio.charset.StandardCharsets

/** Prefill carried by a taskflow://add link. Never saves by itself. */
data class AddTaskLink(
    val title: String? = null,
    val date: String? = null,
    val project: String? = null,
    val priority: Priority? = null,
)

/**
 * Pure parser for `taskflow://add?title=&date=&project=&priority=`
 * (host `new` is the legacy alias; `category` aliases `project`,
 * `text` aliases `title`). Unknown hosts/params are ignored,
 * malformed input returns null. Date is kept as text: the composer
 * resolves ISO or natural language ("tomorrow 5pm") so timezone
 * handling lives in one place.
 */
/**
 * Pure parser for `taskflow://edit?id=<task-id>` (also
 * `taskflow://edit/<task-id>`), used by widget task rows.
 * Returns the task id, or null for anything else. Opening the
 * link only opens that task in the composer for review.
 */
fun parseEditTaskUri(uri: String): String? {
    val trimmed = uri.trim()
    val schemeEnd = trimmed.indexOf("://")
    if (schemeEnd <= 0) return null
    if (!trimmed.substring(0, schemeEnd).equals("taskflow", ignoreCase = true)) return null
    val rest = trimmed.substring(schemeEnd + 3)
    val host = rest.substringBefore('?').substringBefore('/').lowercase()
    if (host != "edit") return null
    val pathId = rest.substringBefore('?').substringAfter('/', "")
    val query = rest.substringAfter('?', "")
    var queryId: String? = null
    for (pair in query.split('&')) {
        if (pair.substringBefore('=').lowercase() == "id") {
            queryId = pair.substringAfter('=', "")
        }
    }
    val raw = (queryId?.takeIf { it.isNotEmpty() } ?: pathId).trim()
    if (raw.isEmpty()) return null
    return runCatching {
        URLDecoder.decode(raw, StandardCharsets.UTF_8.name())
    }.getOrDefault(raw).trim().takeIf { it.isNotEmpty() }
}

fun parseAddTaskUri(uri: String): AddTaskLink? {
    val trimmed = uri.trim()
    val schemeEnd = trimmed.indexOf("://")
    if (schemeEnd <= 0) return null
    if (!trimmed.substring(0, schemeEnd).equals("taskflow", ignoreCase = true)) return null
    val rest = trimmed.substring(schemeEnd + 3)
    val host = rest.substringBefore('?').substringBefore('/').lowercase()
    if (host != "add" && host != "new") return null
    val query = rest.substringAfter('?', "")
    val params = mutableMapOf<String, String>()
    for (pair in query.split('&')) {
        if (pair.isEmpty()) continue
        val key = pair.substringBefore('=').lowercase()
        val raw = pair.substringAfter('=', "")
        val value = runCatching {
            URLDecoder.decode(raw, StandardCharsets.UTF_8.name())
        }.getOrDefault(raw).trim()
        if (key.isNotEmpty() && value.isNotEmpty()) params[key] = value
    }
    return AddTaskLink(
        title = params["title"] ?: params["text"],
        date = params["date"] ?: params["due"],
        project = params["project"] ?: params["category"],
        priority = when (params["priority"]?.lowercase()) {
            "low" -> Priority.LOW
            "medium", "med", "normal" -> Priority.MEDIUM
            "high" -> Priority.HIGH
            "none" -> Priority.NONE
            else -> null
        },
    )
}
