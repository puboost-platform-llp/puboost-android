package com.puboost

import android.app.Application
import androidx.test.core.app.ApplicationProvider
import org.junit.Assume.assumeFalse
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

/** Sends a sample visit to a real Puboost source. It runs only when `PUBOOST_LIVE_KEY` names one. */
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [34])
class LiveTest {
    @Test fun sendsASampleVisit() {
        val key = System.getenv("PUBOOST_LIVE_KEY")
        assumeFalse("No live key", key.isNullOrEmpty())
        Puboost.start(ApplicationProvider.getApplicationContext<Application>(), key!!)
        Puboost.screen("Home")
        Puboost.track("sample_order", mapOf("order_id" to "1042", "value" to 499, "currency" to "INR"))
        Puboost.identify(phone = "+915550012346", name = "Sample Shopper")
        Thread.sleep(8_000)
        Puboost.flush()
        Thread.sleep(8_000)
    }
}
