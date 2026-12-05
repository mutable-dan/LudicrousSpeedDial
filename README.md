# Ludicrous Speed Dial (lsd)

Big round photo tiles for your favorite (starred) contacts. Tap a tile to call.

<img src="docs/mockup-main-3-columns.png" alt="Main screen mockup: 3 tiles per row" width="300">

*Mockup of the main screen with 3 tiles per row.*

## Why this exists
The Google Phone app used to have a nice favorites screen: a large grid of contacts, one tap to call
the people you actually call. Then Google "redesigned" it. Favorites got crammed into a single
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
- 2 to 8 tiles per row (3 by default), set with − / + in Settings.
- Name text size from 80% to 150% (Settings), for the names under the tiles.
- Screen stays on while the app is open.
- Calls always go through your current default phone app, even with several dialer apps installed.
- If you deny the "make phone calls" permission, tapping opens the dialer with the number filled in instead.
- For a contact with several numbers, the number marked as default in Contacts is used (otherwise the first one).

## Build and install
1. Install Android Studio (free): https://developer.android.com/studio
2. Unzip this folder and choose **File > Open** in Android Studio, then pick the `lsd` folder.
   Let it finish "Gradle sync" (it downloads what it needs the first time).
3. On your phone: Settings > About phone > tap **Build number** 7 times to turn on Developer options,
   then Settings > System > Developer options > turn on **USB debugging**.
4. Connect the phone by USB, pick it in the device list at the top of Android Studio, and press the green Run button.
5. The first time it opens, allow **Contacts** and **Phone** access.

To build an installable file instead: **Build > Build App Bundle(s) / APK(s) > Build APK(s)**.
The file is `app/build/outputs/apk/debug/lsd-debug.apk`.

See [docs/PROJECT.md](docs/PROJECT.md) for how the app is put together.
