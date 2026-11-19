# Notices — Fynova

Fynova © Trama (Julio Notario). Third-party software bundled in the app and its licences are listed in the app
(Settings → About → Open-source licenses). All of it is under the Apache License 2.0, except Protocol Buffers (lite),
under the BSD 3-Clause licence. Full texts: `app/src/main/res/raw/license_apache_2_0.txt` and
`app/src/main/res/raw/license_bsd_3_protobuf.txt`.

When dependencies in `gradle/libs.versions.toml` change, review `LicensesScreen.kt`
(`./gradlew :app:dependencies --configuration releaseRuntimeClasspath`).

Brand names that users type are trademarks of their owners; Fynova is not affiliated with them.

Category icons: Lucide (https://lucide.dev), ISC licence; some icons derive from Feather (MIT). Converted to Compose
vector code in `LucideIcons.kt` (generated from lucide-static 1.76.0; do not edit by hand). Licence text:
`app/src/main/res/raw/license_lucide.txt`.

Reminder tone: `app/src/main/res/raw/reminder_chime.wav` was generated with an AI tool (ChatGPT) from a text description and supplied by the
project owner, who holds the rights to use it in Fynova. Its level was lowered by 8 dB (peak -10.9 dBFS) so it is less intense at high volume. It contains no third-party samples or recordings known to the project.
