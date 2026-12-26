# SuaraLokal Player

Pemutar musik Android offline untuk memutar musik lokal dari perangkat Anda. Dibangun dengan Kotlin dan Jetpack Compose, memakai Media3 untuk pemutaran dan Coil untuk artwork.

## Fitur
<img width="1080" height="2400" alt="264871" src="https://github.com/user-attachments/assets/59730659-0157-4e5a-b03b-064bb68c8c6b" />
<img width="1080" height="2400" alt="264872" src="https://github.com/user-attachments/assets/4ac22a83-9d43-41f8-9c14-c884b67a940a" />
<img width="1080" height="2400" alt="264873" src="https://github.com/user-attachments/assets/f14098b3-4e4e-431f-a798-e9476dcb7248" />
<img width="1080" height="2400" alt="264874" src="https://github.com/user-attachments/assets/83be637a-7b84-4721-b23e-39c7ebff88e9" />
<img width="1080" height="2400" alt="264875" src="https://github.com/user-attachments/assets/c68ba7e7-b689-44d0-a3e9-86c32783bda7" />
<img width="1080" height="2400" alt="264876" src="https://github.com/user-attachments/assets/11de15ff-98b7-48a4-be99-728d7c741a6e" />
<img width="1080" height="2400" alt="264877" src="https://github.com/user-attachments/assets/5614de8c-958b-4e17-988e-1b15e564e835" />
<img width="1080" height="2400" alt="264878" src="https://github.com/user-attachments/assets/dd726fba-945b-469f-8732-2ad89aaafc21" />


### Pemutaran
- Pemutaran musik lokal dengan kontrol play/pause, sebelumnya, berikutnya, shuffle, dan repeat (satu lagu atau semua).
- Crossfade (blend) antar lagu.
- Equalizer perangkat dengan pengaturan dan status aktif/nonaktif.
- Sleep timer: berhenti setelah menit tertentu atau di akhir lagu.
- Sesi pemutaran dipulihkan saat aplikasi dibuka kembali (lagu dan antrean terakhir).

### Antrean (Up Next)
- Sheet Up Next dengan jumlah lagu, tombol **Current** untuk melompat ke lagu yang sedang diputar, dan **Clear** untuk mengosongkan antrean.
- Atur ulang urutan antrean dengan drag.
- Tambahkan lagu ke antrean atau putar berikutnya dari menu aksi lagu.

### Lirik
- Tampilan lirik di layar Now Playing, termasuk lirik tersinkronisasi (synced) dengan penyorotan baris aktif.
- Beberapa gaya tampilan lirik.

### Library
- Tab Lagu, Album, Artis, dan Playlist.
- Sortir berdasarkan nama, tanggal, jumlah lagu, dan lainnya, dengan urutan naik atau turun.
- Pencarian lagu, album, dan artis.
- Bagian beranda: Today's Mix, Recently Played, Most Played, dan Recently Added.
- Favorit (like) untuk lagu.
- Opsi sembunyikan audio pendek (di bawah 30 detik).
- Pindai ulang library lokal.

### Playlist
- Buat, ganti nama, dan hapus playlist.
- Tambahkan dan hapus lagu, atur urutan lagu secara manual, atau sortir.
- Pin playlist (maksimal beberapa playlist yang dipin).
- Impor playlist dari file M3U dan JSON.
- Ekspor playlist ke format M3U atau JSON.

### Tampilan
- Tema Dark, AMOLED, dan Light.
- Dynamic color: warna aksen dan latar Now Playing mengikuti artwork lagu.
- Berbagai gaya UI yang bisa dipilih di pengaturan, antara lain Glass, M3 Expressive, Neumorphism, Swiss, Vinyl, Cassette Deck, Braun Swiss, Zine Photocopy, Terminal CRT, dan Blueprint.

### Lainnya
- Bagikan lagu (satu atau beberapa sekaligus).
- Lihat info lagu: judul, artis, album, durasi, bitrate, format, sample rate, ukuran, dan path file.
- Hapus lagu langsung dari perangkat, dengan konfirmasi.

## Persyaratan
- Android (min SDK mengikuti konfigurasi di `build.gradle`).
- Izin akses audio untuk memindai musik di perangkat.

## Instalasi dan Build
1. Clone repositori.
2. Buka di Android Studio.
3. Build dan jalankan di perangkat atau emulator.

## Teknologi
- Kotlin, Jetpack Compose, Material 3
- Media3 (ExoPlayer, MediaController, MediaSession)
- Coil untuk artwork

## Changelog

### Belum dirilis
- **Header Up Next dirapikan.** Subtitle sekarang hanya menampilkan jumlah lagu (misalnya "42 songs"), sehingga tidak lagi terpotong. Tombol Close diganti ikon ×, dan jaraknya dengan tombol Clear diperlebar untuk mengurangi salah sentuh.
- Dokumentasi README ditambahkan.

## Lisensi
Aplikasi gratis dan bebas untuk digunakan. Untuk pengembangan lebih lanjut berupa modifikasi, silahkan hubungi dan izin terlebih dahulu. 
