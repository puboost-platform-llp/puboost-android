package com.puboost

/**
 * The key Puboost shows for one app: `<source id>.<write key>`.
 *
 * @property sourceId The app's source in Puboost, which [Puboost.identify] names.
 * @property writeKey The key its events are sent with.
 */
internal data class AppKey(val sourceId: String, val writeKey: String) {
    companion object {
        private val SHAPE = Regex("^([0-9a-fA-F]{8}(?:-[0-9a-fA-F]{4}){3}-[0-9a-fA-F]{12})\\.([^\\s:/]+:[^\\s:/]+)$")

        /**
         * Reads the key as pasted.
         *
         * @param text The key from Puboost, Data sources.
         * @return Its two parts, or `null` when it isn't a Puboost app key.
         */
        fun parse(text: String): AppKey? = SHAPE.find(text.trim())?.destructured?.let { (source, key) -> AppKey(source.lowercase(), key) }
    }
}
