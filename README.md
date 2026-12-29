# Puboost for Android

Sends your Android app's visits and events to [Puboost](https://www.puboost.com). It needs Android 5 (API 21) or later.

## Set it up

1. In `settings.gradle`, add JitPack under `dependencyResolutionManagement`, `repositories`:

   ```kotlin
   maven { url = uri("https://jitpack.io") }
   ```

2. In your app module's `build.gradle`, add the library under `dependencies`, then sync:

   ```kotlin
   implementation("com.puboost:puboost-android:1.0.0")
   ```

3. Start it in your `Application`'s `onCreate`, with the key Puboost shows for this app under **Data sources**.

   ```kotlin
   import com.puboost.Puboost

   Puboost.start(this, key = "YOUR-KEY")
   ```

## Say what happens

```kotlin
Puboost.screen("Home")

Puboost.track("order_placed", mapOf(
  "order_id" to "1042",
  "value" to 499,
  "currency" to "INR"
))
```

## Say who it is

After someone signs in or gives you their details. It needs a phone number or an email.

```kotlin
Puboost.identify(phone = user.phone, email = user.email)
```

When they sign out, call `Puboost.reset()`.

## What it sends

- Each screen and event you name, and, unless you turn it off, when the app is installed, opened or updated.
- The app's name and version, the phone's model and system version, its language and time zone, and whether it is on Wi-Fi.
- What you pass to `identify`, only when you call it.

It takes the phone's own id, its name and any advertising id off every event, and asks Puboost not to keep the address
the event came from. Leave emails and phone numbers out of events: give them to `identify`.

## Asking first

If you ask people before measuring, start switched off and turn it on after they agree. Keep their answer in your app and
pass it each time it starts.

```kotlin
Puboost.start(this, key = "YOUR-KEY", options = PuboostOptions(enabled = agreed))

Puboost.setEnabled(true)
```

## Licence

MIT. It is built on [analytics-kotlin](https://github.com/segmentio/analytics-kotlin), also MIT.
