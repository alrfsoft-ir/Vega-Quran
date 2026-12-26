<div align="center">

# Vega Quran

**A free, open-source Quran experience for Android, Android TV and Google TV.**

![Vega Quran](VegaQuran.png)

**Free. Ad-free. No subscription.**

</div>

---

## A calmer way to read and listen

Vega Quran is the new visual identity and responsive experience of the Rigel Quran project. The app brings Quran reading, recitation, translations and a customizable reading canvas together in a single experience designed for touchscreens and television remotes.

## Features

- **Responsive experience** — phones, tablets, Android TV and Google TV.
- **Remote-first navigation** — visible focus states and D-pad navigation across the home screen and chapter / verse selection.
- **114 Surahs** — searchable by Arabic name, transliteration or chapter number.
- **Continue reading** — resume from the most recently opened verse stored locally on the device.
- **Audio** — four reciters and offline download support.
- **Translations** — a catalog of more than 240 languages.
- **Reading studio** — customizable fonts, styles, colors and backgrounds.
- **Open source** — free to use, with no advertising or subscription.

## Build

1. Open the project in Android Studio.
2. Use JDK 21 and Android SDK 36.
3. Sync Gradle and build the `app` debug or release variant.

The Android namespace and application ID are both `com.vega.quran`. The Kotlin source packages have also been moved under `com.vega.quran`.

**Important:** because the application ID changed from `ir.fena.rigel_quran` to `com.vega.quran`, Android treats Vega Quran as a separate app. It cannot update the previous installation in place, and the previous app's private data is not automatically transferred. Back up any data you need before removing the old app. The displayed app name and APK output name are **Vega Quran**.

## Project artwork

- `VegaQuran.png` — Google TV / repository banner (1280×720).
- `VegaQuranIcon.png` — project icon artwork.
- Android launcher and TV banner resources are in `app/src/main/res`.

## Source

[GitHub: hatefali128-tech/Rigel-Quran](https://github.com/hatefali128-tech/Rigel-Quran)
