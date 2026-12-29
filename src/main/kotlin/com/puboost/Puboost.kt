package com.puboost

import android.content.Context
import android.content.SharedPreferences
import android.util.Log
import com.segment.analytics.kotlin.android.Analytics
import com.segment.analytics.kotlin.core.Analytics
import com.segment.analytics.kotlin.core.RequestFactory
import com.segment.analytics.kotlin.core.Telemetry
import java.net.HttpURLConnection
import java.net.URL
import java.util.UUID
import java.util.concurrent.Executors
import java.util.concurrent.atomic.AtomicInteger

/** This library's version. */
internal const val VERSION = "1.0.0"

/**
 * Sends your app's visits and events to Puboost.
 *
 * Call [start] once, in your `Application`'s `onCreate`. Nothing here throws into your app: a mistake is written to the
 * log under the tag `Puboost`.
 */
object Puboost {
    private const val TAG = "Puboost"

    @Volatile private var running: Running? = null

    /**
     * Starts sending. A second call does nothing.
     *
     * @param context Your application.
     * @param key The key Puboost shows for this app.
     * @param options Settings most apps leave alone.
     */
    @JvmStatic
    @JvmOverloads
    @Synchronized
    fun start(context: Context, key: String, options: PuboostOptions = PuboostOptions()) {
        if (running != null) return
        val parts = AppKey.parse(key)
        if (parts == null) {
            Log.e(TAG, "That isn't a Puboost app key, so nothing will be sent. Copy it again from Puboost, Data sources.")
            return
        }
        running = Running(context.applicationContext, parts, options)
    }

    /**
     * Says a screen was opened.
     *
     * @param name The screen, such as `Home`.
     * @param properties Anything else about it.
     */
    @JvmStatic
    @JvmOverloads
    fun screen(name: String, properties: Map<String, Any?> = emptyMap()) = started { it.analytics.screen(name, toJson(properties)) }

    /**
     * Says the person did something.
     *
     * @param name What they did, such as `order_placed`.
     * @param properties Its details, such as an order's id, value and currency. Leave out emails and phone numbers: give
     *   those to [identify].
     */
    @JvmStatic
    @JvmOverloads
    fun track(name: String, properties: Map<String, Any?> = emptyMap()) = started { it.analytics.track(name, toJson(properties)) }

    /**
     * Says who is using the app, after they sign in or give you their details. Puboost finds them in Contacts, or adds
     * them, and joins what they did before. It is not a yes to marketing.
     *
     * @param phone Their mobile number, with the country code.
     * @param email Their email address. A phone or an email is needed.
     * @param name Their name.
     * @param fields Anything else to keep on their contact, such as a city.
     */
    @JvmStatic
    @JvmOverloads
    fun identify(phone: String? = null, email: String? = null, name: String? = null, fields: Map<String, String> = emptyMap()) = started {
        val person = Person.of(phone, email, name, fields)
        if (person == null) Log.w(TAG, "identify needs a phone number or an email.") else it.identify(person)
    }

    /** Forgets who is using the app. Call it when they sign out. */
    @JvmStatic
    fun reset() = started { it.reset() }

    /**
     * Turns sending on or off, such as after the person answers your consent screen. Your app keeps their answer and
     * passes it each time it starts.
     *
     * @param enabled Whether to send.
     */
    @JvmStatic
    fun setEnabled(enabled: Boolean) = started { it.analytics.enabled = enabled }

    /** Sends what is waiting now, instead of within 30 seconds. */
    @JvmStatic
    fun flush() = started { it.analytics.flush() }

    private inline fun started(act: (Running) -> Unit) {
        val now = running
        if (now == null) Log.w(TAG, "Call Puboost.start first.") else act(now)
    }
}

/** Adds what Puboost asks of every request: the visitor's address is never kept. */
private class PuboostRequests : RequestFactory() {
    override fun openConnection(url: String): HttpURLConnection =
        super.openConnection(url).apply { setRequestProperty("X-IP-Policy", "remove") }
}

/** Everything that exists once the app has started Puboost. */
private class Running(context: Context, private val key: AppKey, private val options: PuboostOptions) {
    val analytics: Analytics
    private val memory: SharedPreferences = context.getSharedPreferences("com.puboost", Context.MODE_PRIVATE)
    private val worker = Executors.newSingleThreadExecutor { task -> Thread(task, "Puboost").apply { isDaemon = true } }

    /** Moves on at each sign-out, so an answer about the last person is never used for the next. */
    private val turn = AtomicInteger()

    init {
        // The library underneath reports on itself to its maker unless told not to.
        Telemetry.enable = false
        val host = "${options.eventsHost}/v1"
        analytics = Analytics(key.writeKey, context) {
            apiHost = host
            cdnHost = host
            trackApplicationLifecycleEvents = options.lifecycleEvents
            collectDeviceId = false
            requestFactory = PuboostRequests()
        }
        analytics.add(PrivacyPlugin())
        if (!options.enabled) analytics.enabled = false
    }

    fun identify(person: Person) {
        val asked = turn.get()
        worker.execute {
            val fingerprint = person.fingerprint(salt())
            if (asked != turn.get() || !analytics.enabled || memory.getString(SENT, null) == fingerprint) return@execute
            val contact = Identifier(::post, Thread::sleep).contactOf(person) ?: return@execute
            synchronized(turn) {
                if (asked != turn.get()) return@execute
                analytics.identify(contact)
                memory.edit().putString(SENT, fingerprint).apply()
            }
        }
    }

    fun reset() {
        synchronized(turn) {
            turn.incrementAndGet()
            memory.edit().remove(SENT).apply()
            analytics.reset()
        }
    }

    private fun salt(): String = memory.getString(SALT, null) ?: UUID.randomUUID().toString().also { memory.edit().putString(SALT, it).apply() }

    private fun post(body: String): Answer {
        val connection = URL("${options.siteUrl}/api/identify/${key.sourceId}").openConnection() as HttpURLConnection
        try {
            connection.requestMethod = "POST"
            connection.connectTimeout = 15_000
            connection.readTimeout = 20_000
            connection.doOutput = true
            connection.setRequestProperty("Content-Type", "application/json")
            connection.outputStream.use { it.write(body.toByteArray()) }
            val code = connection.responseCode
            return Answer(code, if (code == 200) connection.inputStream.use { it.reader().readText() } else "")
        } finally {
            connection.disconnect()
        }
    }

    private companion object {
        const val SALT = "salt"
        const val SENT = "sent"
    }
}
