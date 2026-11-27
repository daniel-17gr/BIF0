<div align="center">
  <img src="bif_pulse_icon.svg" alt="BIF Pulse App Icon" width="120" height="120" />
  <h1>BIF Pulse</h1>
  <p><strong>Material 3 Expressive Android App &amp; Home Screen Widgets for Live Binance P2P USDT/BIF Rates</strong></p>

  <p>
    <a href="https://github.com/daniel-17gr/BIF0/releases/download/v1.0.0/BIF-Pulse-v1.0.0.apk">
      <img src="https://img.shields.io/badge/Download-BIF--Pulse--v1.0.0.apk-4236C8?style=for-the-badge&amp;logo=android&amp;logoColor=white" alt="Download APK" />
    </a>
    <a href="https://github.com/daniel-17gr/BIF0/releases/latest">
      <img src="https://img.shields.io/github/v/release/daniel-17gr/BIF0?style=for-the-badge&amp;color=0E7A4B" alt="Latest Release" />
    </a>
    <a href="https://github.com/daniel-17gr/BIF0/releases">
      <img src="https://img.shields.io/github/downloads/daniel-17gr/BIF0/total?style=for-the-badge&amp;color=B74238" alt="Total Downloads" />
    </a>
  </p>

  <p>
    <a href="https://github.com/daniel-17gr/BIF0/releases/latest"><strong>Releases Page</strong></a>
    &nbsp;·&nbsp;
    <a href="https://github.com/daniel-17gr/BIF0/releases/download/v1.0.0/BIF-Pulse-v1.0.0.apk"><strong>Direct Download (v1.0.0)</strong></a>
  </p>
</div>

---

## Download APK

1. Open [**Releases**](https://github.com/daniel-17gr/BIF0/releases/latest) or click [**BIF-Pulse-v1.0.0.apk**](https://github.com/daniel-17gr/BIF0/releases/download/v1.0.0/BIF-Pulse-v1.0.0.apk).
2. Download the signed `BIF-Pulse-v1.0.0.apk` onto your Android device (`Android 8.0+ / API 26+`).
3. Allow installation from your browser/file manager if prompted, then install **BIF Pulse**.

---

## Features

- **Material 3 Expressive Design:** Dynamic Color (Material You on Android 12+) with a deep indigo/violet & warm coral fallback palette, `androidx.graphics:graphics-shapes` organic badges (scalloped, clover, arch, pill), Pixel *Now Playing*-inspired grouped history rows, `tnum` tabular numerals, spring physics, and haptic feedback.
- **Period-Comparison Analytics (`1D`, `1W`, `1M`):**
  - **1D:** Compare 6 four-hour groups across the day.
  - **1W:** Compare all 7 days of the week to see which day is up/peak.
  - **1M:** Compare the last 4 weeks side by side.
  - Interactive touch-and-drag scrubbing across periods with peak highlighting and delta percentages.
- **Two Home Screen Widgets (Jetpack Glance):**
  - **BIF Pulse · Buy & Sell:** Shows **both BUY and SELL** live rates (`2x2` & `4x2`) with a dual-curve 24h sparkline and one-tap refresh.
  - **BIF Pulse · 7-Day Buy & Sell:** Shows **both BUY and SELL** rates alongside 7-day comparison bars and the week's peak day badge.
- **Reliable P2P Data & Local History:**
  - Queries Binance P2P `BUY` & `SELL` ads concurrently (`USDT`/`BIF`), computes the median of the top 5 listings to filter outliers, calculates BIF and `%` spread, saves snapshots in Room, and syncs every 15 minutes via WorkManager.
  - Includes offline cached status (`Cached · Xm ago` + retry) and a **Demo Data** toggle for immediate exploration.

---

## About

Created by **Auris Daniel**.

Built in Kotlin with Jetpack Compose, Material 3 Expressive, Jetpack Glance, Room, WorkManager, Retrofit, and `kotlinx.serialization`.

- Repository: [https://github.com/daniel-17gr/BIF0](https://github.com/daniel-17gr/BIF0)
