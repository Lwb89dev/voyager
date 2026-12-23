# Known limitations

These are limits of the native app on `feat/native-kotlin-roadstr-parity`. They are not temporary wording for unfinished UI that pretends to work.

## Not verified on a device in this change

- Signed upgrade from an installed Voyager `0.2.4` APK, including Keystore unwrap of the real Hive key.
- Screen-off guidance, sustained map performance, and battery over a long drive.
- Bluetooth, AVRCP, and steering-wheel buttons on a head unit.
- Live calls through the in-call role.
- Notification-access message previews and read-aloud with a downloaded Kokoro or Piper voice.
- Offline speech recognition on a phone. The parser and dispatcher are tested on JVM; the recognizer is Roadstr's, and a missing model is reported as unavailable.
- Podcast download manager. Playback uses the shared Media3 session. Episode files are not downloaded for offline use yet.
- MeshCore on real radios. It stays in Roadstr, off by default.

## Navigation voice commands

"Navigate home" and "navigate to {label}" call Roadstr's journey coordinator and start the existing navigation session only after a route has been calculated. Home means one saved place labelled `Home` or `Casa`. More than one match is refused. No GPS fix is refused. A saved-place miss for "navigate to {name}" falls through to Roadstr search instead of claiming a route. "Stop navigation" stops an active Roadstr driving or transit session, or cancels a route that is only planned. None of this was driven on a road for this change.

## Messages

Voyager does not request `RECEIVE_SMS` and does not act as the default SMS app. Previews come from the notification listener, only after the user turns that access on and enables message previews. They stay in memory, capped at 10, and are dropped when previews are turned off or the process ends. Read-aloud uses Roadstr's existing voice engine as ambient speech, so a navigation maneuver is not replaced by it. If the voice model is missing or guidance is muted, read-aloud reports that it cannot speak.

## Cleartext

`network_security_config.xml` still permits cleartext at the platform layer. Android's config cannot express "private LAN addresses only", and a user-configured music server or local router may be HTTP on a LAN address. Voyager's own clients reject public HTTP in `ServerUrlPolicy`. Built-in Roadstr endpoints stay HTTPS in their own code. This is broader than a per-host allowlist.

## Legacy data still left in the Flutter files

The version 3 importer migrates Voyager preferences, both music backend drafts, folder filters, equalizer settings, podcast subscriptions/positions, favorites, search history, parking, and Amber/nsec identity while leaving original Flutter files untouched. Ephemeral playback queues and non-reusable Flutter caches are not copied and are reported when present. Real Android Keystore unwrap during a signed in-place upgrade from a production `0.2.4` APK still requires device verification. See `docs/migration/LEGACY_DATA_MIGRATION.md`.

## Product shape

Voyager features live in the application module as packages, not as the separate Gradle modules sketched in the original brief. Roadstr is one Android library, `:roadstr-integration`, pointed at the pinned source tree. That is the integration, not a fork of routing.
