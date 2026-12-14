# a11yTV Launcher

An accessible home screen (launcher) for Google TV, built for the Google TV Streamer.
Big, chunky tiles, high-contrast colour themes, text-only or text-and-image tiles,
and focus states you can see from across the room.

## What's in this scaffold

### First-time setup
The first time a11yTV opens, a walkthrough runs, one step per screen:

1. **Welcome** (with *Skip setup* to keep the defaults)
2. **Colour theme**
3. **Text size**
4. **Layout**: position, and columns/rows for Top/Bottom, with a small preview sketch
5. **App tiles**: text/images, and image size where it applies
6. **App actions**: turn on the accessibility service (Force stop, Clear cache/data)
7. **Notifications**: Notification access, plus the ADB fallback
8. **Home screen**: whether a11yTV is the Home app, a button to the TV's Home setting if it has one, and the ADB command if not
9. **Done**, with a few reminders

Choices apply straight away, so the walkthrough itself changes colour and size as you go.
The permission steps show live On/Off status, re-checked when you come back from the
TV's settings, and offer *Skip for now*. Back on the remote goes to the previous step.
Each step announces itself to TalkBack as a pane ("Step 3 of 7: Text size"), and focus
starts on the current choice or the step's main button. All the reading on a step comes
before its last button, since a TV can only scroll as far as the last thing you can focus.

**Run setup again** is at the bottom of a11yTV settings.

### Home screen
- **Clock and sections position**: Left, Right, Top or Bottom.
  - *Left/Right*: the apps are a vertical list on the other side.
  - *Top/Bottom*: the apps get the full width. Next to the clock is one slim row of icon
    buttons, each opening its own menu: **bell** (notifications, with the count shown),
    **gear** (TV settings, a11yTV settings), **Wi-Fi** (status and network settings) and
    **lock** (VPN status and VPN settings). The Wi-Fi and lock icons change with the state.
    Each button's spoken name includes its state ("Notifications, 3", "VPN off").
    Arrange apps in:
    - **Columns** (1-4): a grid that scrolls down. Capped by what fits at the text size
      (at the full 864dp width: 4 at Small to Large, 3 at Larger, 2 at Largest; images only
      fits 4). Settings says when the cap kicks in.
    - **Rows** (1-4): **1** is a sideways carousel per group. **2-4**: tiles are sized so
      that many rows fill the app area, and apps wrap onto the next row instead of going
      off screen; scroll down for more. Group names take some height, so with names shown
      it's about that many rows.
  - In grids, Move mode's Left/Right move an app one place and Up/Down move it a row.
- **Images only** tiles fit the image, with no empty space beside it.
- **Groups**: apps are listed group by group. Each group's name can be shown or hidden.
  New apps land in the default group ("Apps" until you rename it).
- **Collapsible groups**: press OK on a group's name to close or open it. A closed group
  shows how many apps it has ("Favourites · 3 apps"). Each group has a **Start collapsed**
  setting; pressing Home on the remote puts every group back to its default. Groups
  with their name hidden can't collapse.
- **Under the time and date**, on the clock's side, three sections that open and close.
  All start closed, and close again when you press Home:
  - **Notifications (n)**: the newest few, then "All notifications (n)". OK opens one;
    hold OK for Open / Dismiss.
  - **Settings**: **TV settings** (the Google TV Settings app) and **a11yTV settings**.
  - **Internet**: Wi-Fi/Ethernet and VPN status. While closed, its heading shows a short
    summary ("Wi-Fi connected, VPN on").
- **Time and date** can each be shown or hidden.

### Long-press OK on an app
Opens a menu with any of these, in any order (set under **Long-press menu** in a11yTV settings):

| Option | What it does |
|---|---|
| Open | Launches the app |
| Rename | Changes the name a11yTV shows. You can switch back to the original name from the same dialog |
| Move | Move mode: Up/Down (or Left/Right in rows) moves the app within its group, OK or Back drops it |
| Move to group | Pick a group, or create a new one on the spot |
| App info | The system App info screen |
| Force stop | Stops the app (see *App actions* below) |
| Clear cache | Clears the app's cache (see *App actions*) |
| Clear data | Clears everything the app has saved. a11yTV asks you to confirm first, with focus starting on Cancel |
| Notifications | The app's notification settings (falls back to App info if the TV has no such screen) |
| Uninstall | The system uninstall prompt. Hidden for built-in apps, which can't be removed |

### App actions (Force stop, Clear cache, Clear data)
Android only lets system apps do these directly. a11yTV includes an accessibility service,
**a11yTV app actions**, that does them on the App info screen for you: it opens App info,
presses the button, presses OK on the confirmation, then goes Home. A toast (which TalkBack
reads) says what happened, for example "Stopped Movies." or "Movies isn't running, so there
was nothing to stop."

- The service only acts right after you choose one of these options, only in the Settings app
  that shows App info, and it gives up after 12 seconds. With nothing pending it does nothing.
- It reads the button names from the TV's Settings app, so it works in other languages,
  with English names as a fallback.
- If it can't find the button (say, after a Google TV update renames it), it leaves you on
  App info and says so, and you can finish by hand.
- If the service is off, these options still open App info, with a toast saying what to press.

Turn it on in **TV settings → System → Accessibility → a11yTV app actions**, or with the
**Open Accessibility settings** button in a11yTV settings. Over ADB (this *replaces* the list
of enabled services, so include TalkBack if you use it):

```
adb shell settings put secure enabled_accessibility_services com.shiftout.a11ytv/com.shiftout.a11ytv.automation.AppActionService
```

The Settings menu path can differ between Google TV versions.

### a11yTV settings
Each section is an open-and-close heading, and they all start closed every time settings
opens. Focus lands on the first heading, so one OK opens it. A closed heading shows a
one-line summary of its current state (for example "Clock on the right, apps in a list"
or "a11yTV app actions is off"), so you can often check a setting without opening anything.
Screen readers hear each heading as expanded or collapsed.

- Layout: Clock and sections position; for Top/Bottom, Arrange apps in (Columns/Rows) and the count; Show time, Show date
- Look: Colour theme, App tiles (Text only / Text and images / Images only),
  App image size (Small, Medium, Large, Extra large, Huge; shown only where it applies:
  lists, 1 column, or the 1-row carousel. Text-only tiles size from the text, and grids
  of 2+ columns or rows size tiles to fit), Text size (Small, Medium, Large, Larger, Largest)
- Groups: add, rename, show or hide each name, start collapsed, move up/down, delete (apps are kept)
- Long-press menu: turn each option on or off, and move it up or down
- App actions: shows whether a11yTV app actions is on, with a button to Accessibility settings
- Notifications: show or hide the area, whether Notification access is on, and a button to turn it on

### Notification access
a11yTV reads notifications with a notification listener, **a11yTV notifications**. Turn it on
with **Open Notification access** in a11yTV settings. Many Google TV builds hide the
Notification access screen; if the button says so, grant it over ADB instead:

```
adb shell cmd notification allow_listener com.shiftout.a11ytv/com.shiftout.a11ytv.notifications.NotificationService
```

Everything is saved with DataStore. Groups, custom names and the menu are stored as one
small JSON document, so they're easy to back up or migrate later.

## App icon and store images

The logo is concept 1, "Focus": a white app tile inside a11yTV's thick yellow focus ring,
on a TV stand. The name is set in Atkinson Hyperlegible, a typeface designed for low-vision
readers.

In the app (`app/src/main/res/`):

| File | What it's for |
|---|---|
| `mipmap-anydpi-v26/ic_launcher.xml` (+ `_round`) | Adaptive icon used on phones and tablets: black background, vector foreground, and a single-colour layer for Android 13+ themed icons |
| `drawable/ic_launcher_foreground.xml`, `drawable/ic_launcher_monochrome.xml` | The icon art, on the 108dp adaptive grid. Everything sits inside the 66dp safe zone, so no device's icon shape crops it |
| `drawable-xhdpi/`, `-xxhdpi/`, `-xxxhdpi/banner.png` | The Android TV launcher banner (320 x 180 dp), with the app name, at three densities |

For the Play Store listing (`store-assets/`):

| File | Play Console field |
|---|---|
| `play-store-icon-512.png` | App icon (512 x 512, 32-bit PNG; Play rounds the corners) |
| `play-store-feature-graphic-1024x500.png` | Feature graphic |
| `play-store-tv-banner-1280x720.png` | Android TV banner |

A TV app's listing also needs at least one TV screenshot (1920 x 1080), which is best taken
from the real app on the Streamer.

## Accessibility decisions

| Concern | How it's handled |
|---|---|
| Text contrast (1.4.3) | Every theme is 7:1 or better (AAA). The lowest is Calm blue at 13.1:1 |
| Focus visible (2.4.7) / non-text contrast (1.4.11) | A 6dp ring drawn *outside* the tile, on the background, with a 4dp gap. The ring is at least 8.9:1 against the background in every theme. The tile also inverts colours and grows slightly, so focus never depends on colour alone |
| Focus not obscured (2.4.11) | The ring's space is always reserved, so nothing shifts. The grid has padding so tiles at the edges aren't clipped |
| Use of colour (1.4.1) | Selected settings show a filled circle vs. an empty one, plus radio semantics |
| Name, role, value (4.1.2) | Tiles are merged into one node with role Button and the visible app name as the label. Settings options are RadioButtons with `selected` state, inside `selectableGroup` |
| Images | Banners are decorative (`contentDescription = null`). The label always carries the name |
| Truncation | Labels wrap to 3 lines on screen. TalkBack always gets the full name |
| Headings | Screen titles and settings group titles are marked as headings |
| Clock | Reads as one phrase ("8:34 AM, Monday, November 23"). It is deliberately not a live region, so TalkBack doesn't announce it every minute |
| Status panel | Only Settings is focusable, so nothing looks like a button unless it is one. Each status is a self-describing phrase ("Wi-Fi connected", "VPN off"), not just an icon or a colour. The panel is sized so it fits at the largest text size, because nothing there can scroll |
| Images only | The app's name becomes the tile's spoken label, so TalkBack still says "Movies". Apps with no banner show their name |
| Group headings | A heading and a button at once: TalkBack says the name, "Expanded" or "Collapsed, 3 apps", and offers Expand/Collapse. A closed group also shows its app count on screen |
| Sections under the clock | Same pattern as group headings: heading + button, "Expanded"/"Collapsed", Expand/Collapse actions. Internet's closed heading includes its status, so it's spoken too |
| Notifications | Each is one button (app, title, message). Long-press and TalkBack's actions offer Dismiss. New notifications are not announced, to keep TalkBack quiet while you watch |
| Long-press menu | TalkBack exposes long-press as an action labelled "App options", so it doesn't depend on holding a button |
| Reordering | Move mode is visible (arrow icon plus "Moving: 3 of 12. Press OK to drop.") and spoken (polite live region). TalkBack users also get "Move up" / "Move down" actions on every app, so reordering never depends on raw D-pad handling |
| Settings buttons | Repeated buttons have specific spoken names ("Move Favourites up", "Delete Kids"), so they make sense out of context |
| Dialogs | Separate windows, so focus is trapped inside and Back closes them. Each announces its title as a pane title, and focus starts on the first option (or the current group) |
| Status messages (4.1.3) | "Couldn't open X" and loading/empty states are polite live regions |
| Focus management | On arrival, focus goes to the tile you were last on (or the first app). Settings opens with focus on the current theme |
| Back | Back on Home does nothing (a launcher has nowhere to go). Back in Settings returns to Home |

If you add a theme, re-check the pairs listed at the top of `Palettes.kt`.

### Seasonal theme
**Seasonal** (in Colour theme) changes on its own by date, re-checked every minute so it
switches at midnight. Holidays win over seasons:

| When | Theme |
|---|---|
| December | Christmas |
| October | Halloween |
| February | Valentine's Day |
| March 14 to 17 | Saint Patrick's Day |
| Monday before Easter Sunday to Easter Monday (Western Easter, worked out each year) | Easter |
| Monday to Sunday around GAAD (third Thursday of May) | Global Accessibility Awareness Day |
| January / March to May / June to August / September and November | Winter / Spring / Summer / Autumn |

All ten pass the same checks as the fixed themes (text 7:1+, ring and outline 3:1+), and
focus never relies on hue, so red/green holiday colours still work for colour-blind
viewers. Seasons follow northern-hemisphere months. With Seasonal on, settings says which
theme is showing today; picking any fixed theme turns Seasonal off. The date rules are in
`data/Seasons.kt`.

## Build and run

1. Open the `a11yTV` folder in Android Studio (Ladybug or newer). It will sync
   using `gradle/wrapper/gradle-wrapper.properties`. If you want `./gradlew` on the
   command line, run `gradle wrapper` once to generate the scripts.
2. On the Streamer: **Settings → System → About**, then press OK on *Android TV OS build*
   7 times to turn on Developer options. Then turn on **Developer options → USB debugging**
   (or Wireless debugging).
3. Connect: `adb connect <streamer-ip>:5555` (or pair with Wireless debugging).
4. Run the `app` configuration from Android Studio.

a11yTV will show up in the TV's app list right away. Making it the actual Home
screen is a separate step, below.

> Dependency versions in `gradle/libs.versions.toml` are known-good but not the
> newest. Let Android Studio's upgrade assistant bump them.

## Making a11yTV the Home screen

Google TV doesn't offer a "default home app" picker, so pick one of these:

**Option A: set the home activity (try this first, and it's reversible)**

```
adb shell cmd package set-home-activity com.shiftout.a11ytv/.MainActivity
```

Some Google TV builds ignore this or reset it after an update.

**Option B: disable the stock launcher (most reliable)**

```
adb shell pm disable-user --user 0 com.google.android.apps.tv.launcherx
```

The Home button will then go to a11yTV. You lose Google TV home features (the
recommendations rows and the profile switcher). To undo:

```
adb shell pm enable com.google.android.apps.tv.launcherx
```

Google TV system updates can sometimes re-enable the stock launcher. If Home
suddenly goes back to Google TV, run the command again.

**Option C: Accessibility-service Home override (not built yet)**

This is how Play Store launchers like Projectivy do it without ADB. It's fragile
across Google TV updates and needs careful wording for the accessibility-permission
prompt. It's a good candidate for a later version.

## Troubleshooting

### The a11yTV app actions or Notification access switch turns itself back off
Android 13 and later block these for apps installed from an APK file (Send Files to TV, a
file manager, a browser download). Google TV shows no message about it; the switch just flips
back off. Fix it either way:

- Install with ADB instead: `adb install -r a11yTV-Launcher-debug.apk`. Apps installed over
  ADB or from the Play Store aren't restricted.
- Or allow it for the copy you already have, then turn the switch on again:

```
adb shell appops set com.shiftout.a11ytv ACCESS_RESTRICTED_SETTINGS allow
```

Or turn both on directly from ADB:

```
adb shell settings put secure enabled_accessibility_services com.shiftout.a11ytv/com.shiftout.a11ytv.automation.AppActionService
adb shell settings put secure accessibility_enabled 1
adb shell cmd notification allow_listener com.shiftout.a11ytv/com.shiftout.a11ytv.notifications.NotificationService
```

(The first command replaces any other accessibility services that are on. Check
`adb shell settings get secure enabled_accessibility_services` first and join them with `:`.)

### a11yTV closes straight away, or pressing Home does nothing
Google TV doesn't show crash messages. From 0.1.1, a11yTV shows its own "a11yTV Launcher
stopped" screen with the error details. Take a photo of it. You can also get the log over ADB:

```
adb logcat -b crash -d
```

If you disabled the Google TV home screen and a11yTV keeps crashing, turn Google TV's home
back on until it's fixed:

```
adb shell pm enable com.google.android.apps.tv.launcherx
```

## Next steps worth considering

- TalkBack pass on the real device (focus order, announcements, merged labels)
- Hide apps
- A "Huge text, 1 column" list mode for very low vision
- An Inputs tile for HDMI sources
- More status items (Bluetooth, storage, a "needs update" notice)
- Remote shortcut: long-press a tile for options
