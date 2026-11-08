# Native architecture

Voyager's Android process is a Kotlin application. The map, routing, search, offline packages, Nostr, transit, and Journey code are Roadstr's, compiled from the pinned checkout. Voyager does not keep a second copy of that logic.

```text
android/app/          com.voyager.voyager
                      Compose dashboard, plugins, music, podcasts,
                      weather, phone, voice commands, legacy import
roadstr-integration/ app.roadstr sources from .roadstr-native
patches/roadstr-native/
                      small embedding hooks, applied by tools/update_roadstr.sh
```

`MainActivity` extends Roadstr's shell activity. The map composition stays mounted under the other dashboard panes. Voice commands that need a route, a search, or a stop go through `NativeHostCommandBus`. The shell performs them with `NativeShellJourneyCoordinator` and the active navigation session, then returns a receipt. Opening the map is not treated as success.

Music and podcasts share `VoyagerMediaService` (Media3). Weather uses Open-Meteo through Voyager's bounded HTTP client. Phone calls use `InCallService` only when the platform actually delivers a call. Message text uses the notification listener and stays in memory.

Plugin failures are isolated: `PluginService.initializeAll` starts each plugin in its own coroutine. A podcast failure does not tear down the map.

The decisions and the reasons they were chosen are in `docs/migration/ARCHITECTURE_DECISIONS.md`. How the pin moves is in `docs/UPSTREAM_INTEGRATION.md`.
