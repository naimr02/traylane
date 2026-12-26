package com.naimr02.traylane.web

import android.util.JsonReader
import android.util.JsonToken
import java.io.IOException
import java.io.StringReader

private const val MAX_JSON_DEPTH = 6

/**
 * Reads a request body into maps, lists, strings, longs, booleans and nulls. The depth limit stops
 * a deeply nested body from overflowing the stack.
 */
fun parseJsonObject(body: ByteArray): Map<String, Any?> = try {
    JsonReader(StringReader(String(body, Charsets.UTF_8))).use { reader ->
        if (reader.peek() != JsonToken.BEGIN_OBJECT) throw HttpException(400)
        val value = reader.readMap(1)
        if (reader.peek() != JsonToken.END_DOCUMENT) throw HttpException(400)
        value
    }
} catch (_: IOException) {
    throw HttpException(400)
} catch (_: IllegalStateException) {
    throw HttpException(400)
}

private fun JsonReader.readMap(depth: Int): Map<String, Any?> {
    val values = LinkedHashMap<String, Any?>()
    beginObject()
    while (hasNext()) values[nextName()] = readValue(depth + 1)
    endObject()
    return values
}

private fun JsonReader.readValue(depth: Int): Any? {
    if (depth > MAX_JSON_DEPTH) throw HttpException(400)
    return when (peek()) {
        JsonToken.BEGIN_OBJECT -> readMap(depth)
        JsonToken.BEGIN_ARRAY -> buildList {
            beginArray()
            while (hasNext()) add(readValue(depth + 1))
            endArray()
        }
        JsonToken.STRING -> nextString()
        JsonToken.NUMBER -> nextString().toLongOrNull() ?: throw HttpException(400)
        JsonToken.BOOLEAN -> nextBoolean()
        JsonToken.NULL -> {
            nextNull()
            null
        }
        else -> throw HttpException(400)
    }
}
