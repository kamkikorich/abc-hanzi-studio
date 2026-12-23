# Status Projek (`docs/STATUS.md`)

**Projek**: ABC & Hanzi Tracing Studio (`my.abchanzi.studio`)
**Dikemas kini**: 2026-12-23

## Status Tugasan (T0–T9)

| Tugas | Ringkasan | Status | Bukti Pengesahan | Catatan |
| :--- | :--- | :--- | :--- | :--- |
| T0 | Projek kosong, versi dikunci, `docs/` | SIAP | `./gradlew assembleDebug` → `BUILD SUCCESSFUL in 2m 56s` | `AGENTS.md`, `docs/PRD.md`, `docs/DECISIONS.md`, `docs/STATUS.md` dicipta |
| T1 | Enjin surihan Kotlin tulen (`tracing/`) & ujian unit | SIAP | `TracingEngineTest`: 10/10 lulus (0 gagal) | Sifar import `android.*` disahkan via `grep` |
| T2 | Skrin Surih 60fps (`TracingCanvas` + `TracingScreen`) | SIAP (Emulator Disahkan) | `app-debug.apk` dipasang & dilancarkan di AVD `waju_api36` (API 36), sifar ralat `AndroidRuntime:E` | Skrin bahasa & surih `a`/`b` disahkan secara visual; peranti fizikal belum diuji |
| T3 | Skrin Mula, Peta, Ganjaran & simpanan DataStore | SIAP (Kod & Build) / BELUM DISAHKAN (Force-stop Peranti) | `ProgressMathTest`: 1/1 lulus; navigasi Bahasa → Mula → Peta → Surih lancar di `waju_api36` | Ujian force-stop di telefon sebenar masih diperlukan |
| T4 | Tiga bahasa (`ms`, `en`, `zh-CN`) & `AudioPlayer` | SIAP (Emulator Audio Disahkan) | 93 fail Ogg Vorbis (`-1.0 dB`, 1.5 MB) + monitor PipeWire `mean_volume -21.5 dB / max_volume -3.5 dB` | `values/`, `values-ms/`, `values-zh-rCN/` lengkap + fallback TTS + `windowLightStatusBar` |
| T5 | 52 huruf Latin (`a–z`, `A–Z`) & pratonton debug | SIAP (Kod & Ujian) / BELUM DISAHKAN (Semakan Manusia) | `CharacterAssetsTest`: 4/4 lulus | `DebugStrokePreviewScreen` sedia dalam binaan debug |
| T6 | 32 aksara Hanzi (`hanzi-writer-data@2.0.1`) & lesen | SIAP | 32 JSON Hanzi + `index.json` + `ARPHICPL.TXT` disahkan oleh ujian unit | Transformasi koordinat `(900 - y)` disahkan |
| T7 | Pintu ibu bapa & skrin Tetapan | SIAP | `ParentGateLogicTest`: 2/2 lulus | Tahan 3s + soalan tambah |
| T8 | Ujian penuh, lint, responsif 5" & 10" | SIAP (Build & Lint) / BELUM DISAHKAN (Peranti) | `./gradlew testDebugUnitTest lintDebug assembleDebug` → `BUILD SUCCESSFUL in 45s` (17/17 lulus, 0 error Lint) | 122 Lint warning / 3 hint tiada error; semakan skrin 5" & 10" di emulator/peranti belum dijalankan |
| T9 | AAB & APK release bertandatangan, audit manifest (A12) & `README.md` | SIAP (Emulator R8 Disahkan) | `app-release.apk` (2.7 MB, V2 verified) & `app-release.aab` (4.2 MB), **93/93 `.ogg`**, **33/33 Hanzi JSON**, sifar `INTERNET` | R8 smoke test lulus di `waju_api36` (Pilih Bahasa BM → `abc` → `a`, `c2.android.vorbis.decoder` aktif, sifar crash) |
| T9b | Release v1.0.1 pembetulan audio | SIAP | 137 klip speech baharu (Gemini TTS) menggantikan 93 klip lama; `versionCode 2`, `versionName 1.0.1`; APK/AAB signed + SHA256SUMS |

## Matriks Kriteria Penerimaan (A1–A12)

| ID | Kriteria | Status | Bukti |
| :--- | :--- | :--- | :--- |
| A1 | Tukar bahasa ke 中文 kekal selepas restart | SIAP (Kod) / BELUM DISAHKAN (Peranti) | `LocaleHelper` + `attachBaseContext` + cermin SharedPrefs; perlu semakan manual restart |
| A2 | Surih ikut urutan & arah → Ganjaran 3 bintang | SIAP (Ujian Unit) | `TracingEngineTest.a2_validTraceProducesThreeStars` lulus |
| A3 | Strok dari hujung bertentangan ditolak | SIAP (Ujian Unit) | `TracingEngineTest.a3_reverseStartIsRejected` lulus |
| A4 | Strok kedua dimulakan dahulu ditolak | SIAP (Ujian Unit) | `TracingEngineTest.a4_secondStrokeStartedFirstIsRejected` lulus |
| A5 | Jari luar `1.8 × T` ulang strok itu sahaja | SIAP (Ujian Unit) | `TracingEngineTest.a5_strayBeyondThresholdResetsActiveStrokeOnly` lulus |
| A6 | Huruf `i`, `j`, `o` boleh disiapkan | SIAP (Ujian Unit) | `TracingEngineTest` & `CharacterAssetsTest.a6_realAssetLettersIJAndOCompleteCleanly` lulus |
| A7 | Mod pesawat: semua surihan berfungsi | SIAP (Rekabentuk) / BELUM DISAHKAN (Peranti) | Tiada kebenaran `INTERNET`, semua 84 item & 93 klip audio dalam pakej |
| A8 | Bintang kekal selepas app ditutup paksa | SIAP (Ujian Unit + DataStore) / BELUM DISAHKAN (Peranti) | `ProgressMathTest.a8_keepsBestStarScoreOnly` + DataStore Preferences |
| A9 | Tetapan ditekan sekali tidak terbuka | SIAP (Ujian Unit) | `ParentGateLogicTest.a9_singleTapNeverUnlocksParentGate` (ambang 3000 ms) |
| A10 | 26 + 26 + 32 item dimuatkan tanpa ralat | SIAP (Ujian Unit) | `CharacterAssetsTest.a10_all84ItemsLoadWithValidStrokesAndOutlines` (84/84 lulus) |
| A11 | Skrin 5" & tablet 10" tiada terpotong | SIAP (Responsif) / BELUM DISAHKAN (Peranti) | `BoxWithConstraints` + `GridCells.Adaptive` + scroll container; perlu uji visual pada 5" & 10" |
| A12 | Manifest release tiada kebenaran `INTERNET` | SIAP (Disahkan) | Audit `app/build/intermediates/merged_manifest/release/processReleaseMainManifest/AndroidManifest.xml` — hanya `DYNAMIC_RECEIVER_NOT_EXPORTED_PERMISSION` (`signature`) |

## Nota Jujur: Status Pengujian Runtime
- **Emulator AVD `waju_api36` (Android 36, 1080×2400)** — **BERJAYA**: `app-debug.apk` dipasang dan dibuka secara visual di desktop KDE Wayland (`-gpu swiftshader_indirect`, `QT_QPA_PLATFORM=xcb`). Skrin Pilih Bahasa dan Skrin Surih (`a`, `b`) dipaparkan dengan kemas tanpa sebarang crash (`AndroidRuntime:E` kosong).
- **Peranti Fizikal**: Tiada telefon Android disambung (`adb devices` kosong) semasa sesi ini. Semakan interaktif penuh (skrin 5" & 10", kelancaran 60fps, *airplane mode*, force-stop A8, restart locale A1, dan semakan manusia 52 huruf + 32 Hanzi) disenaraikan untuk pemilik dalam `docs/PRD.md` Seksyen 12.

## Overhaul Audio Pasca-v1.0.0 (Dalam Proses)

| Perkara | Status | Bukti / Nota |
| :--- | :--- | :--- |
| Diagnosis sumber bunyi sedia ada | SIAP | 87 klip suara + 6 SFX dalam `res/raw`; klip lama dijana `edge-tts` daripada huruf/glyph mentah; senyap hujung ~0.9–1.4s dan loudness tidak konsisten |
| Pipeline build-time Gemini 3.8 Flash TTS | SIAP (Dijana & Disahkan Ujian) | `tools/gemini_pipeline/` — 9 batch dijana melalui API `interactions` (suara tersuai "Cikgu Jelas 1", `voice_brprlaub968z`), split senyap automatik padanan tepat 26/26/24/26/16/16, trim+normalize loudnorm -18 LUFS, 137/137 klip `.ogg` dalam `res/raw` |
| Manifest audio lengkap + sebutan BM | SIAP (Disahkan Pemilik) | `tools/audio_manifest.csv` mengandungi 137 baris: 52 klip huruf, 50 klip contoh perkataan Latin, 32 Hanzi SSML pinyin tone-number, 3 pujian. Cadangan BM diluluskan pemilik: `a=e`, `b=bi`, `c=si`, `d=di`, `e=i`, `f=ef`, `g=ji`, `h=ec`, `i=ai`, `j=je`, `k=ke`, `l=el`, `m=em`, `n=en`, `o=o`, `p=pi`, `q=kiu`, `r=ar`, `s=es`, `t=ti`, `u=yu`, `v=vi`, `w=dabliu`, `x=eks`, `y=wai`, `z=zet` |
| Runtime audio offline tanpa TTS | SIAP (Kod & Build) | `./gradlew assembleDebug` → `BUILD SUCCESSFUL in 5s`; fallback `TextToSpeech` dan status TTS Settings dibuang; butang Dengar berhenti klip lama sebelum main klip baharu |
| Audio contoh perkataan dalam UI | SIAP (Kod) / MENUNGGU FAIL AUDIO | Skrin Ganjaran kini ada butang Dengar untuk contoh perkataan Latin; disembunyikan automatik jika klip tidak wujud (contohnya BM q/x kosong dalam kandungan asal) |
| Ujian kehadiran audio | SIAP (Mengesan Kegagalan Yang Dijangka) | `./gradlew testDebugUnitTest --continue`: 19/20 lulus, 1 gagal kerana 50 fail `ms_word_*`/`en_word_*` belum dijana — ini memang syarat baharu supaya ujian gagal jika fail audio tiada |
| Alat semakan pendengaran | SIAP (Browser Disahkan) | `tools/review.html` dibuka melalui HTTP tempatan: 137 kad audio, penanda Lulus/Gagal berfungsi, output ID gagal betul; 50 klip contoh perkataan ditandakan belum wujud |
| Penjanaan sampel suara `voices.list` | TERSEKAT | Menunggu pemilik menyediakan credential Google Cloud melalui environment variable, kemudian 3 sampel setiap bahasa akan dijana untuk dipilih |
