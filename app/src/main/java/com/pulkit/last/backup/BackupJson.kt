package com.pulkit.last.backup

import android.util.JsonReader
import android.util.JsonToken
import android.util.JsonWriter
import com.pulkit.last.*
import java.io.*
import java.nio.ByteBuffer

private const val FORMAT = "com.pulkit.last.backup"
private const val MALFORMED = "Invalid JSON, missing fields or incorrect field types."

internal fun InputStream.bounded(): ByteArray {
    val out = ByteArrayOutputStream()
    val buffer = ByteArray(8192)
    while (true) {
        val n = read(buffer)
        if (n < 0) return out.toByteArray()
        valid(n > 0, "Unable to read the entire backup.")
        valid(n <= LIMIT - out.size(), SIZE_ERROR)
        out.write(buffer, 0, n)
    }
}

// Both external export paths must pass the same decoder at the same instant.
internal fun Backup.portableBytes(now: Long = System.currentTimeMillis()): ByteArray {
    val bytes = validate(now).encode()
    valid(decodeBackup(bytes, now) == this, "Cannot verify a complete backup. No data was omitted.")
    return bytes
}

internal fun Backup.encode(): ByteArray {
    checkCapacity(activities.size.toLong() + logs.size)
    val bytes = ByteArrayOutputStream()
    val output = object : OutputStream() {
        override fun write(b: Int) = write(byteArrayOf(b.toByte()), 0, 1)
        override fun write(b: ByteArray, off: Int, len: Int) {
            valid(len <= LIMIT - bytes.size(), SIZE_ERROR)
            bytes.write(b, off, len)
        }
    }
    JsonWriter(OutputStreamWriter(output, Charsets.UTF_8.newEncoder())).use { w ->
        w.setIndent("  ")
        w.beginObject()
        w.name("format").value(FORMAT)
        w.name("version").value(1L)
        w.name("createdAt").value(createdAt)
        w.name("appVersion").value(appVersion)
        w.name("activities").beginArray()
        for (a in activities) {
            w.beginObject()
            w.name("id").value(a.id)
            w.name("name").value(a.name)
            w.name("iconKey").value(a.icon)
            w.name("colorKey").value(a.color)
            w.name("preferredIntervalDays").value(a.interval as Number?)
            w.name("createdAt").value(a.createdAt)
            w.name("archived").value(a.archived)
            w.endObject()
        }
        w.endArray()
        w.name("logs").beginArray()
        for (l in logs) {
            w.beginObject()
            w.name("id").value(l.id)
            w.name("activityId").value(l.activityId)
            w.name("occurredAt").value(l.occurredAt)
            w.name("recordedDate").value(l.recordedDate)
            w.name("recordedZoneId").value(l.zone)
            w.name("note").value(l.note)
            w.endObject()
        }
        w.endArray()
        w.name("preferences").beginObject()
        w.name("theme").value(preferences.theme.name.uppercase())
        w.name("layout").value(preferences.layout.name)
        w.name("sort").value(preferences.sort.name)
        w.name("haptics").value(preferences.haptics)
        w.name("pins").beginArray()
        preferences.pins.sorted().forEach { w.value(it) }
        w.endArray()
        w.name("order").beginArray()
        preferences.order.forEach { w.value(it) }
        w.endArray()
        w.endObject()
        w.endObject()
    }
    return bytes.toByteArray()
}

// Only descend into objects and arrays at their exact schema positions.
private fun JsonReader.fields(expected: String, field: (String) -> Unit) {
    val keys = expected.split(' ').toMutableSet()
    beginObject()
    while (hasNext()) {
        val key = nextName()
        valid(keys.remove(key), "Unknown or repeated field.")
        field(key)
    }
    endObject()
    valid(keys.isEmpty(), MALFORMED)
}

private fun JsonReader.string(): String {
    valid(peek() == JsonToken.STRING, MALFORMED)
    return nextString().also { valid(Charsets.UTF_8.newEncoder().canEncode(it), MALFORMED) }
}

private fun JsonReader.number(): Long {
    valid(peek() == JsonToken.NUMBER, MALFORMED)
    return nextString().toLong()
}

private fun <T> JsonReader.array(read: JsonReader.() -> T): List<T> {
    beginArray()
    val list = ArrayList<T>()
    while (hasNext()) {
        valid(list.size < MAX_ROWS, COUNT_ERROR)
        list.add(read())
    }
    endArray()
    return list
}

private fun JsonReader.item(): Item {
    var row = Item("", "", "", "", null, 0, false)
    fields("id name iconKey colorKey preferredIntervalDays createdAt archived") {
        row = when (it) {
            "id" -> row.copy(id = string())
            "name" -> row.copy(name = string())
            "iconKey" -> row.copy(icon = string())
            "colorKey" -> row.copy(color = string())
            "createdAt" -> row.copy(createdAt = number())
            "archived" -> row.copy(archived = nextBoolean())
            else -> if (peek() == JsonToken.NULL) { nextNull(); row }
                else row.copy(interval = Math.toIntExact(number()))
        }
    }
    return row
}

private fun JsonReader.entry(): Entry {
    var row = Entry("", "", 0, "", "", null)
    fields("id activityId occurredAt recordedDate recordedZoneId note") {
        row = when (it) {
            "id" -> row.copy(id = string())
            "activityId" -> row.copy(activityId = string())
            "occurredAt" -> row.copy(occurredAt = number())
            "recordedDate" -> row.copy(recordedDate = string())
            "recordedZoneId" -> row.copy(zone = string())
            else -> if (peek() == JsonToken.NULL) { nextNull(); row } else row.copy(note = string())
        }
    }
    return row
}

private fun JsonReader.settings(): Settings {
    var p = Settings()
    fields("theme layout sort haptics pins order") {
        p = when (it) {
            "theme" -> {
                val key = string()
                p.copy(theme = Appearance.entries.single { mode -> mode.name.uppercase() == key })
            }
            "layout" -> p.copy(layout = Layout.valueOf(string()))
            "sort" -> p.copy(sort = Sort.valueOf(string()))
            "haptics" -> p.copy(haptics = nextBoolean())
            "order" -> p.copy(order = array { string() })
            else -> {
                val pins = array { string() }
                valid(pins.distinct().size == pins.size, "Duplicate pin.")
                p.copy(pins = pins.toSet())
            }
        }
    }
    return p
}

internal fun decodeBackup(bytes: ByteArray, now: Long = System.currentTimeMillis()): Backup {
    valid(bytes.size <= LIMIT, SIZE_ERROR)
    try {
        val source = Charsets.UTF_8.newDecoder().decode(ByteBuffer.wrap(bytes)).toString()
        // Android's reader accepts some non-JSON escapes and unescaped controls.
        var quoted = false
        var escaped = false
        var i = 0
        while (i < source.length) {
            val c = source[i++]
            when {
                escaped -> {
                    valid(c in "\"\\/bfnrtu", MALFORMED)
                    escaped = false
                }
                c == '"' -> quoted = !quoted
                quoted && c == '\\' -> escaped = true
                quoted -> valid(c >= ' ', MALFORMED)
                c == 't' || c == 'f' || c == 'n' -> {
                    val word = when (c) { 't' -> "true"; 'f' -> "false"; else -> "null" }
                    valid(source.startsWith(word, i - 1), MALFORMED)
                    i += word.length - 1
                }
                else -> valid(c in "0123456789-{}[]:, \t\r\n", MALFORMED)
            }
        }
        return JsonReader(StringReader(source)).use {
            with(it) {
                var result = Backup(0, "", emptyList(), emptyList(), Settings())
                fields("format version createdAt appVersion activities logs preferences") { key ->
                    when (key) {
                        "format" -> valid(string() == FORMAT, "Choose a LAST. backup.")
                        "version" -> valid(number() == 1L, "Unsupported backup version. Expected version 1.")
                        "createdAt" -> result = result.copy(createdAt = number())
                        "appVersion" -> result = result.copy(appVersion = string())
                        "activities" -> result = result.copy(activities = array { item() })
                        "logs" -> result = result.copy(logs = array { entry() })
                        "preferences" -> result = result.copy(preferences = settings())
                    }
                }
                valid(peek() == JsonToken.END_DOCUMENT, MALFORMED)
                result.validate(now)
            }
        }
    } catch (invalid: InvalidBackup) {
        throw invalid
    } catch (_: Exception) {
        throw InvalidBackup(MALFORMED)
    }
}
