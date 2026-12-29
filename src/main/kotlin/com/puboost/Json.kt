package com.puboost

import kotlinx.serialization.json.JsonArray
import kotlinx.serialization.json.JsonElement
import kotlinx.serialization.json.JsonNull
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.JsonPrimitive
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import java.util.TimeZone

/**
 * Turns an event's properties into JSON.
 *
 * @param values The properties, as the app gave them.
 * @return The same properties as JSON.
 */
internal fun toJson(values: Map<*, *>): JsonObject = JsonObject(values.entries.associate { (name, value) -> name.toString() to element(value) })

private fun element(value: Any?): JsonElement = when (value) {
    null -> JsonNull
    is JsonElement -> value
    is String -> JsonPrimitive(value)
    is Boolean -> JsonPrimitive(value)
    is Double -> if (value.isNaN() || value.isInfinite()) JsonNull else JsonPrimitive(value)
    is Float -> if (value.isNaN() || value.isInfinite()) JsonNull else JsonPrimitive(value)
    is Number -> JsonPrimitive(value)
    is Map<*, *> -> toJson(value)
    is Iterable<*> -> JsonArray(value.map(::element))
    is Array<*> -> JsonArray(value.map(::element))
    is Date -> JsonPrimitive(iso(value))
    else -> JsonPrimitive(value.toString())
}

private fun iso(date: Date): String =
    SimpleDateFormat("yyyy-MM-dd'T'HH:mm:ss.SSS'Z'", Locale.US).apply { timeZone = TimeZone.getTimeZone("UTC") }.format(date)
