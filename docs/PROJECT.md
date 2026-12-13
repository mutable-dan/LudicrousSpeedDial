# Ludicrous Speed Dial (lsd) — Project Knowledge

## What it is
An Android app for calling people while driving. It shows the phone's **starred (favorite) contacts**
as round photo tiles in a grid. Tapping a tile places a call, optionally after a full-screen
**YES / NO** confirmation that guards against mis-dials.

- App name (launcher label): **Ludicrous Speed Dial**
- Build output / short name: **lsd** (`lsd-debug.apk`, `lsd-release.apk`)
- Package / application ID: `com.mutable_dan.lsd`
- The name is a Spaceballs reference. It's fine for personal use; pick a non-franchise name before
  publishing on the Play Store.

## Features
| Feature | Details |
|---|---|
| Favorites grid | Only contacts with `STARRED = 1` in Contacts. Round photo if available, otherwise the first initial on a muted colored circle; name below. |
| Reorder | Pencil icon in the top bar → edit mode (gray rings) → long-press and drag a tile (yellow ring) → DONE. Order is saved. |
| Ask before calling | On by default. Full-screen dialog with red NO / green YES buttons that fill the space below the name and number, with a 32dp gap. The photo is hidden in landscape. Toggle in Settings > Display. |
| Tiles per row | 2–8 (default 3), −/+ stepper in Settings > Display. Text and initial sizes scale with the count (`tileStyle`); names drop to one line at 6+. |
| Name text size | 70–150% in 10% steps (default 100%), −/+ stepper in Settings > Display. Scales only the contact names under the tiles, on top of the per-column size; initials, top bar, Settings and the YES/NO screen are unaffected. Stacks with Android's system font size. |
| Keep screen on | Setting (Display page), off by default. While on, `View.keepScreenOn` keeps the screen awake while the app is visible; off lets the phone sleep on its normal timeout. |
| Fast start / auto refresh | Cold start shows a saved copy of the grid instantly, then checks Contacts in the background. Every return to the foreground runs a cheap change check and reloads only if favorites changed. |
| Empty state | No starred contacts → "No favorites yet" with an **Open Contacts** button. Settings > Display also has "Choose favorites in Contacts". |
| Settings | Gear in the top bar → full-screen Settings list (Telegram-style rows: colored icon, title, subtitle, `>`): **Display** (tiles per row, name text size, ask before calling, keep screen on, choose favorites), **Privacy and security** (the README's privacy points, what each permission is for, **Open app permissions** button), **About** (icon, name, version, build details, GitHub link, License card: GPL-3.0-or-later, copyright, no-warranty and where-to-find-it lines, plain text so forks keep the GPL's "Appropriate Legal Notices"). The back arrow and the system Back gesture go page → list → favorites. |
| No number | Contacts without a phone number show a gray name; tapping shows a toast instead of calling. |
| Placing calls | `TelecomManager.placeCall` if `CALL_PHONE` is granted, otherwise `ACTION_DIAL` sent to the default phone app (opens its dialer with the number filled in). |
| Open dialer | Button on the left of the top bar (hidden in edit mode). Sends a plain `ACTION_DIAL` to the default phone app (empty number pad); no permission needed. |
| Look | Dark blue-gray background, rounded "pill" top bar (Open dialer button, pencil, gear), light-blue accent. |

## Tech stack
- Kotlin 2.1.0, Jetpack Compose (BOM 2024.12.01), Material 3, dark theme (colors are constants at the top of `MainActivity.kt`;
  the window theme `Theme.Lsd` in `res/values/themes.xml` repeats the background color, keep the two in step)
- Android Gradle Plugin 8.7.3, Gradle 8.11.1, Java 17
- `compileSdk` / `targetSdk` 35, `minSdk` 26 (Android 8.0)
- No third-party libraries (no Coil, no reorder library); photos are decoded with `BitmapFactory`.
- Build-only tooling: Android Lint (built into AGP) and ktlint 1.5.0 via the `org.jlleitschuh.gradle.ktlint` 12.1.2 Gradle plugin.

## Source layout
```
LudicrousSpeedDial/
├── settings.gradle.kts          rootProject.name = "lsd"
├── build.gradle.kts             plugin versions
├── gradle.properties            JVM args, AndroidX, non-transitive R class
├── gradle/wrapper/gradle-wrapper.properties   Gradle 8.11.1
├── LICENSE                      GPL-3.0 text (GitHub template); project is GPL-3.0-or-later
├── .editorconfig                ktlint style (android_studio, 120 cols, @Composable names allowed, trailing commas, package-name rule off)
├── .gitignore                   build output, caches, local.properties, signing keys, personal Claude files
├── .claude/skills/sync-docs/SKILL.md   the /sync-docs docs check
├── .github/workflows/build.yml     test build on pull requests (or by hand): lint, build, release + debug APKs as run artifacts
├── .github/workflows/release.yml   manual GitHub Actions release: lint, build release APK, publish it
├── app/build.gradle.kts         SDK levels, dependencies, archivesName = "lsd", version from -P properties, shared signing, R8 for release
├── app/proguard-rules.pro       R8 rules for release (none needed so far)
├── app/debug.keystore           shared, non-secret debug signing key (committed on purpose)
├── app/src/main/AndroidManifest.xml   permissions, label, theme, launcher activity
├── app/src/main/res/values/themes.xml   Theme.Lsd: window, status and nav bar in the app's background color
├── app/src/main/res/mipmap-anydpi-v26/ic_launcher.xml   adaptive launcher icon
├── app/src/main/res/drawable/ic_launcher_background.xml   starfield
├── app/src/main/res/drawable/ic_launcher_foreground.xml   glossy ball + speed streaks + phone handset
├── app/src/main/java/com/mutable_dan/lsd/
│   ├── Contacts.kt              FavoriteContact model, ContactsRepository (load, fingerprint, repairOrder), tilePhotoPx, applySavedOrder, Prefs
│   ├── FavoritesCache.kt        saved copy of the last loaded favorites for instant cold starts
│   ├── MainActivity.kt          main UI: permissions, top bar, grid, drag-reorder, confirm dialog, placeCall, openDialer, openAppSettings
│   ├── Settings.kt              settings screens: list, Display, Privacy and security, About; StepperRow, SwitchRow
│   └── StartupLog.kt            timing of startup and loading steps, to Logcat (tag `lsd`)
├── docs/PROJECT.md              this file
└── docs/mockup-main-3-columns.png   main-screen mockup shown in the README
```

## How it works

### Loading favorites (`ContactsRepository.loadFavorites`)
1. Query `ContactsContract.Contacts` with `STARRED = 1` for `_ID`, `LOOKUP_KEY`, display name, `HAS_PHONE_NUMBER`.
2. Pick every contact's number in **one** `CommonDataKinds.Phone` query (`CONTACT_ID IN (…)`), sorted by
   `CONTACT_ID, IS_SUPER_PRIMARY DESC, IS_PRIMARY DESC, _ID`; the first row per contact wins. That means the number
   marked "default" in Contacts wins, otherwise primary, otherwise the first one added.
3. Load the high-res photo with `Contacts.openContactPhotoInputStream`, decoded with the largest power-of-two
   `inSampleSize` that keeps the short side ≥ the tile width (`tilePhotoPx` = screen width ÷ tiles per row). Never
   smaller than the tile, so no visible quality loss, but far fewer pixels than a full-size decode.
4. Runs on `Dispatchers.IO`, triggered from `LifecycleResumeEffect` and when the needed photo size changes.

### When it reloads (`FavoritesScreen`)
- **Fingerprint:** `ContactsRepository.fingerprint` is one cheap query of the starred contacts' `_ID`s and
  `CONTACT_LAST_UPDATED_TIMESTAMP` (count, id hash, newest timestamp). Starring, unstarring, or editing a name,
  number or photo changes it.
- On every resume the fingerprint is compared with the one the grid was loaded for. Same fingerprint and photos big
  enough → no reload. Otherwise a full load runs while the current grid stays on screen.
- Photos are reloaded when `tilePhotoPx` grows (fewer tiles per row, or rotating to landscape); until then the smaller
  photos are shown slightly soft.
- **Cold start** (Android closed the app in the background, or after rotation): `FavoritesCache.read` starts as soon
  as the screen is first composed (its own `LaunchedEffect`, not waiting for the first resume) and shows the saved
  copy at once. The fingerprint check waits for that read (`CompletableDeferred`), then decides whether to reload.
  The spinner only shows on the very first run or after the cache was cleared.
- **Timing log:** `StartupLog.step` writes each step to Logcat under the tag `lsd` (release builds too): `activity
  created`, `saved copy`, `fingerprint`, `full load`, `save copy`, each with how long it took and the process age
  (on a cold start, time since the icon was tapped). Filter Logcat by `tag:lsd` to see where startup time goes.

### Saved copy (`FavoritesCache`)
- `cacheDir/favorites/`: `index.json` (fingerprint, photo size, and each contact's id, key, name, number, photo file) plus
  `p<N>.jpg` photos at tile size (JPEG 90). Written after every full load to `favorites.tmp/`, then swapped in, so a
  half-written copy is never read. Unreadable or missing → normal load.
- Why the cache folder: private to the app, **excluded from Android's cloud backup**, deleted with the app's data, and
  the system may clear it when storage runs low (that only costs one slower start). The Privacy page and README say so.
- Order isn't stored here: `applySavedOrder` with the `order` pref is applied after reading, as after a load.

### Saved order
- Stored in SharedPreferences file `lsd`, key `order`: newline-separated **lookup keys**.
- `applySavedOrder` sorts by saved position; contacts not in the list (newly starred) go at the end, alphabetically.
- Lookup keys can change on their own (a sync, linking/unlinking contacts, another app's account adding a copy).
  After every full load, `ContactsRepository.repairOrder` takes saved keys that match no current favorite, resolves
  each with `Contacts.lookupContact` (which handles old keys), matches the result by contact `_ID`, and saves the
  order with the new keys. Unresolvable keys (unstarred/deleted) are kept as before. Without this, a contact whose
  key changed would jump to the end of the grid.
- Saved on every drag end. Unstarred contacts drop out of the list the next time it's saved.

### Drag-to-reorder (`FavoritesGrid`)
- Hand-rolled on `LazyVerticalGrid` with `detectDragGesturesAfterLongPress`, active only in edit mode.
- The dragged tile is drawn with `graphicsLayer` translation + `zIndex`; others use `animateItem()`.
- When the finger's tile center is over another tile, the list is swapped and `dragOffset` is adjusted
  by the difference in slot positions so the tile stays under the finger.
- `requestScrollToItem` keeps the grid from jumping when the first visible item moves.
- **Gotcha:** grid padding is applied with `Modifier.padding`, not `contentPadding`, so touch coordinates
  and `visibleItemsInfo` offsets use the same origin. Don't switch to `contentPadding` without adjusting the hit test.
- Not implemented: auto-scroll while dragging near the edge (only matters with more favorites than fit on screen).

### Settings (`Prefs`)
| Key | Type | Default |
|---|---|---|
| `order` | String (newline-separated lookup keys) | empty |
| `ask_before_call` | Boolean | true |
| `keep_screen_on` | Boolean | false |
| `columns` | Int, clamped to 2–8 (`MIN_COLUMNS`/`MAX_COLUMNS`); older saved 1 → 2 | 3 (`DEFAULT_COLUMNS`) |
| `text_size` | Int percent, clamped to 70–150 (`MIN_TEXT_SIZE`/`MAX_TEXT_SIZE`) | 100 (`DEFAULT_TEXT_SIZE`) |

### Settings screens (`Settings.kt`)
- No navigation library. `FavoritesScreen` holds `settingsPage: SettingsPage?` (`List`, `Display`, `Privacy`, `About`;
  null = favorites) in `rememberSaveable`, so the open page survives rotation. When it's set, `SettingsScreen` is shown
  instead of the favorites `Scaffold`; the favorites state stays in `FavoritesScreen`, so going back doesn't reload it.
- `BackHandler` makes the system Back gesture do the same as the `←` in the top bar: page → list → favorites.
- Setting changes are saved to `Prefs` right away, as before.
- The privacy text is written out in `PrivacyPage`: keep it in step with the README's Privacy section and the manifest.
- About reads `BuildConfig`: `VERSION_NAME`, `VERSION_CODE`, `BUILD_TYPE`, `APPLICATION_ID`, plus two custom fields set in
  `app/build.gradle.kts`: `GIT_COMMIT` (`git describe --always --dirty`, so a commit hash or nearest tag, `-dirty` with
  uncommitted changes, `unknown` without git) and `BUILD_DATE` (UTC date, day precision so `BuildConfig` isn't
  regenerated on every build). The app icon is drawn from the two adaptive-icon layer drawables, because
  `painterResource` can't load the adaptive `mipmap/ic_launcher`.
- The GitHub link opens the browser with `ACTION_VIEW`; this needs no internet permission.

### Placing calls and opening the dialer (`placeCall`, `openDialer`)
- With `CALL_PHONE`: `TelecomManager.placeCall(tel:…)`. Telecom always uses the **current default phone app**.
- Without it, or if `placeCall` throws: `ACTION_DIAL` with `setPackage(telecom.defaultDialerPackage)`, then a plain
  `ACTION_DIAL` if that fails (`startDialIntent`); a toast if nothing starts. `openDialer` uses the same path with
  no number (empty number pad).
- **Why not `ACTION_CALL`:** with several dialer apps installed, sending a plain `ACTION_CALL`/`ACTION_DIAL` and letting
  Android pick an app opened an app info page after the default phone app was switched (third-party → Google Phone).
  Reproduced with 3 dialer apps on Android 14: worked with the third-party dialer as default, failed after
  reinstalling with Google Phone as default. The `placeCall` fix was confirmed on the device, both with and
  without the YES/NO confirmation.

### Permissions
- `READ_CONTACTS` — required; without it the app shows a permission screen with "Allow access" and "Open app settings".
  Both permissions are requested together on first launch.
- `CALL_PHONE` — optional; without it calls go through the dialer (one extra tap).
- `android.hardware.telephony` declared `required=false` so it installs on tablets too.
- **No `INTERNET` permission**, and no analytics or ad libraries. This is what backs the README's
  "collects no data" statement: keep it that way, or update the README's Privacy section.

## Building
- Open the repository folder in Android Studio and Run, or **Build > Build APK(s)** →
  `app/build/outputs/apk/debug/lsd-debug.apk`. For a release build, pick `release` in the **Build Variants**
  panel first → `app/build/outputs/apk/release/lsd-release.apk`. The README covers installing the APK
  (copy to the phone via Telegram or USB file transfer, or `adb install`).
- The Gradle wrapper JAR is not checked in; Android Studio uses `gradle/wrapper/gradle-wrapper.properties`.
  To build from the command line, run `gradle wrapper` once to generate `gradlew`.
- Linting (Gradle tool window or command line):
  - `lint` — Android Lint; build fails on errors. Report: `app/build/reports/lint-results-debug.html`.
  - `ktlintCheck` — Kotlin style check; `ktlintFormat` auto-fixes what it can.
- `buildFeatures.buildConfig = true` for the About screen's `BuildConfig` fields (see Settings screens).
- Version: `versionName` / `versionCode` come from the Gradle properties `appVersionName` / `appVersionCode`
  (`-P…` on the command line). Local builds without them are `1.0` / `1`.
- **Build types.** `release` has R8 on (`isMinifyEnabled`, `isShrinkResources`, rules in `app/proguard-rules.pro`,
  empty because nothing uses reflection) and is signed with the same shared key as debug. It starts noticeably
  faster: R8 optimizes the code, and Android precompiles Compose's bundled baseline profiles at install, which it
  skips for debuggable apps. GitHub releases ship the release build; debug is for debugging in Android Studio.
  The two install over each other (same key), keeping settings.
- First built and tested on 2026-12-04: Android Studio on Linux, Android 14 phone (API 34).

### Signing
- Debug and release builds (local and GitHub) sign with `app/debug.keystore`, set in `signingConfigs.debug` in
  `app/build.gradle.kts` (release uses it through `signingConfig = signingConfigs.getByName("debug")`). It is committed on purpose; `.gitignore` blocks `*.keystore` / `*.jks` except this file.
- Alias `androiddebugkey`, store and key password `android` (Android's debug defaults), PKCS12, RSA 2048,
  valid 10000 days. Created 2026-12-05 with `keytool`. SHA-256:
  `AB:CA:DD:1A:4E:2F:3D:2A:A3:6B:FC:40:D6:76:BF:CF:B9:86:EB:39:B0:D4:6B:FE:C8:5E:49:B4:37:64:8B:7D`
- **Why:** each machine (and each GitHub Actions run) otherwise generates its own debug key, and Android won't
  install an APK over one signed with a different key. One shared key makes every build an update.
- **Not a secret:** anyone can sign an APK that installs as an update to this app (and gets its Contacts/Phone
  permissions). Fine for personal use; the README says so. Before wider distribution or the Play Store, switch
  to a private release key stored as a GitHub secret. Changing keys means one uninstall for everyone.
- **Don't regenerate it:** a new key breaks updates for every existing install.
- Builds signed before this (with `~/.android/debug.keystore`) must be uninstalled once.

### Test builds (GitHub Actions)
- `.github/workflows/build.yml` runs on every pull request into `main`, and by hand from **Actions > Build > Run
  workflow** (choose a branch). It runs `gradle ktlintCheck lint assembleRelease assembleDebug`, so a broken PR shows a failed check
  before it's merged. No tag, no release.
- Both APKs are attached to the run as the `lsd-release` (install this one) and `lsd-debug` artifacts (kept 14
  days; downloading needs a GitHub login).
  On failure the ktlint and Android Lint reports are attached instead.
- **Why a separate workflow:** GitHub only offers "Run workflow" for workflows already on the default branch, so a
  manual-only workflow can't test a change to the build itself before it's merged. The `pull_request` trigger runs the
  workflow file from the PR branch.
- Same JDK and Gradle setup as the release workflow: keep the two in step.
- Action versions (both workflows): `actions/checkout@v7`, `actions/setup-java@v6`, `actions/upload-artifact@v7`,
  `gradle/actions/setup-gradle@v5`. **Stay on setup-gradle v5:** v6 moved its caching into a closed-source
  component under Gradle's Terms of Use (decided 2026-12-05). v5 is the last fully MIT-licensed version.

### Releases (GitHub Actions)
- `.github/workflows/release.yml`, manual only: **Actions > Release > Run workflow**, enter a version like `1.1`.
  Nothing runs on push.
- Steps: check the version format and that tag `v<version>` doesn't exist → `gradle ktlintCheck lint` (failure
  stops the release and uploads the ktlint and Android Lint reports as a run artifact) → `gradle assembleRelease` with
  `-PappVersionName=<version> -PappVersionCode=<run number>` → `gh release create v<version>` with
  `lsd-<version>.apk` attached and auto-generated notes. Anyone can download release files, no login needed.
- `versionCode` is the workflow run number, so it always goes up (needed for one release to update another).
- Installs Gradle 8.11.1 with `gradle/actions/setup-gradle` because `gradlew` isn't checked in. Keep it in step
  with `gradle-wrapper.properties`. JDK 17 (Temurin); the runner's preinstalled Android SDK is used.
- **Release build, signed with the shared project key** (see Signing below), so releases and local builds install
  over each other.

### Build setup gotchas
- **Gradle JDK must be 17–23.** Gradle 8.11.1 can't run on JDK 25, and recent Android Studio releases bundle
  JDK 25 (JetBrains Runtime). Set **Settings > Build, Execution, Deployment > Build Tools > Gradle > Gradle JDK**
  to JDK 17 or 21 (use **Download JDK…** if none is installed). The choice is stored per machine in
  `.gradle/config.properties`, not in the repo. Upgrading to Gradle 9.1+ (with matching AGP/Kotlin) is the
  alternative.
- **`Could not determine the dependencies of task ':app:compileDebugJavaWithJavac'. > Cannot query the value of
  this provider because it has no value available`** means the SDK platform for `compileSdk` (API 35) is
  incomplete: `~/Android/Sdk/platforms/android-35/android.jar` is missing. **Clean Project** doesn't help.
  A half-downloaded platform also doesn't show as installed in SDK Manager. Delete the folder and install
  **Android 15.0 – API 35** in **Tools > SDK Manager > SDK Platforms**.
- Only the `compileSdk` platform (API 35) is needed to build. Your phone's Android version doesn't matter as long
  as it is at least `minSdk` (26). Emulator system images and the emulator are only needed for virtual devices.

## Design decisions
- **Phone screen, not Android Auto.** Android Auto only allows approved app categories (media,
  messaging, navigation…), so a custom contact grid can't run on the car display. Use a dash mount.
- **Starred contacts as the source of truth.** Favorites are managed in the stock Contacts app; the app
  only stores the order.
- **Edit mode for reordering.** Long-press drag is only active in edit mode, so a bump in the road can't
  rearrange tiles, and tiles aren't tappable while editing.
- **Confirmation on by default** to prevent mis-dials while driving.
- **GPL-3.0-or-later license** (added 2026-12-05; `LICENSE` is GitHub's GPL-3.0 template, unedited; the
  "or later" choice and the `Copyright (C) 2026 mutable-dan` line are in the README). Copyleft: anyone who
  distributes the app, modified or not, must give the people they distribute it to the matching source under
  GPL-3.0-or-later.

## Ideas / backlog
- Auto-dismiss the YES/NO screen after ~10 seconds.
- Pick which number to call for contacts with several numbers.
- Auto-scroll during drag for long lists.
- Theme the in-app text (e.g. confirm screen "Prepare for ludicrous speed — call Mom?").
