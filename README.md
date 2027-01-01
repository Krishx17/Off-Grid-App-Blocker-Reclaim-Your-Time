# ⏳ Off-Grid App Blocker: Reclaim Your Time

**Give your most distracting apps one hour a day.** App Timer is a small Android app that tracks how long you use the apps you choose and covers them with a block screen once their daily time is up.

The app installs on your phone as **App Timer**. No account, no ads, no internet permission. Your usage data stays on your phone.

> **Project status:** early version. It builds and its time-counting tests pass, but blocking has not yet been confirmed to work on a real device.

## Features

- **Pick your apps** from a list of everything launchable on your phone
- **1 hour per app, per day**, resetting at midnight
- **Counts time already spent today**, including before you added the app
- **Full-screen "Time's up" cover** with a button to go home
- **No quick undo:** an app that has used up its hour can't be unticked until tomorrow
- **Status line** showing when the blocker last ran and which limited app it last saw

## Install

Requires Android 8.0 or later.

1. Download [`release/AppTimer.apk`](release/AppTimer.apk) and install it.
2. Open App Timer and turn on **Usage access**.
3. Turn on **Accessibility → App Timer blocker**.
4. Tick the apps you want to limit.

### Troubleshooting

| Problem | What to try |
|---|---|
| "App not installed" or blocked by Play Protect | Install from a computer with `adb install AppTimer.apk` |
| "Restricted setting" on Accessibility | Settings → Apps → App Timer → ⋮ → Allow restricted settings |
| Blocker stops after a while | Set battery use to **Unrestricted** and enable Autostart |
| Still not blocking after an update | Turn the Accessibility switch off and on again |

## Permissions

| Permission | Why it is needed |
|---|---|
| Usage access | To measure time spent in each app |
| Accessibility service | To run in the background, go home and draw the block screen. It does not read screen content |

## How it works

1. The accessibility service checks every 2 seconds, and shortly after a window changes.
2. Android's `UsageStatsManager` events are replayed from midnight to total each app's screen time.
3. If a selected app on screen has reached 60 minutes, an accessibility overlay covers it.

| File | Role |
|---|---|
| `MainActivity.java` | Permission buttons, status line and app list |
| `BlockerService.java` | Periodic check and block screen |
| `UsageCalculator.java` | Turns usage events into time per app (plain Java, tested) |
| `Usage.java` | Daily limit, saved selection and event queries |

## Build

Plain Java with no third-party libraries and no Gradle. On Ubuntu:

```sh
sudo apt install default-jdk aapt apksigner zipalign dalvik-exchange android-sdk-platform-23 zip
sh build.sh
```

The script runs the tests and writes `build/AppTimer.apk`. It creates a local `debug.keystore` on first run; keep it private. An APK signed with a different key can't install over an existing one, so uninstall first.

To change the limit, edit `LIMIT_MS` in `Usage.java` (the on-screen text also says "1 hour" and "60 min").

## Limitations

- Turning off the accessibility service or uninstalling the app removes the block
- Changing the phone's clock can reset the count
- Settings and home screen apps can't be limited, so you can't lock yourself out
- Some manufacturers' battery savers may stop the service
