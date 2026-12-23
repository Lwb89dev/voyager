# Speech output

Voyager uses Roadstr 1.6.0's native on-device speech engine directly through
`NativeRoadTestVoiceGateway`: **Kokoro neural TTS** running on ONNX Runtime
(`onnxruntime-android` 1.23.0) with an **eSpeak-NG** JNI phonemizer
(`libroadstr_voice_jni.so` + `libespeak-ng.so`), per-language voices, and a
priority audio queue that prevents ambient announcements from interrupting a
turn maneuver.

## The two engines

| | Kokoro | eSpeak-NG |
| --- | --- | --- |
| Quality | Natural neural speech | Compact formant fallback |
| Size | ~90 MB downloaded voice model | Bundled (`espeak-ng-data.tar.gz`) |
| Latency | ~200 ms to first audio | Near-instant |
| Needs | Downloaded Kokoro model | Nothing |

Both run entirely on the device. Nothing leaves the phone.

## Installing a Kokoro voice

Open **Settings → Voice** and tap download on the Kokoro voice card (or use
Roadstr's voice settings). Once installed, you can preview **Female** and
**Male** voices directly without changing your saved preference.

Patch `0007-voyager-voice-preview-and-kokoro-runtime.patch` keeps graph
optimization disabled for mixed-precision `model_q8f16.onnx` to avoid the
ONNX Runtime 1.23 `OrtSession.createSession` crash on affected devices.

## Falling back & priorities

- When no Kokoro model is installed, Roadstr falls back cleanly to eSpeak-NG.
- If speech is muted or unavailable, navigation continues visually without crashing.
- **Urgent** turn instructions and road hazards take priority over **ambient**
  host speech (such as message read-aloud or voice command confirmations),
  which goes through Roadstr's ambient speech queue and never cuts off a
  maneuver.
