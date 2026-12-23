# Music

Pemutar musik offline untuk Android yang dibangun dengan **Kotlin**, **Jetpack Compose**, dan **Media3**. Mengutamakan tampilan monokrom minimalis, navigasi gestur yang halus, serta dukungan penuh untuk koleksi audio lokal.

## Fitur Utama

- **Pemutaran Offline (`Media3`)** — Memutar file audio lokal langsung dari perangkat dengan dukungan *background playback*, kontrol *shuffle*, dan mode *repeat* (Off, All, One).
- **Dukungan Multi-Format Audio** — Mendukung berbagai format audio populer seperti **MP3**, **M4A**, **AAC**, **FLAC**, **WAV**, **OGG**, dan **OPUS**.
- **Mini Player & Now Playing** — Mini player dan navigation bar melayang dengan indikator progres melingkar serta gestur geser (*swipe*) untuk ganti lagu atau membuka layar penuh.
- **Lirik Terintegrasi** — Mendukung lirik tersinkronisasi (`.lrc`) maupun lirik biasa yang dapat di-scroll.
- **Antrean Putar (Up Next)** — Urutkan ulang antrean dengan *drag-and-drop*, hapus lagu, atau batalkan pengosongan antrean (*Undo*).
- **Pustaka & Pencarian** — Telusuri koleksi berdasarkan Lagu, Artis, dan Album lengkap dengan *alphabet scrubber*, *multi-select*, *sorting*, serta pencarian cepat.
- **Playlist Kustom** — Buat, ubah nama, sematkan (*pin* hingga 7 playlist), atur urutan lagu, serta impor/ekspor playlist dalam format `.m3u` dan `.json`.
- **Personalisasi & Audio** — Pilihan tema Dark, AMOLED, dan Light, warna dinamis (*Dynamic color*) mengikuti sampul album, *crossfade*, *equalizer*, *sleep timer*, dan filter audio pendek (< 30 detik).
- **Info Track** — Menampilkan format, MIME type, bitrate, ukuran file, lokasi penyimpanan, dan *sample rate* asli file audio.

## Format Audio yang Didukung

| Format | Keterangan |
| :--- | :--- |
| **MP3** | `audio/mpeg` |
| **M4A / AAC** | `audio/mp4` |
| **FLAC** | `audio/flac` (*lossless*) |
| **WAV** | `audio/wav` |
| **OGG / OPUS** | `audio/ogg` |

## Teknologi

- **Bahasa:** Kotlin
- **UI:** Jetpack Compose + Material 3
- **Media Engine:** AndroidX Media3 (`MediaController` & `PlaybackService`)
- **Image Loading:** Coil
- **Build:** Gradle & GitHub Actions (`assembleDebug`)

## Cara Build APK

Proyek ini menggunakan GitHub Actions untuk membuat APK secara otomatis:

1. Buka tab **Actions** di repository ini.
2. Pilih workflow **Build Android APK**.
3. Unduh hasil APK dari bagian **Artifacts** setelah proses build selesai.

Untuk build lokal dengan Gradle:

```bash
gradle assembleDebug --no-daemon
```

## Izin Aplikasi

- `READ_MEDIA_AUDIO` (Android 13+) / `READ_EXTERNAL_STORAGE` (Android 12 ke bawah) — Diperlukan untuk memindai dan memutar file musik di perangkat.

## Lisensi

Proyek pribadi oleh [@alutfikasmir](https://github.com/alutfikasmir).
