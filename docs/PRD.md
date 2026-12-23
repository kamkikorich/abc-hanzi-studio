# PRD: ABC & Hanzi Tracing Studio (Android)

**Pemilik**: Kamkikorich · **Versi**: 2.0 (diselaraskan dengan piawaian *game feel* tahap dunia) · **Tarikh**: 23 Disember 2026
**ID Aplikasi**: `my.abchanzi.studio` (sahkan sebelum terbit) · **Workspace**: `/mnt/Data500GB/GameAndroid`

---

## 0. Protokol Sambung Kerja untuk Agen AI (Handoff)

Jika sesi AI baharu menyambung projek ini (contohnya apabila had token sesi sebelumnya tamat):
1. Baca fail berikut dahulu: `docs/PRD.md` (fail ini) → `docs/STATUS.md` → `docs/DECISIONS.md`.
2. Kenal pasti tugasan pertama dalam `docs/STATUS.md` yang berstatus `BELUM` atau `TERSEKAT`.
3. Gunakan persekitaran binaan rasmi PC ini untuk setiap arahan Gradle:
   ```bash
   export JAVA_HOME=/usr/lib/jvm/java-17-openjdk
   export ANDROID_HOME=/home/walt/.local/android
   ```
4. **Versi Dikunci** (disahkan dari Maven/NPM pada 23 Disember 2026):
   - Gradle wrapper: `9.1.0`
   - Android Gradle Plugin (AGP): `9.0.1` (Kotlin *built-in* — **jangan** tambah `org.jetbrains.kotlin.android`!)
   - Kotlin: `2.3.20`
   - Compose BOM: `2026.03.01`
   - `androidx.core:core-ktx`: `1.18.0`
   - `androidx.lifecycle:*`: `2.10.0`
   - `androidx.activity:activity-compose`: `1.13.0`
   - `androidx.datastore:datastore-preferences`: `1.3.0`
   - `org.jetbrains.kotlinx:kotlinx-serialization-json`: `1.13.0`
   - `org.jetbrains.kotlinx:kotlinx-coroutines-test`: `1.10.2`
   - `junit:junit`: `4.13.2`
   - `hanzi-writer-data`: `2.0.1` (npm / jsDelivr)
5. Selepas menyiapkan satu tugasan, jalankan arahan pengesahannya, rekod output sebenar dalam `docs/STATUS.md`, dan rekod sebarang keputusan/sandaran baharu dalam `docs/DECISIONS.md`.

---

## 1. Arahan kepada Agen AI

Dokumen ini ialah spesifikasi lengkap. Bina app mengikut tugasan di Seksyen 11, mengikut urutan, sehingga semua kriteria di Seksyen 10 lulus.

1. Jangan berhenti untuk bertanya perkara yang sudah ada lalainya di sini. Jika ada yang tidak dinyatakan, pilih jalan paling ringkas, rekod dalam `docs/DECISIONS.md` dan teruskan.
2. Jika sesuatu tersekat, guna pelan sandaran di Seksyen 9. Jangan buang ciri secara senyap.
3. Dilarang: `TODO`, fungsi kosong, butang yang tidak berfungsi, ujian yang dimatikan.
4. Satu tugasan dikira siap hanya selepas arahan pengesahannya dijalankan dan output sebenar ditunjukkan.
5. Jangan reka versi atau API pustaka. Semak dokumentasi rasmi dan kunci versi dalam `gradle/libs.versions.toml`.
6. Selepas setiap tugasan, kemas kini `docs/STATUS.md` (siap, belum, belum disahkan) supaya sesi lain boleh sambung.
7. Jika persekitaran tiada Android SDK, emulator atau internet, nyatakan dengan jelas apa yang tidak dapat diuji. Jangan dakwa lulus.

---

## 2. Produk dan Pengguna

App Android untuk kanak-kanak **4–6 tahun** belajar menyurih huruf **ABC** dan aksara Cina (**Hanzi**), dengan antara muka **Bahasa Melayu**, **English** dan **中文 (Simplified)**. Pengguna kedua ialah ibu bapa dan guru.

**Gelung utama**: pilih item → tonton animasi strok → surih → dapat bintang → item seterusnya.

**Rujukan idea cara main**: video Syumul Studio (`MijAqpO5iCs`). Jangan salin grafik, audio, watak, nama atau susun atur daripadanya.

### Piawaian *Game Feel* Tahap Dunia (Dalam Skop MVP)
Untuk membezakan aplikasi ini daripada app surih biasa dan membuat kanak-kanak teruja mencuba lagi tanpa menambah ciri luar skop:
- **0 ms transisi** antara Peta → Surih → Ganjaran (sifar skrin *loading*).
- **Kanvas 60fps** dengan jejak strok lembut bulat, titik mula bernombor berdenyut, dan anak panah arah.
- **Demo strok komet bercahaya** yang meluncur lancar mengikut laluan median.
- **Zarah bintang** apabila setiap strok selesai dan **letupan konfeti** pada Skrin Ganjaran.
- **Audio pentatonik lembut meningkat** (`sfx_chime_1..5`) + **getaran haptik halus**; tiada bunyi "salah" atau flash merah yang kasar.
- **Animasi bintang *spring bounce*** pada Skrin Ganjaran bersama emoji & contoh perkataan mengikut bahasa UI.
- **Audio neural luar talian** (`.ogg` kecil dalam `res/raw/`) tanpa fallback runtime; semua klip wajib terbundle.

---

## 3. Skop

### Wajib (MVP)
- Pertukaran bahasa antara muka: `ms`, `en`, `zh-CN`.
- Surih `a–z` dan `A–Z`.
- Surih 32 aksara Hanzi (Seksyen 6).
- Animasi demo strok, panduan nombor dan anak panah, semakan urutan dan arah.
- Audio sebutan, bintang 1–3, peta tahap, konfeti.
- Simpanan kemajuan dalam peranti, satu profil.
- Kawalan ibu bapa: bahasa, bunyi, tahap kesukaran, reset, lesen.
- Berfungsi sepenuhnya luar talian.

### Bukan MVP (Sila Rujuk Seksyen 13 — Backlog v2.1+)
iOS, web, Traditional Chinese, suku kata KVKV/KVK, permainan mini, multi-profil, akaun, awan, iklan, pembelian, analitik, mod lukisan bebas, *pet island* / telur misteri.

---

## 4. Keputusan Teknikal (Dikunci)

| Perkara | Keputusan |
| :--- | :--- |
| Bahasa dan UI | Kotlin, Jetpack Compose, Material 3 |
| SDK | `minSdk 24`, `compileSdk 36`, `targetSdk 36` |
| Lukisan | Compose `Canvas` dan `pointerInput` |
| Seni bina | Satu modul, MVVM, `StateFlow` |
| Simpanan | DataStore Preferences (+ cermin Synchronous SharedPrefs kecil untuk `attachBaseContext` locale) |
| Kandungan | JSON dalam `app/src/main/assets/` |
| Kebenaran | **Tiada `INTERNET`** atau kebenaran sensitif |
| ID aplikasi | `my.abchanzi.studio` (sahkan sebelum terbit) |
| Orientasi | Potret, menyokong telefon (5") dan tablet (10") |

Google Play mewajibkan app baharu menyasarkan API 36 atau lebih tinggi.

**Struktur pakej** (`app/src/main/java/my/abchanzi/studio/`):
- `data/` — model (`@Serializable`), repositori (`CharacterRepository`, `ProgressRepository`)
- `tracing/` — enjin surihan **Kotlin tulen tanpa import Android** (`Point2D`, `Difficulty`, `StrokeResampler`, `SvgPathData`, `TracingEngine`)
- `audio/` — antara muka `AudioPlayer`, implementasi `AndroidAudioPlayer`
- `util/` — `LocaleHelper`, `ParentGateLogic`
- `ui/` — skrin (`firstlaunch`, `home`, `map`, `tracing`, `reward`, `parent`, `settings`, `licenses`, `debug`), komponen, tema, `AppViewModel`

---

## 5. Skrin dan Aliran

| Skrin | Kandungan | Tindakan |
| :--- | :--- | :--- |
| Pilih Bahasa (Kali Pertama) | Tiga butang besar: Bahasa Melayu, English, 中文 (Simplified) | Simpan pilihan → Mula |
| Mula | Tiga butang besar: `abc`, `ABC`, `汉字`; ikon ibu bapa; jumlah bintang | Pergi ke Peta / Pintu Ibu Bapa |
| Peta | Grid item, bintang setiap item (1–3) | Semua item terbuka; tekan untuk surih |
| Surih | Kanvas responsif, butang kembali, dengar, demo, ulang | Demo main sekali semasa masuk |
| Ganjaran | Bintang (1–3), konfeti, emoji + contoh perkataan | Ulang, seterusnya (kembali ke Peta selepas item terakhir), peta |
| Pintu Ibu Bapa | Tekan tahan 3 saat, kemudian jawab satu soalan tambah | Betul → Tetapan |
| Tetapan | Bahasa, bunyi, kesukaran, reset (dengan pengesahan), lesen (+ pratonton strok debug) | Disimpan serta-merta |
| Lesen | Teks Arphic Public License + atribusi Make Me a Hanzi / `hanzi-writer-data@2.0.1` | Kembali |

- Sasaran sentuh sekurang-kurangnya **`64 dp`**.
- Kali pertama dibuka, app terus memaparkan pilihan tiga bahasa.
- Item selepas yang terakhir kembali ke Peta.

---

## 6. Kandungan dan Data

### Aksara Hanzi MVP (32 Aksara)

| Tema | Aksara (pinyin, BM / EN) |
| :--- | :--- |
| Nombor (10) | 一 yī (1), 二 èr (2), 三 sān (3), 四 sì (4), 五 wǔ (5), 六 liù (6), 七 qī (7), 八 bā (8), 九 jiǔ (9), 十 shí (10) |
| Badan (5) | 人 rén orang/person, 口 kǒu mulut/mouth, 手 shǒu tangan/hand, 目 mù mata/eye, 耳 ěr telinga/ear |
| Arah dan saiz (4) | 大 dà besar/big, 小 xiǎo kecil/small, 上 shàng atas/up, 下 xià bawah/down |
| Alam (7) | 日 rì matahari/sun, 月 yuè bulan/moon, 山 shān gunung/mountain, 水 shuǐ air/water, 火 huǒ api/fire, 木 mù kayu/wood, 土 tǔ tanah/earth |
| Keluarga (2) | 爸 bà ayah/dad, 妈 mā ibu/mum |
| Haiwan (4) | 牛 niú lembu/cow, 羊 yáng kambing/goat, 马 mǎ kuda/horse, 鱼 yú ikan/fish |

### Sumber Strok Hanzi
Guna **`hanzi-writer-data@2.0.1`**, yang diambil daripada *Make Me a Hanzi*. Salin hanya fail 32 aksara ke `app/src/main/assets/hanzi/uXXXX.json` bersama `index.json`.
- Setiap fail ada `strokes` (laluan SVG) dan `medians` (titik garis tengah), mengikut urutan strok China (PRC).
- Koordinat asal `1024×1024` dengan paksi `y` terbalik dan offset garis dasar `900`. Tukar ke grid `1000×1000` dengan:
  - `x' = x × s`
  - `y' = (900 − y) × s`
  - di mana `s = saiz_kanvas / 1024` (dalam enjin grid 1000: `s = 1000f / 1024f`).
- Data ini di bawah **Arphic Public License**. Sertakan teks lesen penuh dalam `LICENSES/ARPHIC-PUBLIC-LICENSE.txt`, `app/src/main/assets/licenses/arphic_public_license.txt`, dan skrin Lesen.

### Strok Huruf Latin
Jana `app/src/main/assets/latin/lower.json` dan `upper.json` pada grid `1000×1000` (asal kiri atas). Ikut bentuk huruf cetak prasekolah. Setiap strok ialah senarai titik mengikut arah tulisan:
```json
{
  "char": "t",
  "strokes": [
    [[500, 150], [500, 850]],
    [[350, 400], [650, 400]]
  ],
  "word": { "ms": "topi", "en": "tree", "zh": "帽子" },
  "emoji": "🧢"
}
```
- Lengkungan mesti diwakili **sekurang-kurangnya 12 titik**.
- Sediakan skrin pratonton (**binaan debug sahaja**) yang memaparkan semua huruf bersama nombor strok & arah untuk disemak manusia.
- Contoh perkataan huruf ikut bahasa antara muka:
  - `ms`: mesti bermula dengan huruf itu (jika tiada yang sesuai dalam BM, biarkan `""`).
  - `en`: mesti bermula dengan huruf itu.
  - `zh`: papar terjemahan perkataan English berserta perkataan English itu (cth. `帽子 (hat)` atau ikut format `zh` + `en`).

---

## 7. Enjin Surihan (`tracing/` — Kotlin Tulen)

Semua nilai dalam unit grid `1000`. Data Hanzi ditukar ke grid yang sama.

1. Sampel semula setiap strok kepada titik semak berjarak sama, lebih kurang **30 unit**.
2. Strok bermula hanya jika sentuhan pertama dalam jarak **`T`** dari titik pertama.
3. Titik semak mesti dilalui mengikut urutan. Lompatan maksimum **3 titik** ke depan (menghalang pintasan pada huruf gelung seperti `o`).
4. Jika jari lebih **`1.8 × T`** dari laluan, atau diangkat sebelum siap, kira satu kesilapan dan ulang strok itu sahaja (strok yang sudah siap dikekalkan).
5. Strok siap bila titik semak terakhir dicapai. Barulah strok seterusnya aktif.
6. Strok pendek (**`< 80` unit**, contohnya titik pada `i` dan `j`) diterima dengan satu ketikan dalam jarak **`T`**.
7. Hanya **jari pertama** diproses; jari lain diabaikan.
8. Nilai **`T`**: Mudah **`120`**, Biasa **`90`** (lalai), Sukar **`60`**.
9. Bintang: `0` kesilapan = **3**, `1–2` = **2**, `3` atau lebih = **1**. Simpan markah terbaik.
10. Selepas **2 kesilapan** pada strok sama, mainkan demo strok itu. Tiada bunyi "salah" yang kasar.

---

## 8. Bahasa dan Audio

Rentetan UI disimpan dalam `res/values/` (English), `res/values-ms/` dan `res/values-zh-rCN/`. Tiada teks ditulis terus dalam kod.

| Kunci | `ms` | `en` | `zh-CN` |
| :--- | :--- | :--- | :--- |
| `listen` | Dengar | Listen | 听 |
| `demo` | Tunjuk | Show me | 示范 |
| `retry` | Cuba lagi | Try again | 再试一次 |
| `next` | Seterusnya | Next | 下一个 |
| `great` | Syabas! | Great job! | 真棒！ |
| `settings` | Tetapan | Settings | 设置 |

**Bahasa sebutan**: huruf Latin ikut bahasa antara muka (`ms` atau `en`; dalam `zh-CN` guna `en`). Hanzi **sentiasa** disebut dalam `zh-CN`.

**Audio** melalui antara muka `AudioPlayer`: mainkan `res/raw/<bahasa>_<id>.ogg` yang terbundle. Id Hanzi ialah kod Unicode huruf kecil, contohnya `u4e00` (`zh_u4e00.ogg`). Fallback runtime Android `TextToSpeech` tidak digunakan; ujian unit mesti gagal jika mana-mana klip wajib tiada.

---

## 9. Pelan Sandaran

| Halangan | Tindakan |
| :--- | :--- |
| Klip audio gagal dijana / hilang | Jangan ship; baiki pipeline build-time atau kredensial. Ujian unit mesti gagal supaya regression ini tidak terlepas |
| Peranti tidak dapat memainkan klip Ogg | Semak log `AbcHanziAudio`; butang dengar disembunyikan hanya jika resource runtime tidak wujud |
| Tiada ilustrasi | Guna bentuk Compose dan emoji |
| Tidak dapat muat turun data Hanzi | Siapkan enjin dengan ujian, tandakan T6 tersekat dalam `docs/STATUS.md` dan minta pemilik sediakan fail. Jangan reka data strok Cina |
| Versi pustaka tidak serasi | Guna gabungan versi stabil yang disahkan dokumentasi rasmi |

---

## 10. Kriteria Penerimaan

| ID | Diberi / apabila | Maka |
| :--- | :--- | :--- |
| A1 | Bahasa ditukar ke 中文 | Semua teks UI bertukar dan kekal selepas app dibuka semula |
| A2 | Huruf disurih mengikut urutan dan arah betul | Skrin Ganjaran muncul dengan 3 bintang |
| A3 | Strok disurih dari hujung bertentangan | Ditolak |
| A4 | Strok kedua dimulakan dahulu | Ditolak |
| A5 | Jari terkeluar melebihi `1.8 × T` | Strok itu diulang, strok siap dikekalkan |
| A6 | Huruf `i`, `j`, `o` disurih | Boleh disiapkan |
| A7 | Mod pesawat dihidupkan | Semua surihan berfungsi |
| A8 | App ditutup paksa selepas dapat bintang | Bintang kekal |
| A9 | Tetapan ditekan sekali oleh kanak-kanak | Tidak terbuka |
| A10 | Setiap daripada `26 + 26 + 32` item dimuatkan | Tiada ralat, sekurang-kurangnya satu strok |
| A11 | Skrin 5 inci dan tablet 10 inci | Tiada kandungan terpotong |
| A12 | Manifest binaan release diperiksa | Tiada kebenaran `INTERNET` |

`A2–A6`, `A10` mesti ada ujian unit. Sasaran prestasi: lukisan lancar 60 fps pada peranti sasaran.

---

## 11. Tugasan Pembinaan

| Tugas | Hasil | Pengesahan |
| :--- | :--- | :--- |
| T0 | Projek kosong, versi dikunci, `docs/` | `./gradlew assembleDebug` |
| T1 | Enjin surihan dan ujian | `./gradlew testDebugUnitTest` |
| T2 | Skrin Surih dengan 3 huruf (`l`, `t`, `c`) | Surih di emulator atau telefon |
| T3 | Ganjaran, Peta, simpanan | A2, A8 |
| T4 | Tiga bahasa dan audio | A1 |
| T5 | `a–z`, `A–Z`, pratonton debug | A6, A10, semakan manusia |
| T6 | 32 Hanzi dan lesen | A10 |
| T7 | Pintu ibu bapa dan Tetapan | A9 |
| T8 | Ujian penuh dan kemasan | `./gradlew lintDebug testDebugUnitTest assembleDebug` |
| T9 | AAB release dan `README.md` | `./gradlew bundleRelease`, A12 |

Kunci tandatangan release dibuat dan disimpan oleh pemilik. Jangan commit keystore atau kata laluan.

---

## 12. Semakan Pemilik Sebelum Terbit

- Cuba pada telefon sebenar bersama sekurang-kurangnya seorang kanak-kanak.
- Semak bentuk dan urutan strok 52 huruf (`DebugStrokePreviewScreen`).
- Minta penutur Mandarin semak sebutan, pinyin dan urutan strok 32 aksara.
- Lengkapkan dasar privasi dan borang sasaran umur dalam Play Console mengikut polisi semasa Google Play.

---

## 13. Backlog Pasca-MVP (v2.1+ — JANGAN BINA DALAM MVP)

Idea fasa hadapan selepas T9 lulus dan disahkan di telefon sebenar:
- **Piktograf Hidup (*Living Morph*)** — animasi bentuk aksara berubah menjadi objek sebenar.
- **Ritma 3+1 Mini-Game Kilat 20s** — *Pecah Buih Fonik*, *Suap Sahabat*, *Padanan Memori*, *Roket Ingatan*.
- **Meta-Game Pulau Sahabat Borneo** — bintang menetas telur misteri 6 haiwan & 5 berus ajaib.
- **Pengembangan Kandungan** — 60+ Hanzi HSK 1, suku kata terbuka KVKV/KVK.
- **Multi-Profil & Had Masa Sesi** — sehingga 3 profil kanak-kanak & skrin rehat automatik.
