package com.puboost

import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.buildJsonObject
import kotlinx.serialization.json.put
import kotlinx.serialization.json.putJsonObject
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotEquals
import org.junit.Assert.assertNull
import org.junit.Test
import java.io.IOException
import java.util.Date

private const val SOURCE = "0a1b2c3d-0000-4000-8000-00000000abcd"

class AppKeyTest {
    @Test fun readsAKeyAsPasted() = assertEquals(AppKey(SOURCE, "id:secret"), AppKey.parse(" ${SOURCE.uppercase()}.id:secret\n"))

    @Test fun refusesAnythingElse() {
        for (bad in listOf("", "id:secret", SOURCE, "$SOURCE.", "$SOURCE.secret", "$SOURCE.a:b:c", "$SOURCE.a: b", "x.$SOURCE.a:b")) assertNull(bad, AppKey.parse(bad))
    }
}

class JsonTest {
    @Test fun keepsEachKindOfValue() {
        val json = toJson(
            mapOf(
                "order_id" to "1042", "value" to 499, "tax" to 1.5, "gift" to true, "note" to null, "bad" to Double.NaN,
                "worse" to Float.POSITIVE_INFINITY, "small" to 2f, "items" to listOf(mapOf("item_id" to "a")), "tags" to arrayOf("x"),
                "at" to Date(0), "other" to StringBuilder("text"), "ready" to buildJsonObject { put("a", 1) },
            ),
        )
        assertEquals(
            """{"order_id":"1042","value":499,"tax":1.5,"gift":true,"note":null,"bad":null,"worse":null,"small":2.0,"items":[{"item_id":"a"}],"tags":["x"],"at":"1970-01-01T00:00:00.000Z","other":"text","ready":{"a":1}}""",
            json.toString(),
        )
    }
}

class PersonTest {
    @Test fun needsAPhoneOrAnEmail() {
        assertNull(Person.of(null, " ", "Asha", mapOf("city" to "Pune")))
        assertEquals("""{"phone":"+915550012345"}""", Person.of(" +915550012345 ", "", null, emptyMap())?.json())
    }

    @Test fun sendsEverythingKnownInAFixedOrder() {
        val person = Person.of(null, "asha@example.in", "Asha", mapOf("plan" to "Gold", "city" to "Pune"))
        assertEquals("""{"email":"asha@example.in","name":"Asha","fields":{"city":"Pune","plan":"Gold"}}""", person?.json())
    }

    @Test fun fingerprintsDifferByPersonAndPhone() {
        val one = Person.of(null, "a@example.in", null, emptyMap())!!
        assertEquals(one.fingerprint("s"), Person.of(null, "a@example.in", "", emptyMap())!!.fingerprint("s"))
        assertNotEquals(one.fingerprint("s"), one.fingerprint("t"))
        assertNotEquals(one.fingerprint("s"), Person.of(null, "b@example.in", null, emptyMap())!!.fingerprint("s"))
    }
}

class IdentifierTest {
    private val person = Person.of(null, "asha@example.in", null, emptyMap())!!
    private val waits = mutableListOf<Long>()

    private fun ask(vararg answers: Answer?): String? {
        val left = answers.toMutableList()
        return Identifier({ left.removeAt(0) ?: throw IOException("offline") }, { waits += it }).contactOf(person)
    }

    @Test fun givesTheContact() {
        assertEquals("c1", ask(Answer(200, """{"id":"c1"}""")))
        assertEquals(emptyList<Long>(), waits)
    }

    @Test fun triesAgainWhenOfflineOrBusy() {
        assertEquals("c1", ask(null, Answer(503, ""), Answer(429, ""), Answer(200, """{"id":"c1"}""")))
        assertEquals(listOf(2_000L, 10_000L, 30_000L), waits)
    }

    @Test fun givesUpAfterFourTriesOrARefusal() {
        assertNull(ask(null, null, null, null))
        assertNull(ask(Answer(204, "")))
        assertNull(ask(Answer(403, "")))
    }

    @Test fun neverTakesAnAnswerItCannotRead() {
        for (body in listOf("", "[]", "{}", "{", """{"id":7}""", """{"id":""}""")) assertNull(body, ask(Answer(200, body)))
    }
}

class PrivacyTest {
    @Test fun takesThePhonesOwnIdsOff() {
        val context = buildJsonObject {
            putJsonObject("device") {
                put("id", "x"); put("advertisingId", "y"); put("name", "Asha's phone"); put("model", "Pixel 8"); put("type", "android")
            }
            put("locale", "en-IN")
        }
        assertEquals("""{"device":{"model":"Pixel 8","type":"android"},"locale":"en-IN","library":{"name":"puboost-android","version":"1.0.0"}}""", cleanContext(context).toString())
        assertEquals("""{"library":{"name":"puboost-android","version":"1.0.0"}}""", cleanContext(JsonObject(emptyMap())).toString())
    }
}
