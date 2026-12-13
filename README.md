# Ludicrous Speed Dial (lsd)

Big round photo tiles for your favorite (starred) contacts. Tap a tile to call.

<img src="docs/mockup-main-3-columns.png" alt="Main screen mockup: 3 tiles per row" width="300">

*Mockup of the main screen with 3 tiles per row.*

## Why this exists
The Google Phone app used to have a nice favorites screen: a large grid of contacts, one tap to call
starred contacts (favorites). Then Google "redesigned" it. Favorites got crammed into a single
row, and you had to scroll horizontally to find a contact. Most of the screen went to call
history that rarely needs to be looked at. The thing people use most got the least space, and the thing they
use least got the most.

I tried third-party dialers. While some were good, they did not handle caller ID or STIR/SHAKEN, and had problems putting calls on hold, switching between calls, and merging them.
This app brings the grid back: your favorites, big, on one screen, with nothing else in the way, and it places calls through your default phone app.

## Features
- Shows only contacts you've **starred** in your phone's Contacts app, with their photo (or their initial on a colored circle).
- **Reorder:** tap the pencil icon, then hold a tile and drag it to a new spot. Tap DONE. The order is saved.
- **Open dialer** button at the top opens your phone app's number pad, for calling someone who isn't a favorite.
- **Ask before calling** (on by default): full-screen confirmation with huge red NO / green YES buttons.
- 2 to 8 tiles per row (3 by default), set with − / + in Settings > Display.
- Name text size from 70% to 150% (Settings > Display), for the names under the tiles.
- **Settings** (gear icon) has three pages: **Display**, **Privacy and security**, and **About** (version,
  build details, a link to this repository and the license).
- Opens instantly, even after Android has closed it in the background.
- **Keep screen on** (on by default, Settings > Display): the screen stays on while the app is open. Turn it off to let the phone sleep as usual.
- Calls always go through your current default phone app, even with several dialer apps installed.
- If you deny the "make phone calls" permission, tapping opens the dialer with the number filled in instead.
- For a contact with several numbers, the number marked as default in Contacts is used (otherwise the first one).
- No favorites yet? The app shows an **Open Contacts** button so you can star some. Settings has the same shortcut.
- Contacts without a phone number are shown with a gray name; tapping one just says so.

## Privacy
This app collects no data. It has no internet permission, no ads, no analytics and no tracking.
Your contacts are read on your phone only to show the tiles, and nothing leaves the device. So the grid opens
instantly, a copy of your favorites (names, numbers, small photos) is kept in the app's private cache; it isn't
included in backups and is deleted with the app's data.

## Build
1. Install Android Studio (free): https://developer.android.com/studio
2. Get the code: clone this repository, or on GitHub choose **Code > Download ZIP** and unzip it.
   In Android Studio choose **File > Open** and pick the `LudicrousSpeedDial` folder.
   Let it finish "Gradle sync" (it downloads what it needs the first time).
3. Build the installable file: **Build > Build App Bundle(s) / APK(s) > Build APK(s)**.
   The file is `app/build/outputs/apk/debug/lsd-debug.apk`.
   For the faster-starting release build, first pick `release` in the **Build Variants** panel
   (View > Tool Windows > Build Variants); the file is then `app/build/outputs/apk/release/lsd-release.apk`.

## Install
Get the APK one of two ways:
- **Download it:** the latest `lsd-<version>.apk` is on the
  [Releases page](https://github.com/mutable-dan/LudicrousSpeedDial/releases/latest). No building needed.
- **Build it yourself:** see [Build](#build) above.

Then install it one of the two ways below. The first time the app opens, allow **Contacts** and **Phone** access.

New versions install over the old one and keep your tile order and Settings, whether you downloaded them or
built them yourself. If the phone says the app can't be installed or "conflicts with an existing package", the
installed copy was signed with a different key (a build from before December 2026, or someone else's).
Uninstall it first; this resets the tile order and Settings.

**About the signing key:** every build, debug or release, including the downloads, is signed with
`app/debug.keystore`, which is checked into this repository on purpose. It is **not a secret** (its password
is `android`), so anyone could sign an APK that your phone would accept as an update to this app.
Only install APKs from this repository's Releases page or your own build.

### The easy way: copy the APK to your phone
1. Get the APK into the phone's **Download** folder, any of these works:
   - **Download it on the phone.** Open the Releases page in the phone's browser and tap the `.apk` file.
   - **With a messaging app.** Send the file to yourself with any app that can send files. I use Telegram:
     send it to **Saved Messages** from Telegram on your computer. Then on the phone, save it to the
     phone's storage (in Telegram: tap the file's **⋮** menu > **Save to Downloads**).
   - **With a USB cable.** Connect the phone to the computer with a USB data cable (some cables only charge).
     On the phone, tap the USB notification and choose **File transfer**. The phone's storage shows up on
     the computer as a drive. Copy the APK into its **Download** folder.
2. Open your file manager app (for example **Files**), go to **Downloads**, and tap the APK.
3. Android asks you to allow installing apps from the file manager.
   Turn on **Allow from this source**, go back, and tap **Install**.
4. If Google Play Protect warns about an unknown app, tap **More details > Install anyway**.

### The hard way: USB and ADB
1. On your phone: Settings > About phone > tap **Build number** 7 times to turn on Developer options,
   then Settings > System > Developer options > turn on **USB debugging**.
2. Connect the phone by USB and accept the "Allow USB debugging?" prompt on the phone.
3. Either pick the phone in the device list at the top of Android Studio and press the green Run button,
   or install an APK from a terminal (your own build, or a downloaded `lsd-<version>.apk`):
   ```
   adb install -r app/build/outputs/apk/debug/lsd-debug.apk
   ```
   (`adb` comes with Android Studio, in the Android SDK's `platform-tools` folder.)

See [docs/PROJECT.md](docs/PROJECT.md) for how the app is put together.

## License
Copyright (C) 2026 mutable-dan

Licensed under the [GNU General Public License](LICENSE), version 3 or (at your option) any later version
(`GPL-3.0-or-later`).
