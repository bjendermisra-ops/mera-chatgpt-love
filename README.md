# FlowSave 1.2

Independent Android downloader for media you own or have permission to save. No Snaptube account, server, API, tracking or stored credentials. This is an experimental test build.

## Try it

Use the ARM64 test APK on Android 10 or newer. Select Flower, choose Best available, tap Download, then check Files → Downloads → FlowSave. Repeat with MP3. For other sources, paste an HTTPS link or share plain text to FlowSave, then explicitly choose Download. Only use trusted links. The app contacts the source from your device. Do not put private credentials in links.

Paste up to 10 distinct HTTPS links in one batch. The two-source test button fills the input without starting any network requests. Select Best available and tap Download. Exact duplicates are removed in insertion order. A failed link does not block the next one. The session report lists the host and outcome for each item. Cancellation of an active process is best effort. Remaining items are skipped. The queue and results are held in memory and do not survive process death.

One transfer runs at a time. The foreground service stages a file in private cache and publishes it through MediaStore. Allow free space for both temporary and final files and any merged tracks. Quality choices are upper bounds when the source provides height. Best output may be WebM or another container. Playback depends on device codecs. Restricted pages, login, rights restrictions and source changes can prevent downloads. No login, DRM handling, persistent queue, manual pause/resume, search, or built-in player.

## Build

Use JDK 17, Gradle 8.9, Android SDK platform 35 and Android build tools. From this directory first run `python tools/engine.py` to generate the pinned engine resource with Python 3.12 and pip. Verify `python src/main/res/raw/ytdlp --version` prints 2026.12.12. Otherwise the Android dependency supplies its older built-in version. Then run `gradle assembleDebug`. The root is the Android application module. APKs appear under build/outputs/apk/debug. Keep signing keys private. The supplied test artifact was assembled with ECJ, AAPT2, D8 and apksig for arm64-v8a. Gradle packaging and on-device execution remain unverified. Do not use test signing for production.

## Sketchware Lite

Run `python -m pip install pycryptodome` then `python tools/sketch.py "/path/to/original.swb"` from the project root using the original blank NewProject59 backup. This creates a separate direct-file edition using Android DownloadManager. Use Java 8 or higher. No Python or FFmpeg libraries are embedded in Lite. It queues HTTPS media file URLs with known extensions and cannot extract from social pages or convert. Both editions share com.my.newproject59 and cannot be installed side by side. Different signing keys prevent upgrading one over the other.

## Test scope

The bundled yt-dlp 2026.12.12 script was run on a Linux host with system CA certificates and host FFmpeg. This exercises extraction and format choices separately from Android.

| Input | Result |
| --- | --- |
| MDN CC0 Flower | Direct MP4 matched source SHA-256. Best, 480 cap, MP3 and M4A completed. |
| Wikimedia Commons Example.ogg | 104,793-byte Vorbis audio verified. |
| Internet Archive BigBuckBunny_328 | 480 cap downloaded 46.46 MiB OGV. |
| YouTube Blender Foundation aqz-KE-bpKQ | Title available. Media request returned HTTP 403. |
| Vimeo 1084537 | Login required. |
| Instagram, Facebook, remaining sources | Not verified. |

Run `bash tools/smoke.sh src/main/res/raw/ytdlp` to repeat the host media checks. For the Java tests compile Links.java and tools/LinksTest.java in the same class directory and run com.my.newproject59.LinksTest with assertions enabled.

Recheck on the target phone before relying on any source. No public service was deployed.

## Dependencies

See [youtubedl-android 0.18.1](https://github.com/yausername/youtubedl-android), [yt-dlp](https://github.com/yt-dlp/yt-dlp), [FFmpeg](https://ffmpeg.org/) and build.gradle. Review bundled native licenses and corresponding source requirements before redistribution. Extractors change frequently. Review and rebuild dependencies before public distribution.
