# Mutelio

Puts an Android phone on silent or vibrate for a set time, then turns sound back on. Two short buzzes tell you a timer ran out.

<p align="center">
  <img src="docs/screenshot.png" alt="Mutelio main screen: a clock-face dial set to silence the phone until 1:35 pm" width="320">
</p>

- Pick the end time on a clock-face dial, in 5-minute steps, up to 8 hours ahead.
- Or tap ∞ to stay silent or on vibrate until you turn it off.
- Start now, later, or around a calendar event.
- Several timers can be planned; overlapping ones are joined.
- A live countdown shows while the phone is silenced.
- No background service: Android wakes the app only at the start or end of a timer.
- Updates itself from this repository's releases.

Android 12 or newer.

## Install

Download the APK from the [latest release](https://github.com/alwaysmod/Mutelio/releases/latest) and open it. On Samsung phones you may need to turn off
Auto Blocker first. In the app, allow Do Not Disturb access when asked.

If the countdown does not appear in the Samsung Now Bar, turn on
Developer options > Live notifications for all apps.

## Build

    ./gradlew testDebugUnitTest assembleDebug

## Credits

Figtree and Barlow typefaces, SIL Open Font License (`licenses/Figtree-OFL.txt`, `licenses/Barlow-OFL.txt`).
