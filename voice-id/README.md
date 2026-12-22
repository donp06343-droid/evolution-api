# Elias Voice (Android beta)

Standalone Android app isolated under `voice-id/`; the existing Evolution API source remains untouched.

## Beta 0.1
- Android microphone permission and local live monitor.
- One adjustable high-pitch voice profile.
- Audio stays on-device; no upload or account required.
- Android 8.0+ (API 26).

## Build
Open this directory as an Android Gradle project, or run the GitHub Actions workflow **Elias Voice Android APK**. The debug APK is uploaded as the `elias-voice-debug-apk` artifact.

## Current limitations
This is an initial live-monitor prototype. It does not yet record processed narration, import gameplay video, or expose a system-wide virtual microphone. Android apps generally cannot replace another app's microphone input without OS/OEM support. The pitch effect uses the device playback pitch control; later iterations will add a dedicated low-latency DSP engine and processed WAV export.
