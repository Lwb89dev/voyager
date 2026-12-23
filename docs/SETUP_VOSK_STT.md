# Speech recognition & voice commands

Voyager keeps speech recognition strictly on-device — no audio is ever sent to
a cloud recognizer.

## Current status (v1.6.0)

- **Parser & dispatcher (tested on JVM)**: `VoiceCommandParser` and
  `VoiceCommandDispatcher` understand English and Italian driving commands and
  dispatch them to real controllers:
  - Music (`play`, `pause`, `next`, `previous`, `shuffle`)
  - Podcasts (via the shared Media3 session)
  - Weather (spoken current summary)
  - Calls (answer / decline active call)
  - Navigation via Roadstr's `NativeHostCommandBus` (`navigate home`,
    `navigate to <place>`, `stop navigation`, nearby parking/charging, search)
- **On-device recognition**: Roadstr 1.6.0 provides the ARM64 offline STT
  engine (`libofflinestt_armv8.so` / `libofflinestt_dotprod.so`, checksum-verified
  at build time), and Voyager also exposes the Vosk model download card in
  **Settings → Voice** (checksum-verified downloads for English and Italian).
  When no recognizer model is available, Voyager reports unavailability cleanly
  without falling back to Google's generic system recognizer (enforced by
  `0006-remove-google-fallbacks.patch`).
- **Real-device boundary**: Microphone capture and live in-car speech
  recognition still require physical-device verification (see
  `docs/KNOWN_LIMITATIONS.md`).

## Commands supported by `VoiceCommandParser`

English and Italian, with a confidence threshold and ambiguity guards (for
example, `"navigate home"` requires exactly one `Home`/`Casa` saved place and
a GPS fix):

| Intent | English examples | Italian examples |
| --- | --- | --- |
| Next track | `"next track"`, `"skip"` | `"brano successivo"`, `"salta"` |
| Previous track | `"previous track"`, `"go back"` | `"brano precedente"` |
| Play music | `"play music"`, `"play something"` | `"metti la musica"` |
| Pause | `"pause"`, `"stop the music"` | `"pausa"`, `"ferma la musica"` |
| Show map | `"show map"`, `"navigation"` | `"mostra la mappa"` |
| Navigate home | `"navigate home"` | `"portami a casa"` |
| Navigate to place | `"navigate to <place>"` | `"portami a <luogo>"` |
| Stop navigation | `"stop navigation"` | `"ferma la navigazione"` |
| Weather | `"weather"`, `"forecast"` | `"meteo"`, `"previsioni"` |
