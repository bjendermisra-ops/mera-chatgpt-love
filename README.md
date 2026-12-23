# FlowSave Studio 5.4

Independent Android downloader for media you own or have permission to save. Home uses Unity test ads. Guide ads require explicit consent. Media processing runs on the device. This is an experimental test build.

## Version 5.4 – SketchwareX network compilation and Unity callbacks

The exported SWB includes Gson 2.13.2 as a local library. The generated RequestNetworkController requires this even though the downloader has its own networking code. Build with GSON_JAR pointing to the Maven Central com.google.code.gson:gson:2.13.2 JAR, R8_JAR pointing to R8 8.12.22 and ANDROID_JAR pointing to the Android 35 platform JAR. Retain the Unity export configuration below. The standalone check extracts Gson from the final backup. Compile and run tools/standalone/GsonProbe.java with that JAR, OkHttp 3.12.13 and Okio 1.15.0 to reproduce the JSON request path.

Unity 4.22 uses InitializationConfiguration, BannerAd, InterstitialAd and RewardedAd. Only onRewarded grants the optional benefit. Test mode is enabled. The archive and Java checks do not verify SketchwareX import, dependency resolution on a device or ad fill.

## Version 5.3 – Startup recovery

Home polls Unity's initialization state during foreground checks. A 45-second soft timeout permits a late success callback, retains the last issue, and schedules retries with backoff. The diagnostics dialog refreshes while open and reports the current network, important runtime classes and AndroidX provider. A failed SDK start collapses the empty banner. The SWB requires SketchwareX to resolve AndroidX, Kotlin and other Unity dependencies. The standalone test APK uses an independent .adcheck application ID and a test certificate. Neither build is intended for paid impressions. Confirm availability on a device using Settings > Ad diagnostics and Preview test interstitial.

## Version 5.2 – SketchwareX test build

Set UNITY_TEMPLATE_SWB to the private path of the SketchwareX export with Unity 4.22.0 installed before running tools/standalone/build.py. Do not commit the template. The build copies the Unity local library, enables Unity test settings and excludes unrelated project credentials. The ad code uses typed Unity calls. Run tools/standalone/check.py with the SWB, output path, ECJ jar and Android API jar to compile with Java 8 against the packaged SDK.

Verify that SketchwareX resolves the SDK transitive dependencies and merges the Unity manifest. Device checks include the Home banner, Settings > Preview test interstitial, Settings > Pause Home ads, skipped and completed rewards, and missing network recovery. Inspect Settings > Ad diagnostics. The test build does not establish ad fill or production eligibility.

## Version 5.1 – Android test build

Unity Ads 4.22.0 is referenced through Sketchware local_library. Install com.unity3d.ads:unity-ads:4.22.0 with its dependencies and manifest via Sketchware Library Manager, using unity-ads-v4.22.0. Do not add a second Unity component or AdMob. The SWB does not bundle the SDK. Settings > Ad diagnostics reports runtime integration issues. Game 6088062 is for testing here. Verify FlowSave registration, privacy requirements, placement IDs and device behavior before a separate production build.

Home reserves a 320x50 banner slot. A successful online batch counts once, regardless of album size. Every third completion can use a preloaded interstitial with a 120-second cooldown while Home is focused. Missed opportunities are skipped. Settings offers 30 minutes without Home ads for a completed rewarded ad. No automatic redirects. Guide ads remain independent. Home fallback requires server approval and is disabled by default. Run python test-offers.py, node web-test.cjs and node home-test.cjs. Check reflection signatures with java -cp unity.jar:android.jar Verify.java using classes.jar from the 4.22.0 AAR.

## Version 5.0

Home now checks /api/home-config asynchronously. A dedicated WebView below Download requests In-Page Push. Eligible fourth completions request Vignette on Home. These endpoints require web/ as deployment root. Hosting must permit commercial use and the network must approve these zones for this app before setting FLOWSAVE_HOME_ADS=approved. HOME_ADS_REVIEWED_AUTO_REGIONS is an optional comma-separated list of reviewed country codes, empty by default. Unknown locations require opt-in. An explicit refusal overrides regional defaults. A missing or disabled endpoint keeps the previous SmartLink fallback. Run node home-test.cjs and python test-offers.py. Verify ad sizing, fill, privacy and navigation with provider-approved device tests before release.

## Version 4.9

One Download button starts the foreground transfer. A native sponsor card under Shortcuts and a dismissible completion dialog link to the supplied external SmartLink only on explicit offer selection. These local views do not generate paid network impressions. Every fourth fully successful online batch containing new media is eligible while Home is active. Opening or dismissing an offer suppresses both placements for 30 minutes. No pending popup on resume.

After opt-in, the web guide homepage rotates In-Page Push and Vignette based on the last successful tag load. Both guides share a 30-minute browser cooldown. These are website tags, not an Android ad SDK. Verify provider approval, final creatives and device behavior before release.

## Version 4.8

After three completed online batches, Home offers an optional Save + view ad action for entered links. This starts a regular foreground transfer and opens the SmartLink externally. It is not a rewarded video and grants no benefit. Quick save and the format selector remain independent. Guide pages may request In-Page Push and Vignette after opt-in. The loader waits 30 minutes between successful script loads per zone in the same browser. Ad inventory and frequency within a loaded script are provider-controlled. Review approval before distribution.

## Version 4.7

The Android Home screen has an optional sponsored card below Shortcuts. Only its explicit external link action launches a browser. Three completed online batches make the card eligible. Opening or dismissing resets the counter. Failed, partial, cancelled and local-only batches are excluded. No automatic redirects or ad requests occur on a download tap. The sponsored destination is external and can vary.

Edit [offers.inc](tools/standalone/offers.inc) for display and frequency. The generator in [build.py](tools/standalone/build.py) installs the completion hook. The web guide remains ad-free. Review network authorization, destination suitability, the Play ads declaration and Data safety before release. Never use live ad clicks as automated tests.

## Version 4.6

Use the standard project for a separate FlowSave installation. Its proposed package is `com.devsantosh.flowsave`. A missing public listing is not a reservation. Verify the identifier in Play Console. The optional RequestedID build uses an existing SpendGrid identifier. Never install it over SpendGrid or upload it as a SpendGrid update. This project is for testing and has no release signing keys.

### Change the home heading

1. For one phone open Settings → Shortcut heading, enter a label and tap Save. Reset restores the default. English and Hindi have separate preferences.
2. For a default across installations, edit the two fallback labels in `shortcutTitle()` in [privacy.inc](tools/standalone/privacy.inc). In an imported SWB, the same method is embedded in FlowActivity.java. The generated source uses Unicode escapes for Hindi.
3. Rebuild and distribute the app. An existing local override still wins until Reset is tapped. A GitHub push by itself does not change native UI on existing phones.

### Where to edit

| Area | Source |
|---|---|
| Home tabs, shortcut order, colors, settings | [FlowActivity.java](tools/standalone/FlowActivity.java) |
| Status folders and post previews | [MediaHub.java](tools/standalone/MediaHub.java) |
| Data controls and shortcut heading | [privacy.inc](tools/standalone/privacy.inc) |
| Package and version | [build.py](tools/standalone/build.py) |
| Hosted privacy text | [privacy.html](web/privacy.html) |
| Hosted guides | [index.html](web/index.html) and [saved.html](web/saved.html) |

The standalone generator rewrites the template package in the output Java, launcher and manifest. The old source directory is an input, not the installed ID. Use the original blank template and verified AAR directory. From the repository root run:

```sh
python tools/standalone/build.py "$TEMPLATE" "$AARS" arm64-v8a
python tools/standalone/check.py FlowSave-Studio-4.8.swb "$OUT" "$ECJ" "$ANDROID_JAR"
```

For 32-bit ARM replace arm64-v8a with armeabi-v7a and check the corresponding suffixed SWB. Compile host tests with their package declaration changed to the generated package. This checks Java syntax with a minimal launcher. It does not create a signed Android App Bundle.

The privacy screen includes an offline explanation, a policy link, history removal and folder disconnection. Use Android settings to clear all app storage. Files exported to shared storage must be removed separately. No Play Console declarations are submitted by this project.

## Version 4.5

Library supports local filename search and in-app previews of saved images, audio and video. External file browsing and sharing remain explicit actions. Reddit post links open Media tools with separate options for public previews and audio/video formats. Short URLs can resolve to a canonical Reddit post. Restricted pages and verification challenges can prevent downloads. No browser session is imported.

Both ABI variants compiled in a Java 7 launcher harness and passed D8 plus 138 host checks each. The simulated SDK 29/35 suite passed 44 tests. Physical device playback, 16 KiB compatibility and release signing still need validation. This build is not ready for Play submission.

## Version 4.4

The Android source list now identifies the intended link type. A shortcut opens the site. Availability depends on the link, network and source. The media and saved-file guides use responsive layouts with system dark mode and the existing optional ad settings.

The Community reader decodes mobile escaped strings and checks structured data for a matching post. The Facebook reader groups adjacent public photo previews starting from the post cover. It cannot infer a complete album from a partial page. Host checks found 10 images in each of six YouTube responses for one post and 5 in one Facebook mobile response. Other Facebook responses can require sign-in. Release testing on physical devices is still required.

The bundled brand sprite uses Simple Icons 14.15.0 (https://simpleicons.org, CC0) and the JioSaavn site icon. Trademarks belong to their respective owners.

## Version 4.3

Public YouTube Community photos and Facebook shared posts open in Media tools. For messages containing several post links, select the post to preview. Community images are selected by matching the post ID, with the largest advertised size used for saving and a smaller preview. The reader keeps a rolling window and scans up to three million characters. Login redirects on Facebook show an access message and a link to the original post. FlowSave does not import browser credentials.

A host check of the recorded YouTube post found ten distinct JPEGs. The exact Facebook share link redirected to sign-in. A public preview may not contain a full album. Run PostTest.java against the extracted classes, optionally passing the saved public YouTube HTML snapshot for the live fixture checks. On each ABI, 32 post checks, 85 routing checks and 43 media checks passed. ScreenTest ran 19 scenarios on each simulated SDK. Verify Android networking on a phone before rollout.

Failed transfers show a reason and omit the Library action when no file was saved. The guide has a high-contrast close control. The existing guide consent choices and ad zones are unchanged.

## Version 4.2

- Small Instagram preview resources are preferred. Saving uses the original slide URLs in source order. The recorded 15-slide post yielded 479,067 bytes of preview JPEGs and 3,470,206 bytes of original JPEGs in one host run. These figures exclude HTML, headers and any retries.
- Preview work uses a bounded queue, one worker on low-memory devices and up to two elsewhere. Changing screens clears queued previews. The library falls back to a scaled video frame or sampled image when the provider has no thumbnail.
- Configuration changes retain the current remote gallery and selection in process memory. Results offer a five-minute retry for failed items. New media imports retry one transient failure. Explicit cancellations and HTTP 403 or 429 responses are excluded from automatic retry.
- ScreenTest.java is a separate JUnit 4.13.2 and Robolectric 4.14.1 host suite. Compile the test with Java 8 or newer against the extracted classes and Android SDK. Run com.my.newproject59.ScreenTest on SDK 29 and 35 with the AndroidX test monitor and Espresso idling libraries. The 38 checks cover app routing, navigation, grant validation, selection, screen recreation, cancellation and retry policy. They do not execute native ARM code. Verify on physical phones before public rollout.

## Version 4.1

Status checks the two WhatsApp packages in the current Android profile using scoped manifest queries. Only enabled, visible installations have tabs. A folder grant is accepted only for its matching external storage provider path. Existing 4.0 assignments are routed by folder ownership on first entry. Manual selections open in Tools. Saved copies remain in the shared library.

Instagram post links now prefer public embed carousel entries in source order. Embedded context must match the post code. Photo and video URLs must match supported HTTPS media hosts. A single fallback preview is marked as potentially incomplete. No private access, login or session cookies are required by this code. Availability depends on the source.

Run RoutingTest.java alongside WebMediaTest.java against the compiled standalone classes with android-all 15. Pass a local public embed HTML snapshot of the recorded 15-photo post as the optional RoutingTest argument. The recorded snapshot passed 101 routing and carousel checks, including 16 live-fixture assertions. The 15 JPEG downloads passed the additional format checks. Both ARM builds passed host checks. Verify app visibility and folder grants on Android devices before distribution.

Choose the standard SWB for ARM64 or FlowSave-Studio-4.8-armeabi-v7a.swb for 32-bit ARM. Each contains one runtime. Both target Android 10 or later and retain the same package and version code. Build with the same signing key for upgrades. To regenerate the 32-bit variant pass the local AAR folder containing library.aar and ffmpeg.aar as the second builder argument and armeabi-v7a as the third.

- Status uses a read grant for the selected WhatsApp or Business Media or .Statuses tree. Select individual files when the system picker hides the folder. The first 120 matching documents appear in pages of 20. Use the system viewer for local previews and Library to share saved items.
- Tools reads public HTTPS metadata and direct links. It supports Open Graph, Twitter image tags, selected JSON-LD media attributes and four YouTube thumbnail variants. The parser reads the first 768 KiB of HTML and returns up to 20 distinct links. Dynamic, private and login-only carousels can be missing or incomplete. No authenticated scraping or background clipboard monitoring.
- The new import path streams to private staging storage and validates media before publishing. Images are capped at 64 MiB and MP4 imports at 512 MiB, subject to available space. Hash matches for accessible items in recent history skip duplicate writes. Images and statuses do not require the Python runtime. No new web endpoints are involved.
- WebMediaTest.java is a host test. Compile against the extracted classes and android.jar and run com.my.newproject59.WebMediaTest with optional local fixtures using canonical file extensions. Live URL arguments report availability separately. Test folder grants, cancellation, notification actions and low-memory lifecycle behavior on hardware before distribution.

## Version 3.1

Choose M4A to prefer existing audio streams in that format. Other sources can still require conversion. Fast MP3 uses 160 kbps and a lower encoder effort. High quality retains the existing YouTube VBR setting. Music defaults to Fast MP3 unless an audio preset is configured. Submitting the review sheet allows its active lookup to finish and be reused. Extractor cache files live in Android app cache storage.

A single host run on a 120-second stereo AAC fixture took 2.43 s for HQ MP3, 1.80 s for Fast MP3 and 1.00 s for M4A. The latter matched the input bytes. These timings include engine startup with local metadata and exclude network access. Test notification actions, navigation and transfer performance on hardware before distribution.

## Web companion

The guides at https://flowsave-web-gilt.vercel.app/ and /saved.html use guide-ads.js after consent. The legacy script is inert. The /save.html browser tool supports a single direct HTTPS audio or video file up to 64 MiB, subject to source CORS permissions. See /privacy.html for the current privacy notice. Reassess actual release behavior and Play declarations before distribution.

## Interface

Native Android screens include a light and dark theme, link entry, source shortcuts, a format sheet, transfer status, library filters, system playback and sharing. The library tracks up to 120 new saves. Search opens the selected external service. There is no embedded recommendation feed. Hindi labels cover primary actions only. The web companion is unchanged.

## Quick downloads

Paste & save reads the clipboard on explicit tap. Quick save uses the selected preset without waiting for a separate review. A completed review can be reused for the same link for up to 90 seconds. Temporary metadata is private to the app. Size estimates can change after conversion. Network settings control concurrent fragments on supported streams and optional rate limits per worker.

In one host run using a local HTML page with 800 ms of added delay, downloading after review took 4.07 seconds with another lookup and 0.83 seconds using saved metadata. The latter made zero extra HTML requests. Both outputs matched the source byte for byte. This measures the engine on a synthetic fixture and excludes initial review time. Live services and Android performance will vary.

## Transfer feedback

The app initializes the native engine on the first format probe or engine download. After confirmation, the transfer card displays elapsed time and stages reported by the engine. Percent, speed and ETA apply to the current track when available. The bar is indeterminate during lookup and processing. No new network requests run on launch.

## YouTube format review

Paste a single public HTTPS link for a video you may save. Audio and MP4 presets are immediately selectable. The independent size lookup stops on dismissal without submission or after 90 seconds. Downloads still require source access and first-run setup. Quality caps use the shorter edge and are checked before saving. Choose quality queries the source for its advertised video sizes. Select a specific MP4 resolution, highest available, MP3 or M4A. The number for vertical video denotes its short edge. Multi-link batches retain the shared quality presets. The YouTube path no longer falls back to an audio-only file on a video request. MediaExtractor checks output tracks and selected height before publishing. Other hosts retain the existing format selection.

A host test with a vertical Short returned six sizes through 720 x 1280. The source denied both audio and video media requests with HTTP 403. The bundled selector with local split-track fixtures produced H.264 and AAC at 480 x 854 (480p preset) and 720 x 1280 (exact selection), plus an audio-only MP3. Android device operation remains unverified.

## Single Sketchware project

Import FlowSave-Studio-4.8.swb as a new Sketchware Pro project and build with the Java 7 compiler and modern Android SDK. Verify the package selected in the generator before building. Use Android 10+ on ARM64. The SWB includes the Java activity, foreground service, manifest entries, extraction script and native runtime. No companion APK or separately imported local library is needed by this design. Allow room for first-run extraction (about 120 MB) plus temporary files and finished media.

Paste an authorized direct media link and tap Quick save. Check the per-link results and Files > Downloads > FlowSave. Use Save to for a chosen folder. Select MP3 · Fast or MP3 · High quality for audio extraction. Only save authorized media. A URL can still fail because a source restricts downloads, requires login or changes its format.

To regenerate the standalone archive, install pycryptodome, run `python tools/engine.py`, then `python tools/standalone/build.py /path/to/original.swb` with the original blank NewProject59 template. The generator verifies the SHA-256 of both native dependency packages. Run `python tools/standalone/check.py FlowSave-Studio-4.8.swb /tmp/flow-test /path/to/ecj-3.33.0.jar /path/to/android.jar` in a fresh directory to check Java 7 compatibility.

Each 4.3 archive was unpacked, compiled in a minimal launcher harness (109 Java 7 class files), passed through D8 and AAPT2, and checked as an unsigned test archive. This checks packaging and source syntax. Import in Sketchware Pro and execution of Android native binaries on a phone remain unverified. The host checks below cover the underlying media script. No platform-wide success guarantee is implied.

## Previous 1.4 companion edition

The Gradle application and tools/sketch.py below describe the older two-package setup. Use tools/standalone/build.py for the single SWB.

### Storage and output review

The engine can run by itself. The 1.4 test build uses a new test signing key and package com.my.newproject59.engine14. It can coexist with 1.3. Install the matching engine when using the Sketchware front end.

Choose quality opens a format picker. MP4 mode prefers compatible streams and requests FFmpeg conversion when required. Classic MP3 and M4A are audio modes. When a single direct media URL responds to HTTPS HEAD with a media type and length, the review displays the original size. Converted size is unknown in advance. Requests with missing metadata remain downloadable.

Android 10 or newer can publish app-owned downloads through MediaStore. No manage-all-files permission is requested. For a custom destination tap Save to in the engine, choose a writable subfolder in the system picker and grant access. The engine remembers the folder until changed. If access is revoked, reselect the folder or reset to Downloads. Android may not permit granting a storage root. The Sketchware front end can route direct files to this feature through Save to > Use Engine. Confirm the actual destination in the engine before starting. Open Downloads shows the system Downloads view. For custom folders, browse to the chosen folder in Files.

## Try it

Use the ARM64 FlowSave Engine test APK on Android 10 or newer. Select Flower, choose Best available, tap Choose quality, then Download, then check Files → Downloads → FlowSave. Repeat with MP3. For other sources, paste an HTTPS link or share plain text to FlowSave, then explicitly choose Download. Only use trusted links. The app contacts the source from your device. Do not put private credentials in links.

Paste up to 10 distinct HTTPS links in one batch. The two-source test button fills the input without starting any network requests. Select Best available and tap Choose quality, then Download. Exact duplicates are removed in insertion order. A failed link does not block the next one. The session report lists the host and outcome for each item. Cancellation of an active process is best effort. Remaining items are skipped. The queue and results are held in memory and do not survive process death.

One transfer runs at a time. The foreground service stages a file in private cache and publishes it through MediaStore. Allow free space for both temporary and final files and any merged tracks. Quality choices are upper bounds when the source provides height. Best output may be WebM or another container. Playback depends on device codecs. Restricted pages, login, rights restrictions and source changes can prevent downloads. No login, DRM handling, persistent queue, manual pause/resume, search, or built-in player.

## Build

Use JDK 17, Gradle 8.9, Android SDK platform 35 and Android build tools. From this directory first run `python tools/engine.py` to generate the pinned engine resource with Python 3.12 and pip. Verify `python src/main/res/raw/ytdlp --version` prints 2026.12.12. Otherwise the Android dependency supplies its older built-in version. Then run `gradle assembleDebug`. The root is the Android application module. APKs appear under build/outputs/apk/debug. Keep signing keys private. The supplied test artifact was assembled with ECJ, AAPT2, D8 and apksig for arm64-v8a. Gradle packaging and on-device execution remain unverified. Do not use test signing for production.

## Sketchware Pro Java 7

Import FlowSave-Java7-1.4.swb as a new project. Its original package is com.my.newproject59. The generated listener code uses Java 7 anonymous classes and ASCII source with Unicode escapes. No Java 8 setting or additional Sketchware libraries are needed for this code.

For a standalone direct-file check, choose Test 2 sources, leave Best available selected and tap Choose quality, then Download. Android DownloadManager receives both file requests. Check Downloads for final status. For web pages, mixed batches, resolution selection or audio conversion, install FlowSave Engine (com.my.newproject59.engine14) on the same device. The SWB opens that app with the selected URLs and format. Confirm Download there. Each batch contains up to ten distinct HTTPS URLs. The engine can also run independently.

The companion uses a separate package to allow independent Sketchware signing. If a previous test APK uses com.my.newproject59 with a different signing key, Android may reject installing the Sketchware build over it. Preserve any app data before changing installations.

### Rebuild and verify

Run `python -m pip install pycryptodome` and `python tools/sketch.py "/path/to/original.swb"` from the project root with the original blank NewProject59 backup. To check the emitted Java code, use Eclipse ECJ 3.33.0 and SDK 35:

```sh
python tools/check_swb.py FlowSave-Java7-1.4.swb /path/to/ecj-3.33.0.jar /path/to/android.jar
```

The test decrypts the saved block, places it in a minimal Activity and checks the Java 7 bytecode version. The 1.2 backup reproduced six lambda errors. Version 1.4 compiled with 17 class files. Actual Sketchware import, installation and the two-app handoff still need on-device testing.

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

Recheck on the target phone before relying on any source. The web companion is a static site. It does not operate a media proxy.

## Dependencies

See [youtubedl-android 0.18.1](https://github.com/yausername/youtubedl-android), [yt-dlp](https://github.com/yt-dlp/yt-dlp), [FFmpeg](https://ffmpeg.org/) and build.gradle. Review bundled native licenses and corresponding source requirements before redistribution. Extractors change frequently. Review and rebuild dependencies before public distribution.
