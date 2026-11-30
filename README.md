# Tuner

This project was built entirely with Codex + GPT.

[简体中文](README_CN.md)

Tuner is an Android app for tuning a six-string guitar, tracking pitch in real time, and keeping time while you practice.

<img src="docs/images/tuner-emulator.png" alt="Tuner's Guitar Tuner screen on an Android emulator" width="360">

## Get started

Tuner runs on Android 7.0 and later. Download the signed APK from [GitHub Releases](https://github.com/YuhangGe/aituner/releases) when a build is available. The app follows your system language and light or dark theme. It supports English, Simplified Chinese, and Traditional Chinese.

Grant microphone access to use Guitar Tuner and Pitch Detection. If you skipped the permission prompt, tap the banner at the top of either screen to grant access.

## Guitar tuner

1. Select a string on the headstock. Standard tuning is **E2, A2, D3, G3, B3, E4**.
2. Tap play in the top-right corner and pluck the selected string by itself.
3. Raise the pitch if the pointer moves left, or lower it if it moves right. The pointer and string turn green when the note is in tune.

## Pitch detection

Tap play and play or sing a single note. The display shows its note name and frequency across the full 88-key piano range, **A0–C8**. The chart follows the current pitch to keep it centered. When you stop, swipe sideways to explore the pitch range and vertically to review up to the last minute.

## Metronome

Set a tempo from **30 to 240 BPM** with the slider or the plus and minus buttons. Choose **2/4, 3/4, or 4/4**, then tap play. The first beat of each bar is accented, and the current beat lights up.

## License

[MIT License](LICENSE)
