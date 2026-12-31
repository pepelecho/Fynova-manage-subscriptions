# Fynova — offline subscription tracker for Android

### Take control of your monthly subscriptions, without paying a cent for it!

**Fynova** is a free, open-source Android app to keep track of your subscriptions and recurring payments: how much you spend each month, when the next charge is coming and which services you could cancel. It works **100% offline**, needs **no account** and has **no ads, analytics or tracking**. Everything you enter stays on your device.

<p align="center">
  <a href="https://github.com/pepelecho/Fynova-manage-subscriptions/releases/latest"><b>⬇️ Download the latest APK</b></a>
</p>

<p align="center">
  <img src="docs/screenshots/home.png" width="23%" alt="Home: monthly total and spending over time" />
  <img src="docs/screenshots/subscriptions.png" width="23%" alt="Subscriptions list" />
  <img src="docs/screenshots/calendar.png" width="23%" alt="Charge calendar" />
  <img src="docs/screenshots/detail.png" width="23%" alt="Subscription details" />
</p>

## Features

- **Subscription manager**: name, provider, price, billing period (days, weeks, months, years), start and end dates, category, payment method and notes.
- **Spending overview**: monthly total, estimated yearly spending, paid vs. pending, and a spending-over-time chart (6 months, 12 months, all).
- **Charge calendar**: month grid and list view with every upcoming and past charge.
- **Prepaid periods and price changes**: mark months as paid in advance, and choose whether a price change applies from now on, to prepaid months, or to all past payments.
- **Pause, cancel and history**: pause or cancel a subscription and review every charge in the history.
- **Reminders**: local notifications before each charge (no server, no Internet).
- **Backup and export**: JSON backup/restore and CSV export, chosen by you with the Android file picker.
- **Customization**: light, dark or system theme, main colour, currency (any ISO currency), first day of the week.
- **Six languages**: English, Spanish, French, German, Italian and Portuguese.
- **Private by design**: no Internet permission, no accounts, no third-party services.

## Install

Download `Fynova-<version>.apk` from the [latest release](https://github.com/pepelecho/Fynova-manage-subscriptions/releases/latest) and open it on your Android 8.0+ device. You may need to allow installs from your browser or file manager. Each release lists the APK's SHA-256 so you can verify it.

## Build from source

Requirements: Android Studio (or JDK 17+ and the Android SDK) and a device or emulator with Android 8.0 (API 26) or newer.

```bash
git clone https://github.com/pepelecho/Fynova-manage-subscriptions.git
cd Fynova-manage-subscriptions
./gradlew assembleDebug        # debug APK in app/build/outputs/apk/debug
./gradlew testDebugUnitTest    # unit tests
```

To sign release builds, copy `keystore.properties.example` to `keystore.properties` and fill in your own keystore (this file is git-ignored; never commit it).

## Tech stack

Kotlin · Jetpack Compose (Material 3) · MVVM with a layered domain/data/feature structure · Room · DataStore · WorkManager · Gradle Kotlin DSL.

## Privacy and terms

- [Privacy Policy](https://sites.google.com/view/fynova-subs-app/inicio)
- [Terms and Conditions](https://sites.google.com/view/fynova-app-terms-and-use/inicio)
- Copies of both texts are in [`docs/legal`](docs/legal).

## Contributing

Issues and pull requests are welcome. For questions: contact.trama.app@gmail.com.

## License

Source code under the [Apache License 2.0](LICENSE). The name "Fynova", the name "Trama" and the app logo and icon are not covered by that licence (see the Terms, section 5). Third-party components and their licences are listed in [NOTICE.md](NOTICE.md).

© 2026 Trama (Julio Notario)
