# OfflineVoice — Qwen3 Android build package

This package preserves the complete previous OfflineVoice project under `legacy/OfflineVoice/` and adds a GitHub Actions workflow that fetches and builds the Qwen3 Android application.

Upload the contents of this folder to the root of a GitHub repository, open **Actions**, and run **Build OfflineVoice Qwen3 APK**. Download the `OfflineVoice-Qwen3-debug-APK` artifact after a successful run.

**Scope:** this is not yet a merged migration of the old OfflineVoice UI to Qwen3. The old project is preserved intact; the workflow builds the upstream Qwen3 Android app with its display name changed. Speech translation is not included. Qwen3 model weights are downloaded by the app on first launch, not embedded in this ZIP.

See [README_RU.md](README_RU.md) for Russian instructions and limitations.
