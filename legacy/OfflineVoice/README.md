# OfflineVoice AI

Android offline text-to-speech app using Sherpa-ONNX Piper VITS models (Sherpa-ONNX 1.13.1, matching the Piper eSpeak dataDir interface).

## Build APK automatically

1. Create a GitHub repository and upload the contents of this folder.
2. Open **Actions**.
3. Select **Build OfflineVoice APK**.
4. Click **Run workflow**.
5. Download `OfflineVoice-debug-apk` from the completed workflow's Artifacts.

The workflow downloads the official Irina, Dmitri, Denis and Ruslan Russian Piper model archives and embeds them in `app/src/main/assets/models/` before assembling the APK. No manual model downloads are required.

## Local build

Requires JDK 17 and Android SDK platform 35. Run:

```bash
gradle assembleDebug
```

## Offline behaviour

The app manifest does not request the INTERNET permission. Model archives are downloaded only by GitHub Actions during APK creation. On first app launch, model assets are copied to the app's private files directory and Sherpa-ONNX loads them locally.

## Implemented

- Piper VITS synthesis using Sherpa-ONNX
- Irina, Dmitri, Denis and Ruslan Russian voices
- VITS `noiseScale` and `noiseScaleW` model parameters
- Generation speed
- Pitch effect using resampling (pitch and duration change together)
- Whisper-like high-pass DSP effect (not true whispered vocal synthesis)
- AudioTrack playback
- PCM WAV export to `Music/OfflineVoice`
- Android share sheet for exported WAV

## Important limitations

- The public Kotlin generation API exposes `speed`; VITS `noiseScale` and `noiseScaleW` are model configuration values, so changing them recreates the TTS instance.
- This starter exports WAV. MP3 encoding is not included because Android does not guarantee a built-in MP3 encoder. WAV is lossless PCM and works offline.
- The UI progress indicator reflects AudioTrack playback progress after synthesis; Sherpa's current Kotlin callback provides sample chunks but not a stable percentage for every model build.
- The generated APK is large because it embeds two neural models and their phonemizer data.


## Compatibility hotfix

This revision pins Sherpa-ONNX 1.13.1 because this project uses the Piper `dataDir` + `espeak-ng-data` model layout. Sherpa-ONNX 2.x marks that field deprecated/ignored, so combining 2.x with this older Piper phonemizer setup is not correct.

The added Denis and Ruslan models provide more voice choices, but they are still Piper medium neural voices and cannot be guaranteed to sound indistinguishable from a human speaker.

## Voice realism note

The four bundled Russian options are Piper medium neural voices. They are distinct trained voices, not recordings or voice clones of a specific person, and they may still sound synthetic. A more studio-like Russian option is Mat-TTS v1 (Ruslan, Masha, Sveta, Dima; multiple trained emotional styles), but its model card declares CC BY-NC-SA 4.0 and it uses a custom ONNX inference pipeline rather than the Piper `OfflineTts` configuration in this app. It must not be presented as already integrated in this build.
