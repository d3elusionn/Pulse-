# Pulse

Android maintenance, hardware diagnostics and device monitoring. Formerly Galaxy Optimizer. Designed for compatible devices across manufacturers running Android 6.0 or later (Standard) or Android 7.0 or later (Advanced). Developed with ChatGPT (GPT-6.2 by OpenAI).

Mantenimiento, diagnóstico de hardware y monitorización de Android. Antes Galaxy Optimizer. Compatible con dispositivos de distintas marcas que ejecuten Android 6.0 o superior (Standard) o Android 7.0 o superior (Advanced).

**Release candidate 9:** the app keeps the legacy application ID `cl.galaxyoptimizer` to support updates when signing keys match. It is not yet a stable release. Pulse now has its own repository. The original Galaxy Optimizer repository preserves the earlier development history.

## Current download / Descarga actual

**Pulse v1.0 RC 9** — two editions / dos ediciones.

| Edition / Edición | Minimum Android | Download / Descarga |
| --- | --- | --- |
| Standard | 6.0 (API 23) | [APK](https://github.com/d3elusionn/Pulse-/releases/download/v1.0-rc.9/Pulse-Standard-v1.0-rc.9.apk) · [SHA-256](https://github.com/d3elusionn/Pulse-/releases/download/v1.0-rc.9/Pulse-Standard-v1.0-rc.9.apk.sha256) |
| Advanced | 7.0 (API 24) | [APK](https://github.com/d3elusionn/Pulse-/releases/download/v1.0-rc.9/Pulse-Advanced-v1.0-rc.9.apk) · [SHA-256](https://github.com/d3elusionn/Pulse-/releases/download/v1.0-rc.9/Pulse-Advanced-v1.0-rc.9.apk.sha256) |

Both include diagnostics, cleaning, basic profiles, device lab and CPU benchmark. Only Advanced includes Shizuku libraries and privileged tools. Both use the same application ID, so they replace one another rather than coexist; same-signature installation is required. Restore advanced settings before switching to Standard, and restore all saved changes before uninstalling or clearing data. Debug signing keys may differ across releases.

Ambas incluyen diagnóstico, limpieza, perfiles básicos, laboratorio y prueba de CPU. Solo Advanced incorpora bibliotecas de Shizuku y herramientas privilegiadas. Comparten identificador de aplicación, por lo que se sustituyen entre sí; se requiere la misma firma. Restaura los ajustes avanzados antes de pasar a Standard y todos los ajustes antes de desinstalar o borrar datos. Las firmas de desarrollo pueden variar entre versiones.

[Release notes / Notas de la versión](https://github.com/d3elusionn/Pulse-/releases/tag/v1.0-rc.9)

Independent repository for Pulse releases, starting with RC 3. / Repositorio independiente de Pulse, a partir de RC 3.

[Original Galaxy Optimizer repository / Repositorio anterior](https://github.com/d3elusionn/Galaxy-Optimizer) · [Source snapshot / Código de origen](https://github.com/d3elusionn/Galaxy-Optimizer/tree/551e52e660565729ff05aa202b88bd5fe68598d4)

**[Changelog / Historial de cambios](CHANGELOG.md)** · **[Releases / Descargas](https://github.com/d3elusionn/Pulse-/releases)**

## Supported devices / Dispositivos compatibles

| Device / Dispositivo | Minimum OS / Sistema mínimo de la app | Validation / Validación |
| --- | --- | --- |
| Samsung Galaxy J2 Prime (SM-G532 series) | Android 6.0 | Intended / Prevista |
| Samsung Galaxy J2 Core (SM-J260 series) | Android 8.1 | Intended / Prevista |
| Samsung Galaxy A02 (SM-A022 series) | Android 10 | Intended / Prevista |
| Samsung Galaxy A11 (SM-A115 series) | Android 10 | Intended / Prevista |
| Other Samsung Galaxy and other Android brands | Android 6.0+ Standard / 7.0+ Advanced | Potential / Potencial |

Minimum Android version is 6.0 (API 23) for Standard and 7.0 (API 24) for Advanced. The listed phone models are design targets, not a certified device list. Android version and OEM restrictions determine which features work. Physical tests on these models are not yet confirmed.

La versión mínima es Android 6.0 (API 23) para Standard y Android 7.0 (API 24) para Advanced. Los modelos indicados son objetivos de diseño, no una lista certificada. Las funciones dependen de la versión de Android y de las restricciones del fabricante. Aún no se han confirmado pruebas físicas en estos modelos.

## Additional potentially compatible phones / Otros teléfonos potencialmente compatibles

These are examples of devices that may run the APK if their **installed Android version** meets the requirement. They are not certified or physically tested models. Some older variants shipped with an earlier Android version and require an update. The app is not restricted by manufacturer. 

Estos son ejemplos de equipos que podrían ejecutar el APK si su **versión instalada de Android** cumple el requisito. No son modelos certificados ni probados físicamente. Algunas variantes antiguas necesitan actualizar Android. La aplicación no está restringida por fabricante.

| Example models / Modelos de ejemplo | Requirement / Requisito |
| --- | --- |
| Samsung Galaxy J1 (2016), J2 (2016), J3 (2016/2017), J5/J7 (2015–2017), J2 Prime, J7 Prime | Android 6.0+ Standard / 7.0+ Advanced |
| Samsung Galaxy J2 Core, J4, J4 Core, J6, J8 | Android 6.0+ Standard / 7.0+ Advanced |
| Samsung Galaxy A01, A01 Core, A02, A03, A04, A05, A06, A10, A11, A12, A13, A14, A15, A20, A21s, A30, A50, A51, A52, A54, A55 | Android 6.0+ Standard / 7.0+ Advanced |
| Samsung Galaxy M10, M12, M20, M21, M31, M32; S6–S24; Note 8–20 families | Android 6.0+ Standard / 7.0+ Advanced |
| Motorola Moto E4, E5, E6, E7, E13, G4, G5, G6, G7, G8, G9, G Power, G54, G84, G85, G86 | Android 6.0+ Standard / 7.0+ Advanced |
| Xiaomi Redmi 4A, 5A, 6A, 7A, 8A, 9A, 10A, 12C; Redmi Note 5–13 families; POCO M3, X3, X5 | Android 6.0+ Standard / 7.0+ Advanced |
| Huawei Y5/Y6/Y7/Y9 (2018–2019), P20 Lite, P30 Lite; Nokia 1/2/3/5/6 series; LG K10 (2017), K40, K50 | Android 6.0+ Standard / 7.0+ Advanced |
| Google Pixel, OnePlus, OPPO, Realme, Vivo, Honor and other Android smartphones | Android 6.0+ Standard / 7.0+ Advanced |

On Android 14+, RAM management opens system options rather than closing other apps automatically. On older versions Android may ignore requests to close background processes. Hardware readings, widget behavior and file access depend on the system and manufacturer. See [Android platform restrictions](https://developer.android.com/about/versions/14/behavior-changes-all#kill-background-processes).

En Android 14 o superior, la gestión de RAM abre opciones del sistema en lugar de cerrar otras apps automáticamente. En versiones anteriores Android puede ignorar solicitudes de cierre de procesos. Las lecturas de hardware, los widgets y el acceso a archivos dependen del sistema y fabricante.

## Pulse v1.0 RC 9

Advanced: optional movable floating FPS counter. Select a game in Advanced mode → FPS Monitor, allow overlay permission, then enable the counter. Samples presented frames for an identifiable SurfaceFlinger layer roughly once per second. Shows — FPS when reliable data is unavailable, not display Hz. Close with × or Stop counter in Pulse; ends at screen-off or after 30 minutes. Uses a user-initiated foreground service only while active; no screen capture, accessibility access or automatic startup. OEM support, measurement accuracy and overhead need physical testing. Standard has no overlay service or permissions.

## Pulse v1.0 RC 8

Advanced only / Solo Advanced:
- Reversible optional-preload disabling (small explicit allowlist; no uninstallation).
- Per-app background restriction (Android 9+), verified readback and backup.
- Selective ART speed-profile compilation (Android 8+), not exactly reversible; no forced compilation or profile deletion.
- Conservative logical resolution trial at 85% of physical dimensions, no density changes, with original reset backup.
- Cold-launch timing using Android Activity Manager TotalTime; up to three recent measurements per app.
- FPS Monitor: 15-second on-demand sample of unique SurfaceFlinger presentation timestamps after 5-second preparation. Requires a single identifiable surface and compatible OEM output. No floating overlay, persistent service, or fabricated FPS; not internal game engine FPS.
- Local operation history and advanced restoration. No guaranteed performance gain; physical verification pending.

## Pulse v1.0 RC 7

- Two editions from a shared codebase: Standard (Android 6.0+) and Advanced (Android 7.0+).
- Shizuku dependency and provider only in Advanced. Shared basic features, including CPU benchmark.
- Builds, lint checks, APK minimum SDK verification and signing checks for both variants.

## Pulse v1.0 RC 6

**Compatibility / Compatibilidad:** Shizuku 13.1.5 requires Android 7.0 (API 24) or later, even in standard mode of this APK. Android 6.0 devices can continue using [RC 5](https://github.com/d3elusionn/Pulse-/releases/tag/v1.0-rc.5), without Shizuku. / Shizuku 13.1.5 exige Android 7.0 (API 24) o superior, incluso en el modo normal de este APK. Los equipos con Android 6.0 pueden seguir usando RC 5, sin Shizuku.

- Optional Advanced Mode using Shizuku v13+, primary Android user only. See [Shizuku setup](https://shizuku.rikka.app/guide/setup/). Standard mode remains available without it.
- System animation scales with original-value backup and readback.
- Explicit force-stop of eligible selected third-party apps with protected app exclusions. This may interrupt notifications and background work; reopen the app to resume use.
- Native Game Mode for Android-classified games where the manufacturer exposes readable and supported modes, with backup and readback.
- Advanced Restore Center: restore saved animation/game-mode values before uninstalling or clearing Pulse data.
- Single-thread SHA-256 CPU workload benchmark with three-round median, saved baseline, temperature check and comparison.
- Adds Shizuku API/provider 13.1.5. No persistent Pulse daemon, arbitrary shell input, kernel changes or thermal bypass. Physical testing required. Debloater, resolution/refresh control, ART tuning and other benchmark workloads are not implemented in this stage.

## Pulse v1.0 RC 5

- Expanded camera specifications, high-resolution outputs, sensor and optics metadata, and reported video modes. No new permissions or dependencies.

## Pulse v1.0 RC 4

- Display details distinguish the current refresh rate from all Android-reported supported rates and the maximum detected rate.
- Shows supported rates at the active resolution separately when they differ, and displays the maximum in the device specifications overview.
- Refresh rates are detected locally on every device; adaptive panel rates not exposed by Android may be absent. No new permissions or dependencies.

## Pulse v1.0 RC 3

- Smart Optimize: local, on-demand analysis of memory pressure, data partition free space, battery and Android thermal status, with actionable recommendations. No automatic changes or fabricated optimization score.
- Protected Apps: persistent exclusions for manual and automatic Pulse RAM cleanup, including profiles and widgets. Does not control Android's own process management.
- Restore Center: inspect saved display and sync settings and explicitly restore them through Balanced.
- Charging Monitor: net battery current, average current, voltage, estimated net battery power, temperature and thermal status (Android 10+ when supported). Runs only while visible; sensor values may be unavailable. Net battery power is not charger power.
- Lite Mode: reduces monitor refresh rate to five seconds, disables live graph drawing and facts, and simplifies button feedback. Core tools remain available.
- No additional permissions or runtime dependencies. Physical testing, Shizuku, persistent history, duplicate cleaning, unused app analysis, reports and stable signing remain pending.

## Pulse v1.0 RC 2

- Current profile card in Home, Tools, Profiles, Custom Profile and profile results, with shortcuts to change profiles.
- Highlight the selected profile in the profile list. Store the last application attempt timestamp and show actual Android brightness, screen timeout, sync and battery saver readings when opening or refreshing the status.
- The saved profile selection is distinct from actual system settings. No claim of sustained optimization, and no new permissions.

## Pulse v1.0 RC 1

- New universal Pulse identity, minimal waveform launcher icon and Tools navigation.
- Foreground live monitor: RAM usage and battery temperature charts, battery charge, charger state and free storage. Up to 60 samples in memory, refreshed every two seconds only while the monitor is visible.
- Device diagnostics: five-color screen area, touch coverage grid, short audio tone, haptic feedback request and sensor inventory. These are manual checks, not certified hardware tests.
- Gaming and custom profiles: configurable brightness (10–100%), screen timeout and optional sync pause, with read-back results and Balanced restoration. Gaming uses a five-minute timeout and requests background cleanup on supported Android versions. No FPS boost or CPU overclock claims.
- Battery Lab shortcut, About Pulse and local privacy disclosure.
- No new permissions or dependencies. Advanced Shizuku integration, persistent statistics, advanced duplicate cleaner, benchmarks, network diagnostics and permanent signing are not implemented in RC 1.
- Physical tests on supported Android versions and stable signing are required before 1.0 final. This prerelease uses a debug signing key; an existing installation may require uninstalling if the signing keys differ.

## v1.5 Beta 11 (Galaxy Optimizer historical release)

- Expanded offline SoC name resolver for Qualcomm Snapdragon, MediaTek Dimensity/Helio, Samsung Exynos and Google Tensor identifiers. Uses the reported commercial name when present, known chip aliases, and verified model information to resolve selected shared identifiers.
- Moto G86 / G86 Power with MT6878 resolves to MediaTek Dimensity 7300. Other devices sharing a chip identifier are shown as a processor family when the exact variant cannot be established. Unknown commercial names remain explicitly unavailable; raw identifiers are preserved.
- CPU facts use the same resolver. Duplicate hardware identifiers are hidden and the reported chip manufacturer is displayed when available.
- Consistent 12 dp spacing between major cards, buttons and summary rows; standardized back navigation on device details.
- No new permissions or dependencies. The offline reference table is not exhaustive; physical-device testing is pending.
- References: [Motorola G86 Power specifications](https://www.motorola.cl/moto-g86-power-5g/p), [Qualcomm identifiers](https://aloha.firmware.icu/ReferenceTables/QCSiliconCodenameReferenceTable.html), [MediaTek processors](https://en.wikipedia.org/wiki/List_of_MediaTek_systems_on_chips), [Google Tensor identifiers](https://en.wikipedia.org/wiki/Google_Tensor).

## v1.5 Beta 10 (retained features)

- Universal device-specific facts, generated on-device from the hardware and software exposed by Android, regardless of brand or model. No model-specific fact lists.
- Each supported section prioritizes a randomly selected fact based on detected specifications. General facts are used only when no different device-specific fact is available.
- Camera facts use the actual reported JPEG output size, aperture and video output size when available.
- The displayed device name is based on Android manufacturer/model fields. Unavailable information is not guessed. No additional permissions, identifiers, network requests or dependencies.
- Existing processor-name mappings and battery design-capacity references remain separate from the fact generator.

## v1.5 Beta 9 (historical; superseded by Beta 10)

- Personalized Did you know? facts derived locally from model, processor, available CPU cores, Android ABI, system-accessible RAM, data partition, battery readings, display mode, camera features and Android version where available.
- Historical implementation: hardware detection supported all models, but two models also had manually written examples. Beta 10 removes this distinction.
- The first fact on a supported section prefers a device-specific fact; subsequent visits randomly mix personalized and contextual general facts without immediate repeats during the activity lifetime.
- No device identifiers, personal information, network requests or additional permissions are needed for this feature.
- Fixed API 23 compatibility of camera list sorting (Galaxy Optimizer).
- References: [Android Build](https://developer.android.com/reference/android/os/Build), [MemoryInfo](https://developer.android.com/reference/android/app/ActivityManager.MemoryInfo), [Galaxy J2 Core](https://news.samsung.com/global/samsung-unveils-the-galaxy-j2-core-an-introductory-smartphone-packed-with-performance), [Galaxy A11](https://news.samsung.com/cl/la-nueva-serie-galaxy-a-ya-esta-disponible-en-el-pais).

## v1.5 Beta 8 (retained features)

- Camera specifications in Device → Cameras: front, rear and any additional camera IDs exposed by Android; reported sensor resolution, maximum JPEG resolution, aperture, focal length, flash, focus and maximum video output size.
- Camera2 metadata only: no camera opening, photo capture or CAMERA permission. Some manufacturers hide auxiliary cameras or metadata; output sizes are not guaranteed recording modes.
- Expanded 67 bilingual facts organized by section, including camera, CPU/GPU, RAM, battery, display, storage, system, maintenance, profiles, widget, applications, settings, home and device overview. One random relevant fact per visit or refresh, avoiding immediate repeats during the activity lifetime.
- Existing useful tips remain unchanged. No additional permissions or dependencies.
- [Android CameraManager](https://developer.android.com/reference/android/hardware/camera2/CameraManager) and [CameraCharacteristics](https://developer.android.com/reference/android/hardware/camera2/CameraCharacteristics).

## v1.5 Beta 7 (retained features)

- Contextual Useful tips: bulleted advice in Clean, Free RAM, Free storage, Battery, Profiles and Widget settings.
- Did you know?: one random fact per visit or refresh on Home and device detail pages (CPU/GPU, RAM, storage, display, system and battery). The immediately preceding fact is excluded during the activity lifetime.
- 19 tips and 29 facts in Spanish and English, shown below existing tools and readings. No network requests, new permissions or background services.
- Further reading: [Android memory management](https://developer.android.com/topic/performance/memory-overview), [display density](https://developer.android.com/training/multiscreen/screendensities), [Samsung heat prevention](https://www.samsung.com/us/support/troubleshoot/TSG10013287/).

## v1.5 Beta 6 (retained features)

- In-app bilingual Battery Health walkthrough with six steps, charge-counter availability, charger status, refresh button, elapsed time and charge progress.
- Session status explains missing requirements, expired sessions or inconsistent readings. No background monitoring; unplugging while the app is closed cannot be detected automatically.
- To measure: verify original capacity, plug in at 80% or below, start measurement, charge at least 20 percentage points over at least 10 minutes without unplugging, refresh and finish while still connected, then repeat during normal charging sessions. No need to charge to 100% or discharge to 0%.

## v1.5 Beta 5 (retained features)

- Battery Health: estimated maximum capacity relative to original capacity, in percent and mAh. Uses readable driver full-charge/design capacity first, then the median of up to 12 manually recorded charging sessions, then a preliminary estimate from Android's remaining charge counter at 50% charge or higher.
- Original capacity is taken from the driver when available, a small model lookup (Galaxy J2 Core/J2 Prime 2600 mAh, A11 4000 mAh, A02 5000 mAh), or a user-entered override. Typical model capacity is not a guaranteed individual battery rating.
- The session tool stores a start reading and a user-confirmed end reading after at least 20 percentage points of uninterrupted charging and 10 minutes. No background service, root or new permissions. The app cannot independently verify continuity while closed.
- Method, confidence, source and valid session count are displayed. Unsupported or implausible readings are not converted into a fictitious percentage. These are uncalibrated estimates, not a manufacturer-certified battery health measurement.
- Local history can be cleared after battery replacement.

References: [Android BatteryManager](https://developer.android.com/reference/android/os/BatteryManager), [Samsung Galaxy J2 Core](https://news.samsung.com/global/samsung-unveils-the-galaxy-j2-core-an-introductory-smartphone-packed-with-performance), [Samsung Galaxy A11](https://news.samsung.com/cl/la-nueva-serie-galaxy-a-ya-esta-disponible-en-el-pais), [Samsung Galaxy A02](https://news.samsung.com/ru/galaxy-a02-smartfon-dlya-aktivnykh-polzovateley).

## v1.5 Beta 4 (retained features)

- Minimal adaptive launcher icon, with a rounded fallback. Widget keeps transparent layout and updates silently without popup messages or inline cleanup text.
- Back navigation returns to the preceding screen, including nested cleaning and hardware screens. Returning to a file scan refreshes its results.
- Battery condition from Android and optional estimated capacity health from readable driver full/design capacity values; unavailable otherwise. The condition "Good" is not a wear percentage.
- Profiles execute actions directly and report actual display settings and sync state. Performance requests RAM cleanup, clears own cache, restores previously paused sync and can restore brightness/adjust screen timeout to 60 s. Battery life can limit brightness and timeout and optionally pause auto-sync (may delay messages/email/contact updates). Balanced restores saved changes. Screen settings require special user authorization; denied settings are reported rather than assumed successful.
- No automatic CPU overclock or forced system battery saver. RAM cleanup depends on Android. The new beta has not been physically tested.

## v1.5 Beta 3 (retained features)

- Minimal line icons and transparent, icon-first widget; battery shown in compact layout and temperature/storage on expanded layout. The action button has a translucent background for readability.
- Select all / clear all for app lists, widget target selection and visible deletable files. File deletion still requires confirmation.
- Decimal GB, MB and KB (1 GB = 1,000,000,000 bytes); estimates still depend on Android.
- Performance runs RAM cleanup and own-cache cleanup, showing results without redirecting to the RAM screen. Optional screen settings: brightness and timeout; Balanced restores saved values; Battery life offers lower brightness and shorter timeout. No CPU boost or automatic battery-saver toggle.

- Build checks APK minimum SDK and signature verification; publishes SHA-256 checksum. Debug signing may still conflict with an older installed APK. No physical installation verification yet.

## v1.5 Beta 2 (retained features)

- Visual refresh: fixed bottom navigation with native drawn icons, circular RAM indicator, primary and secondary actions, rounded cards with clearer typography, grouped settings and refined hardware details.
- Widget typography and spacing refined; existing widget behavior and dimensions retained.
- Existing language, accent color, cleanup and hardware features preserved, including light/dark themes and profiles.
- No additional runtime dependencies or permissions. Physical-device testing pending.

## v1.5 Beta 1 (retained features)

- Redesigned Home / Clean / Device / Settings navigation, with direct RAM action.
- Smaller resizable home widget, with compact battery, temperature and storage summary. Exact size depends on the launcher.
- One-tap background-process cleanup on Android 6–13 without required preselection; optional saved list limits targets. Automatic exclusions are best-effort, not exhaustive. Closing processes may interrupt work and notifications; no RAM gain is guaranteed. Android 14+ opens management instead.
- Widget reports RAM before and after and request count.
- Known SoC names (including Snapdragon 450 and Exynos 7570), raw identifiers, OS-supported ABIs and explicit binary units.
- Performance profile requests cleanup; battery-life profile can reduce system brightness with Android permission; balanced restores saved brightness. No CPU clock or battery-saver override.
- Earlier v1.4 tested on Galaxy A11 and J2 Core; widget and usability issues reported. New beta needs fresh device tests.

## v1.4 Beta 2 (retained features)

- Redesigned launcher icon: rounded blue performance gauge. Adaptive icon on Android 8+; rounded vector fallback on older supported versions. / Nuevo icono de inicio redondeado y adaptativo.
- All optimization tools, device information, color choices and widgets are retained. / Se conservan todas las funciones anteriores.

## v1.4 Beta 1 (retained features)

- Eight selectable accent colors plus the original palette. The selected color is saved locally and applies to app controls and widget action/text. Widget progress tint follows the accent on Android 12+ and stays neutral on older versions.
- Color selection uses readable light/dark variants where supported.
- Expanded bilingual device compatibility information.

## v1.3 Beta 1 (retained features)

- Native home-screen widget: used RAM, percentage, refresh and RAM management, plus battery level, temperature and used storage.
- Widget values are snapshots updated manually, on app entry and by Android approximately every 30 minutes. No persistent service or continuous polling.
- Optional one-tap background process cleanup on Android 13 and older, limited to explicitly saved, non-system apps. Configure the selection inside the app. In v1.3, without a saved selection the widget opened RAM management (changed in v1.5). On Android 14+, the button opens management instead. Closing processes may interrupt tasks or notifications; RAM changes do not prove improved performance.
- Interactive My device dashboard with six large summary cards. Tap CPU/GPU, RAM, storage, battery, display or system to see detailed readings; RAM, storage and battery detail screens also link to relevant maintenance actions.
- Spanish and English language selection retained, including widget text.

## v1.2 Beta 1 (retained features)

- Complete Spanish and English app interface, including confirmation dialogs. Follow the system language (Spanish or English fallback) or select a language manually; the preference is stored locally.
- My device dashboard: manufacturer/model, Android version, security patch, build, reported SoC when available, hardware identifier, available CPU cores, supported ABIs, readable CPU maximum frequencies, GPU renderer and OpenGL ES information, RAM, data partition, battery charge/temperature/voltage/current and reported cycles (Android 14+), active display resolution, refresh rate and logical density.
- Hardware readings are snapshots, not live monitoring. Restricted or unavailable data is labeled as such. Older Android versions may provide only a hardware identifier rather than the commercial SoC name. No additional permissions for hardware diagnostics.

## v1.1 Beta 1 (retained features)

- Select individual non-system apps and request background-process termination on Android 6–13, with before/after available RAM measurements. Android may ignore requests or restart processes. The observed difference does not prove a performance improvement.
- Find APK installers, possible .tmp/.temp files or files of at least 5 MB in a selected folder. Preview and select files individually, then confirm bulk deletion. Nothing is selected by default.
- Optional local usage access to measure cache per visible application on Android 8+ and open settings to clear it manually. Android 6–7 offers manual settings instead of cache-size measurements.
- Clear the optimizer's own cache and report the result.
- Automatic model identification, adaptive recommendations, Performance/Balanced/Battery Life profiles, light and dark themes.
- RAM, storage, battery level and temperature diagnostics.
- No root, ads, network permission, third-party runtime libraries or background services.

## Compatibility / Compatibilidad

Minimum Android 7.0 (API 24); target API 35. Intended for Galaxy J2 Prime, J2 Core, A02, A11 and other compatible devices. Physical device testing is pending.

Android 14+ restricts background-process termination to the caller's own app; manual settings are offered instead. Android 11+ may limit the app list and accessible folders. The app cannot directly clear other apps' caches or change CPU settings. Closing processes can interrupt tasks or notifications. APK installers and temporary files may be useful; review them before deleting. The app supports Spanish and English. Optional usage access is used locally only.

## Download / Descargar

Download the APK directly from [Releases](https://github.com/d3elusionn/Galaxy-Optimizer/releases). Beta APKs use a debug signing key; if Android reports a signature conflict, uninstall the previous beta before installing this one (local preferences may be lost).

[GitHub Actions](https://github.com/d3elusionn/Galaxy-Optimizer/actions) builds the APK and runs Android Lint. J2 Core Optimizer remains a separate experimental project.
