# CubeTimer

**A cube-inspired gesture timer and focus-session app — offline-first, permission-light, and built with Kotlin + Jetpack Compose + Material 3.**

[![Version](https://img.shields.io/badge/version-v0.1.3-38BDF8?style=flat-square)](https://github.com/Benkhelifafarouk/cube-pulse/releases/tag/v0.1.3)
[![Kotlin](https://img.shields.io/badge/Kotlin-2.0.21-7F52FF?style=flat-square&logo=kotlin&logoColor=white)](https://kotlinlang.org/)
[![Compose](https://img.shields.io/badge/Jetpack%20Compose-BOM%202024.09.03-4285F4?style=flat-square)](https://developer.android.com/jetpack/compose)
[![Android](https://img.shields.io/badge/Android-8.0%2B%20(API%2026–34)-3DDC84?style=flat-square&logo=android&logoColor=white)](https://developer.android.com/)
[![License](https://img.shields.io/badge/license-MIT-FFB020?style=flat-square)](LICENSE)

![CUBE TIMER — Spectrum Ring and Minimal Amber themes](docs/preview.png)

> The image above is a pixel-faithful design preview of the two timer themes. The actual UI is built entirely in Compose and scales the dial and readout to the available width.

---

## Download v0.1.3

| Asset | Direct link |
|---|---|
| **APK** (debug-signed MVP build, Android 8.0+) | [`cube-pulse-v0.1.3.apk`](https://github.com/Benkhelifafarouk/cube-pulse/releases/download/v0.1.3/cube-pulse-v0.1.3.apk) |
| **SHA-256 checksum** | [`cube-pulse-v0.1.3.apk.sha256`](https://github.com/Benkhelifafarouk/cube-pulse/releases/download/v0.1.3/cube-pulse-v0.1.3.apk.sha256) |

The APK is signed with the standard Android debug key so it can be sideloaded directly. Enable *Install unknown apps* for your file manager/browser, then open the APK. It is not a Play Store release.

### Branding & in-place upgrade continuity

**CUBE TIMER** is the new launcher and in-app brand mark in v0.1.3, shown as `CUBE` in white with `TIMER` in the brand cyan. This is a **new launcher-icon and brand release** on top of `4436053` / v0.1.2; the timer, sensors, Screen-Alert and settings behavior are unchanged.

- **Repository:** remains `Benkhelifafarouk/cube-pulse` (no repository rename).
- **Application ID / namespace:** remains `com.cubepulse.app`; internal Kotlin class names and persisted settings keys stay unchanged to avoid unnecessary migration.
- **Version:** `0.1.3`, version code **4** (v0.1.2 was version code 3).
- **Signing:** the published APK uses the same existing debug signing certificate as v0.1.1 and v0.1.2, checked with `apksigner`. Certificate SHA-256: `2f6f8a0b5819b9a771aa29bd64782991aa410c179be99fcccc1199d3209fd08d`. Install over the previous official APK without uninstalling to retain local settings, task label and session statistics. A build signed with another key cannot replace it.
- **Artwork:** the launcher artwork is **replaced**. The matte charcoal squircle, hexagonal cube contour, metallic-rimmed dial, 20-segment spectrum tick ring and the LCD `25:00` readout with `MIN` sub-label are all new VectorDrawable assets. The Android 13+ monochrome themed-icon layer is redrawn to match.
- **License:** MIT is preserved unchanged.

Verify the download before installing:

```bash
# macOS / Linux — keep the .sha256 file beside the APK
sha256sum -c cube-pulse-v0.1.3.apk.sha256
```

```powershell
# Windows PowerShell
Get-FileHash .\cube-pulse-v0.1.3.apk -Algorithm SHA256
# Compare with the value inside cube-pulse-v0.1.3.apk.sha256
```

**Privacy at a glance:** no account, no ads, no analytics, no network access. The APK requests only `VIBRATE` (a normal install-time permission) for the optional completion haptic. There is **no** `INTERNET`, `CAMERA`, or `FLASHLIGHT` permission.

---

## What is CubeTimer?

CubeTimer is a non-Pomodoro focus timer built around two ideas:

1. **Part 1 — Cube Gesture Timer.** A physical-feeling timer. Flip the phone face down, shake it, or double-tap the dial to cycle presets (`5 → 15 → 30 → 60 min`) or double the current duration (`×2`, clamped to 120 min). Each gesture has its own enable switch and action.
2. **Part 2 — Focus / Session Mode.** Attach a task label, get an optional completion check-in, repeat or restart a session in one tap, and choose one of three completion alerts: soft chime, clean vibration, or an in-app screen-flash pulse.

It is intentionally **not** a Pomodoro app: there is no forced break cycle and no rigid work/rest ratio.

### Two signature visual themes

| Spectrum Ring (default) | Minimal Amber |
|---|---|
| ![Spectrum Ring theme](docs/theme-spectrum.png) | ![Minimal Amber theme](docs/theme-amber.png) |
| 16-segment multi-color dial (blue, teal, amber, orange, coral) around a crisp digital readout, with an inner gradient sweep ring. Lit segments and sweep shorten as time elapses. | Pure black/charcoal dial with 60 amber ticks and a thick amber arc. Ticks and arc progressively dim and deplete clockwise until completion. |

Switch themes live from the main timer screen or from **Settings**. Both themes share low-glare dark surfaces and eye-comfort controls:

- **Warm night tint** — optional gentle amber overlay that reduces blue glare.
- **Night dimming** — 0–45% overall brightness reduction without touching system brightness.

### App icon

<img src="docs/icon.png" alt="CUBE TIMER adaptive icon, round mask, monochrome themed icon and small-size previews" width="820" />

- Adaptive `ic_launcher` and `ic_launcher_round` (API 26+), drawn as pure VectorDrawable so it stays sharp at every launcher size.
- **Matte dark-charcoal squircle** background with a subtle **hexagonal cube contour** framing the dial.
- **Metallic-rimmed circular dial** with a specular sweep on the upper left.
- **20 segmented spectrum ticks** — amber, green, cyan and coral — sweeping clockwise around the dial.
- Central **LCD-style `25:00` readout** in seven-segment glyphs with a small `MIN` sub-label.
- Android 13+ **monochrome** layer for themed icons (`mipmap-anydpi-v33`), tinted by the launcher.
- Designed to stay legible down to 48 px without clipping or blur.
- Android renders **CubeTimer** beneath the launcher icon using `@string/app_name`; the wordmark is not baked into the icon. Inside the app, the main screen and the About card show the `CUBE TIMER` lockup (`CUBE` white, `TIMER` cyan) next to the new artwork.

---

## Feature tour

### Part 1 — Cube gestures, Pocket Mode, debounce, Undo

| Gesture | Default action | How it is detected | Settings |
|---|---|---|---|
| **Flip** | Cycle presets | Low-pass gravity estimate; face-down triggers after the phone has rested upright. Re-arms only after an upright hold. | Enable/disable, action: *Cycle presets* or *×2 duration* |
| **Shake** | ×2 duration | Linear-acceleration magnitude with a cooldown so one shake is one trigger. | Enable/disable, action: *Cycle presets* or *×2 duration* |
| **Double-tap** | Cycle presets | On-screen double-tap on the timer dial. | Enable/disable, action: *Cycle presets* or *×2 duration* |

- **Pocket Mode** (quick toggle on the timer screen and in Settings): while enabled, flip and shake triggers are suppressed when the proximity sensor reports *near* (covered/in a pocket). If the device has **no proximity sensor**, the safe fallback is to keep sensor gestures suppressed entirely while Pocket Mode is on. On-screen double-tap still works because the screen must be visible and touched.
- **Auto-enable at session start** (optional): turns Pocket Mode on when a new focus session starts.
- **Debounce window:** every gesture passes through a confirmation delay clamped to **400–600 ms** (default **500 ms**, adjustable in Settings with 50 ms steps). A pending gesture shows a small *Confirming gesture…* chip; a newer proposal replaces the old one, and a single proposal can apply only once.
- **Undo:** every applied gesture-triggered duration change shows a snackbar with **Undo** (for example, *Timer set to 30:00 · Undo available*). Undo restores the previous duration, remaining time and running/paused/idle state — a running timer resumes with the exact remaining time it had before the gesture. Manual controls clear the Undo snapshot. If the timer is already at the 120-minute clamp, ×2 reports *Already at the 120 minute maximum* and shows no misleading Undo.

### Part 2 — Focus session, repeat, check-in, Exit Lock

- **Task label:** attach an optional task to the timer (up to 80 characters). It is saved locally and shown in the completion dialog.
- **Completion check-in:** optional per-session switch. When enabled and a task label exists, the completion dialog asks *Did you finish this task?* with **Yes, done** / **Not yet**.
- **Quick Restart / Repeat:** the replay button restarts the current duration at any time (running, paused, idle) and repeats after completion; the completion dialog also has a one-tap **Repeat session** button.
- **Exit Lock:** **off by default**, explicitly toggled per session. While the session is running or paused, Back, Settings and Reset are guarded: Back opens the Exit Lock dialog, then the user must **hold for 1.5 seconds** to exit (double confirmation). Completing, resetting (when unlocked) or exiting releases it.
- **Android kiosk reality check:** Exit Lock is an in-app speed bump, not an OS-level lock. For OS-level locking, use Android **Screen Pinning** (*Settings › Security › Screen pinning*), which can still be unpinned with Back + Overview. True kiosk lockdown requires **Device Owner / fully managed device** mode via Android Enterprise. This note is shown in the Exit Lock dialog and in Settings.

### Three completion alert modes

Choose one alert mode on the main screen or in Settings:

| Mode | What happens | Notes |
|---|---|---|
| **Sound** | Soft built-in two-note chime on the notification stream | No audio asset or network needed |
| **Vibration** | Clean waveform (`130 / 90 / 130 / 90 / 260 ms`) with amplitude shaping where supported | Respects system silent mode; uses the normal `VIBRATE` permission |
| **Screen-Alert** | Bold opaque full-screen pulse and a 20 dp glowing edge frame | **Never uses the camera flashlight.** No camera or flashlight permission is requested. |

### High-visibility Screen-Alert — introduced in v0.1.1, unchanged in v0.1.3

Open **Settings → Alerts** and select **Screen-Alert**:

- **Colors:** Amber/Orange (default), Warm White, or High-Contrast Red/Blue. Red/Blue alternates once per full 1.6-second cycle; Amber and White retain their color. The pulse rises, holds, falls and repeats without a fast strobe.
- **Timeout:** 15 / 30 / 60 / 120 seconds, or **Until stopped**. The default is 30 seconds. The timeout continues across app backgrounding and Activity recreation while the process lives.
- **Temporary brightness boost:** off by default, opt-in maximum brightness for the app window only. The exact previous window brightness (including Android's `-1` automatic sentinel) and keep-screen-on flag are restored on Stop, timeout, backgrounding or disposal/recreation. System brightness is never written; no extra permission is needed.
- **Steady High-Glow:** no animation or color alternation. Red/Blue falls back to Warm White. Disabling system animations also forces this steady fallback. The light remains bright; this is not a guarantee of photosensitivity safety.
- **Immediate Stop:** an always-visible, large **STOP / DISMISS** button and Back dismiss immediately with no exit fade. The completion/check-in dialog appears only after the light alert stops, never over it. Hidden timer gestures cannot alter the session during the alert.
- **Test Screen-Alert:** explicit bright-light preview uses the same renderer, timeout and brightness lifecycle without counting a completed session.

**Warning:** bright or pulsing light, especially Red/Blue, may trigger seizures or migraine. Use Steady High-Glow or Sound/Vibration if sensitive; stop immediately if uncomfortable. Warnings, controls and alert text are translated in English, German and Arabic (RTL).

**Foreground only:** the alert does not wake the lock screen, create a background overlay or provide guaranteed alarms after process death. Normal theme dimming/warm tint stays unchanged underneath the opaque alert and reappears on dismissal.

### Localization & RTL

- Full string parity across **English (`en`)**, **German (`de`)** and **Arabic (`ar`)** — 138 string keys in each locale.
- In-app language picker in Settings. Arabic switches the entire Compose tree to **RTL** via locale-wrapped context and `android:supportsRtl="true"`.
- Android 13+ `localeConfig` metadata is included, and App Bundle language splitting is disabled so an in-app language switch always has all three locales available.

---

## Verification

The CUBE TIMER icon release retains all v0.1.2 behavior and was verified with the following commands:

```bash
./gradlew :app:testDebugUnitTest :app:lintDebug :app:assembleDebug
```

| Check | Result |
|---|---|
| `:app:testDebugUnitTest` | **110 tests, 0 failures, 0 errors** |
| `:app:lintDebug` | **No issues found** (no errors, no warnings) |
| `:app:assembleDebug` | **BUILD SUCCESSFUL** — `app/build/outputs/apk/debug/app-debug.apk` |

### What the unit tests cover

- **Timer engine & duration rules** — presets `5 → 15 → 30 → 60 → 5`, cycle from doubled/custom values, ×2 clamping at 120 minutes, clock formatting, pause/resume/restart/reset, completion.
- **Visual theme math** — Spectrum Ring 16-segment depletion and sweep; Minimal Amber 60-tick depletion and arc sweep; monotonic depletion; empty at completion; geometry and storage keys.
- **Gesture safety** — independent per-gesture config, debounce clamped to 400–600 ms, boundary confirmation, replacement by newer proposals, single consumption, Pocket Mode suppression (near, far, missing sensor fallback, double-tap exception), auto-enable rule, flip/shake detector state machines.
- **Undo restoration** — idle, running and paused snapshots; remaining time preserved; running timer resumes correctly; rejected no-op changes; manual controls clear the snapshot.
- **Exit Lock** — off by default, active only while running/paused, toggle/reset behavior, 1.5-second hold math, completion releases the lock, repeat re-arms the session toggle.
- **Alerts** — one channel per mode; repeating pattern rise/hold/fall and cycle boundaries; Red/Blue cycling; bounded brightness; steady and system-animation-off fallbacks; timeout boundaries, unlimited timeout and invalid-value fallback; exact brightness/keep-awake restoration, repeated begin, idempotent restore and background/resume re-capture; storage keys and manifest permission guards.
- **Localization parity & branding** — exact key and placeholder parity for `en` / `de` / `ar`, non-blank translations, Arabic script check, locale config and RTL manifest flags, language tag fallback; exact CubeTimer name/version in all locales and unchanged package/launcher wiring.
- **Launcher artwork** — the adaptive icon declares all three layers (background, foreground, monochrome); the v26 and v33 wrappers wire the right layers; the charcoal squircle, hexagonal cube contour, metallic bezel, all 20 spectrum ticks (5 per colour) and the LCD `25:00` readout plus `MIN` letterforms are present; the artwork stays inside the adaptive-icon safe zone; the monochrome layer is a single-colour silhouette carrying the full tick ring; the `CUBE TIMER` wordmark is present in all three locales and wired into the About screen.
- **Focus session rules** — task title sanitizing/limiting, check-in gating, check-in results.

### Build locally

Requirements: **JDK 17** and the **Android SDK with platform 34 and build-tools 34.0.0**.

```bash
# Point Gradle at your SDK (not committed)
echo "sdk.dir=/absolute/path/to/Android/Sdk" > local.properties

./gradlew :app:testDebugUnitTest
./gradlew :app:lintDebug
./gradlew :app:assembleDebug
# APK: app/build/outputs/apk/debug/app-debug.apk
```

---

## Architecture

```text
app/src/main/java/com/cubepulse/app/
├── MainActivity.kt                  Edge-to-edge Activity, locale wrapping, Compose entry
├── CubePulseViewModel.kt            Timer ticking, gesture debounce, alerts, Exit Lock, settings
├── domain/                          Pure Kotlin, no Android dependencies, fully unit-tested
│   ├── TimerDuration.kt             Presets, ×2 clamp, MM:SS formatting
│   ├── TimerEngine.kt               Deterministic timer state machine + Undo snapshots
│   ├── GestureRules.kt              Per-gesture config, Pocket Mode gate, debounce clamp
│   ├── GestureDebouncer.kt          400–600 ms confirmation window
│   ├── GestureDetectors.kt          FlipDetector + ShakeDetector
│   ├── ExitLockPolicy.kt            Exit Lock active rule + hold-to-exit math
│   ├── Alerts.kt                    AlertMode + AlertPlanner + persisted light preferences
│   ├── ScreenAlert.kt               Pattern/color/timeout rules + exact window restore state
│   ├── RingThemeMath.kt             Spectrum/Amber progress depletion math
│   ├── FocusSessionRules.kt         Task title and check-in rules
│   └── AppSettings.kt               Settings + language models
├── platform/
│   ├── LocaleStore.kt               Locale resolution, SharedPreferences, context wrapping
│   ├── SettingsRepository.kt        Preferences DataStore, local-only
│   └── CompletionAlertPlayer.kt     ToneGenerator chime + Vibrator waveform
└── ui/
    ├── CubePulseRoot.kt             Theme, navigation, snackbars, completion + Exit Lock dialogs
    ├── ScreenAlertOverlay.kt        High-visibility light renderer + lifecycle window brightness adapter
    ├── MainTimerScreen.kt           Timer screen, live theme switcher, gestures, focus card
    ├── SettingsScreen.kt            Appearance, language, gestures, alerts, stats, kiosk note, about
    ├── SensorGestureEffects.kt      Lifecycle-aware accelerometer/proximity bridge
    ├── components/TimerDial.kt      Custom Canvas dials for both themes
    ├── components/Common.kt         Theme background, cards, toggle rows, mini theme previews
    ├── components/CubeTimerWordmark.kt  CUBE (white) + TIMER (cyan) brand lockup
    └── theme/Theme.kt               Spectrum + Amber Material 3 color schemes and typography
```

**Design choices**

- **Pure domain, thin Android layer.** Timer, debounce, Pocket Mode, Undo, Exit Lock, alert planning and ring math are plain Kotlin classes with monotonic timestamps passed in, so they are deterministic and fast to test without Robolectric.
- **Monotonic timing.** The ViewModel ticks every 50 ms against `SystemClock.elapsedRealtime()` rather than wall-clock time, so countdowns are not affected by clock changes. Pause/resume preserves exact remaining milliseconds.
- **Local persistence.** Preferences DataStore stores theme, eye comfort, gesture bindings, debounce, Pocket Mode, alert preferences, check-in default, task label and session stats. Language lives in a tiny SharedPreferences file so it can be read synchronously in `attachBaseContext` before the first frame.
- **No network stack.** No Retrofit/OkHttp/INTERNET permission; the app is fully functional in airplane mode.

### Project layout

```text
cube-pulse/
├── app/                             Android application module
├── docs/                            Design previews (preview.png, icon.png) and their HTML sources
├── tools/                           Launcher-icon generators and renderers
│   ├── generate_launcher_icons.py   Emits the adaptive + monochrome VectorDrawable assets
│   ├── render_vector.py             Rasterizes the VectorDrawables to PNG for visual review
│   ├── export_icon_svg.py           Exports the artwork as SVG for the HTML previews
│   └── compose_icon_banner.py       Builds the docs/icon.png banner from the rendered layers
├── gradle/wrapper/                  Gradle 8.7 wrapper
├── build.gradle.kts                 AGP 8.5.2, Kotlin 2.0.21, Compose plugin
├── settings.gradle.kts
├── LICENSE                          MIT
└── README.md
```

### Regenerating the launcher artwork

The icon assets are generated, not hand-edited. After changing the reference
measurements in `tools/generate_launcher_icons.py`:

```bash
python tools/generate_launcher_icons.py                 # -> app/src/main/res/drawable/*.xml
python tools/render_vector.py app/src/main/res preview   # -> preview/*.png (visual check)
python tools/export_icon_svg.py                         # -> docs/cube-timer-icon*.svg
python tools/compose_icon_banner.py preview docs/icon.png
```

`LauncherIconTest` asserts the generated geometry, so a broken regeneration
fails the build rather than shipping a malformed icon.

---

## Scope notes for v0.1.3

- This is a **Phase 1 MVP**. There is no cloud sync, account, widget, Wear OS app, or Play Store listing.
- The timer runs against a monotonic clock while the app process is alive; a running timer is not restored after the process is killed by the system (settings, task label and stats are persisted).
- Exit Lock cannot override the system Home/Recents gestures or force-stop; use Android Screen Pinning for OS-level protection and Device Owner provisioning for true kiosk mode.
- The published APK is debug-signed for easy sideloading. A production release should use a private release keystore and a release build.
- Unit tests and lint validate the pattern and restoration policy. No physical device or emulator was available for on-device brightness, lifecycle, or sensor testing; run the preview and background/rotation checks on your Android device before relying on it.

---

## License

MIT © 2026 Benkhelifafarouk. See [LICENSE](LICENSE).
