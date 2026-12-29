package com.puboost

import kotlinx.serialization.json.Json
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.JsonPrimitive
import java.io.IOException

/**
 * What Puboost answered.
 *
 * @property code The HTTP status.
 * @property body The text of the answer.
 */
internal class Answer(val code: Int, val body: String)

/**
 * Asks Puboost which contact a person is.
 *
 * @param post Sends the request and gives the answer; throws [IOException] when there is no connection.
 * @param wait Waits before another try, in milliseconds.
 */
internal class Identifier(private val post: (String) -> Answer, private val wait: (Long) -> Unit) {
    /**
     * Finds or adds the contact, trying again when the phone is offline or Puboost is busy.
     *
     * @param person Who is using the app.
     * @return The contact's id in Puboost, or `null` when it could not be told.
     */
    fun contactOf(person: Person): String? {
        for (pause in PAUSES) {
            if (pause > 0) wait(pause)
            val answer = try {
                post(person.json())
            } catch (_: IOException) {
                continue
            }
            if (answer.code == 200) return idIn(answer.body)
            if (answer.code != 429 && answer.code < 500) return null
        }
        return null
    }

    private fun idIn(body: String): String? = try {
        ((Json.parseToJsonElement(body) as? JsonObject)?.get("id") as? JsonPrimitive)?.takeIf { it.isString }?.content?.takeIf(String::isNotEmpty)
    } catch (_: IllegalArgumentException) {
        null
    }

    private companion object {
        val PAUSES = longArrayOf(0, 2_000, 10_000, 30_000)
    }
}
