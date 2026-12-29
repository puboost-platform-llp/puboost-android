package com.puboost

import com.segment.analytics.kotlin.core.Analytics
import com.segment.analytics.kotlin.core.BaseEvent
import com.segment.analytics.kotlin.core.platform.Plugin
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.buildJsonObject
import kotlinx.serialization.json.put

/** Takes ids that belong to the phone, not to the visit, off every event before it leaves the phone. */
internal class PrivacyPlugin : Plugin {
    override val type: Plugin.Type = Plugin.Type.Enrichment
    override lateinit var analytics: Analytics

    override fun execute(event: BaseEvent): BaseEvent {
        event.context = cleanContext(event.context)
        return event
    }
}

private val PHONE_IDS = setOf("id", "advertisingId", "adTrackingEnabled", "token", "name")

/**
 * Leaves out the phone's own ids and its name, and says which library sent the event.
 *
 * @param context What is known about the phone and app.
 * @return The same, without them.
 */
internal fun cleanContext(context: JsonObject): JsonObject {
    val kept = context.toMutableMap()
    (kept["device"] as? JsonObject)?.let { device -> kept["device"] = JsonObject(device.filterKeys { it !in PHONE_IDS }) }
    kept["library"] = buildJsonObject {
        put("name", "puboost-android")
        put("version", VERSION)
    }
    return JsonObject(kept)
}
