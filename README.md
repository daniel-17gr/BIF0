<div align="center">
  <img src="bif_pulse_icon.svg" alt="BIF Pulse App Icon" width="120" height="120" />
  <h1>BIF Pulse</h1>
  <p><strong>Android App &amp; Home Screen Widgets for Binance P2P USDT/BIF Rates</strong></p>

  <p>
    <a href="https://github.com/daniel-17gr/BIF0/releases/download/v1.0.3/BIF-Pulse-v1.0.3.apk">
      <img src="https://img.shields.io/badge/Download-BIF--Pulse--v1.0.3.apk-4236C8?style=for-the-badge&amp;logo=android&amp;logoColor=white" alt="Download APK" />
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
    <a href="https://github.com/daniel-17gr/BIF0/releases/download/v1.0.3/BIF-Pulse-v1.0.3.apk"><strong>Direct Download (v1.0.3)</strong></a>
  </p>
</div>

---

## Download APK

1. Open [**Releases**](https://github.com/daniel-17gr/BIF0/releases/latest) or click [**BIF-Pulse-v1.0.3.apk**](https://github.com/daniel-17gr/BIF0/releases/download/v1.0.3/BIF-Pulse-v1.0.3.apk).
2. Download the signed `BIF-Pulse-v1.0.3.apk` onto your Android device (`Android 8.0+ / API 26+`).
3. Allow installation from your browser/file manager if prompted, then install **BIF Pulse**.
4. Future releases can be checked, downloaded, and installed directly inside the app (**Info → Check for updates**).

---

## Features

- **In-App Updates:** Automatically checks GitHub Releases (throttled every 6h) or manually from the About dialog, downloads the signed APK with live progress, and launches the Android package installer.
- **Period-Growth Charts (`1D`, `1W`, `1M`):**
  - **1D:** Compare 6 four-hour blocks across the day.
  - **1W:** Compare all 7 days of the week.
  - **1M:** Compare `This week`, `-1 week`, `-2 week`, and `-3 week`.
  - Sticky focused period inspector, Y-axis BIF scale, per-bar `%` growth labels, and tap/drag focus across periods.
- **Two Home Screen Widgets (Jetpack Glance):**
  - **BIF Pulse · Buy & Sell:** Shows **both BUY and SELL** live rates (`2x2` & `4x2`) with a dual-curve 24h sparkline.
  - **BIF Pulse · 7-Day Buy & Sell:** Shows **both BUY and SELL** rates alongside 7-day comparison bars and peak badge.
- **Battery-Friendly Sync & Smart Local Retention:**
  - Lifecycle-aware foreground refresh (3m while visible only) + 30-minute WorkManager background sync with network & non-low-battery constraints.
  - Deduplicates unchanged rates within 10 minutes and prunes Room history to 45 days / 1,500 rows max to stay smooth.
  - Distinct **BUY** (indigo) and **SELL** (coral) color schemes across logs.

---

## About

Created by **Auris Daniel**.

- Repository: [https://github.com/daniel-17gr/BIF0](https://github.com/daniel-17gr/BIF0)
