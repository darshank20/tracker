package com.darshan.tracker.share

import android.util.Base64
import com.darshan.tracker.data.Category
import com.darshan.tracker.data.Task
import org.json.JSONArray
import org.json.JSONObject

data class ImportedTask(
    val title: String,
    val notes: String,
    val category: Category,
    val isRecurring: Boolean
)

/**
 * Turns a checklist into a human-readable text message with an embedded machine-readable
 * import code, and parses that code back out of shared text.
 */
object ShareCodec {

    private const val PREFIX = "TRACKERv1:"

    fun export(tasks: List<Task>, listName: String): String {
        val lines = buildString {
            append("📋 ").append(listName).append(" — shared from Tracker\n\n")
            for (task in tasks) {
                append("⬜ ").append(task.category.emoji).append(' ').append(task.title)
                if (task.notes.isNotBlank()) append(" — ").append(task.notes)
                append('\n')
            }
            append("\nHave the Tracker app? Import this checklist with the code below:\n")
            append(encode(tasks))
        }
        return lines
    }

    fun encode(tasks: List<Task>): String {
        val array = JSONArray()
        for (task in tasks) {
            array.put(
                JSONObject()
                    .put("t", task.title)
                    .put("n", task.notes)
                    .put("c", task.category.name)
                    .put("r", task.isRecurring)
            )
        }
        val json = JSONObject().put("v", 1).put("tasks", array).toString()
        val encoded = Base64.encodeToString(json.toByteArray(Charsets.UTF_8), Base64.NO_WRAP)
        return PREFIX + encoded
    }

    /** Extracts and decodes the import code from arbitrary shared text, or null if absent/invalid. */
    fun tryImport(text: String): List<ImportedTask>? {
        val start = text.indexOf(PREFIX)
        if (start < 0) return null
        val code = text.substring(start + PREFIX.length)
            .takeWhile { !it.isWhitespace() }
        return try {
            val json = String(Base64.decode(code, Base64.NO_WRAP), Charsets.UTF_8)
            val root = JSONObject(json)
            val array = root.getJSONArray("tasks")
            val result = ArrayList<ImportedTask>(array.length())
            for (i in 0 until array.length()) {
                val obj = array.getJSONObject(i)
                result.add(
                    ImportedTask(
                        title = obj.getString("t"),
                        notes = obj.optString("n", ""),
                        category = runCatching { Category.valueOf(obj.getString("c")) }
                            .getOrDefault(Category.HEALTH),
                        isRecurring = obj.optBoolean("r", true)
                    )
                )
            }
            result.ifEmpty { null }
        } catch (_: Exception) {
            null
        }
    }
}
