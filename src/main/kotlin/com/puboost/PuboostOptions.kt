package com.puboost

/**
 * Settings for [Puboost.start]. Most apps need none of them.
 *
 * @property enabled Pass `false` to send nothing until the person agrees, then call [Puboost.setEnabled].
 * @property lifecycleEvents Whether installs, opens and updates of the app are sent by themselves.
 * @property eventsHost Where events go. Change it only when Puboost asks you to.
 * @property siteUrl Where [Puboost.identify] asks. Change it only when Puboost asks you to.
 */
class PuboostOptions @JvmOverloads constructor(
    val enabled: Boolean = true,
    val lifecycleEvents: Boolean = true,
    val eventsHost: String = "events.puboost.com",
    val siteUrl: String = "https://www.puboost.com",
)
