# FlowSave 1.1

Independent Android downloader for media you own or have permission to save. No Snaptube account, server, API, tracking or stored credentials. This is an experimental test build.

## Try it

Use the ARM64 test APK on Android 10 or newer. Select Flower, choose Best available, tap Download, then check Files → Downloads → FlowSave. Repeat with MP3. For other sources, paste an HTTPS link or share plain text to FlowSave, then explicitly choose Download. Only use trusted links. The app contacts the source from your device. Do not put private credentials in links.

One transfer runs at a time. The foreground service stages a file in private cache and publishes it through MediaStore. Allow free space for both temporary and final files and any merged tracks. Quality choices are upper bounds when the source provides height. Best output may be WebM or another container. Playback depends on device codecs. Restricted pages, login, rights restrictions and source changes can prevent downloads. No login, DRM handling, persistent queue, manual pause/resume, search, or built-in player.

## Build

Use JDK 17, Gradle 8.9, Android SDK platform 35 and Android build tools. From this directory run `gradle assembleDebug`. The root is the Android application module. APKs appear under build/outputs/apk/debug. Keep signing keys private. The supplied test artifact was assembled with ECJ, AAPT2, D8 and apksig for arm64-v8a. Gradle packaging and on-device execution remain unverified. Do not use test signing for production.

## Sketchware Lite

Run `python -m pip install pycryptodome` then `python tools/sketch.py "/path/to/original.swb"` from the project root using the original blank NewProject59 backup. This creates a separate direct-file edition using Android DownloadManager. Use Java 8 or higher. No Python or FFmpeg libraries are embedded in Lite. It queues HTTPS media file URLs with known extensions and cannot extract from social pages or convert. Both editions share com.my.newproject59 and cannot be installed side by side. Different signing keys prevent upgrading one over the other.

## Test scope

The bundled yt-dlp 2025.11.12 script was run on a Linux host with system CA certificates and host FFmpeg. This exercises extraction and format choices separately from Android.

| Input | Result |
| --- | --- |
| MDN CC0 Flower | Direct MP4 matched source SHA-256. Best, 720 cap, MP3 and M4A completed. |
| Internet Archive BigBuckBunny_328 | 480 cap downloaded 46.46 MiB OGV. |
| YouTube Blender Foundation aqz-KE-bpKQ | Title available. Media request returned HTTP 403. |
| Vimeo 1084537 | Login required. |
| Instagram, Facebook, remaining sources | Not verified. |

Recheck on the target phone before relying on any source. No public service was deployed.

## Dependencies

See [youtubedl-android 0.18.1](https://github.com/yausername/youtubedl-android), [yt-dlp](https://github.com/yt-dlp/yt-dlp), [FFmpeg](https://ffmpeg.org/) and build.gradle. Review bundled native licenses and corresponding source requirements before redistribution. Extractors change frequently. Review and rebuild dependencies before public distribution.
