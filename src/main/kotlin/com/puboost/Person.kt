package com.puboost

import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.JsonPrimitive
import kotlinx.serialization.json.buildJsonObject
import kotlinx.serialization.json.put
import java.security.MessageDigest

/** Who is using the app, as [Puboost.identify] was told. */
internal class Person private constructor(private val body: JsonObject) {
    /** The request Puboost reads. */
    fun json(): String = body.toString()

    /**
     * A fingerprint that says whether the same person was already sent, without keeping their details on the phone.
     *
     * @param salt A random value kept only on this phone.
     * @return The fingerprint.
     */
    fun fingerprint(salt: String): String =
        MessageDigest.getInstance("SHA-256").digest((salt + json()).toByteArray()).joinToString("") { "%02x".format(it) }

    companion object {
        /**
         * Reads what the app knows about the person.
         *
         * @param phone Their mobile number.
         * @param email Their email address.
         * @param name Their name.
         * @param fields Anything else to keep on the contact.
         * @return The person, or `null` with neither a phone nor an email, since Puboost could not tell who they are.
         */
        fun of(phone: String?, email: String?, name: String?, fields: Map<String, String>): Person? {
            val number = phone.filled()
            val address = email.filled()
            if (number == null && address == null) return null
            return Person(
                buildJsonObject {
                    number?.let { put("phone", it) }
                    address?.let { put("email", it) }
                    name.filled()?.let { put("name", it) }
                    if (fields.isNotEmpty()) put("fields", JsonObject(fields.toSortedMap().mapValues { JsonPrimitive(it.value) }))
                },
            )
        }

        private fun String?.filled(): String? = this?.trim()?.takeIf(String::isNotEmpty)
    }
}
