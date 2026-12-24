<p align="center">
  <img src="docs/logo.png" width="160" alt="Logo Rido Music">
</p>

<h1 align="center">Rido Music</h1>

<p align="center">
  Aplikasi musik Android native, hitam bersih anti-slop, streaming langsung tanpa menunggu unduhan selesai.<br>
  Dibuat oleh <strong>Rido</strong> — Project Pterodactyl Free.
</p>

---

Rido Music adalah aplikasi musik Android yang ditulis native dengan Java, tanpa WebView. Ketuk lagu, lagu langsung bunyi lewat streaming HLS. Tampilannya hitam pekat dengan satu aksen amber, warna hanya datang dari cover lagu itu sendiri, dan logo R dengan segitiga play di rongganya.

## Fitur

- **Streaming HLS instan** — lagu segar bunyi dalam hitungan detik, tidak menunggu file utuh disusun di server. Mesin putar ExoPlayer (AndroidX Media3) dengan retry otomatis.
- **4 tab lengkap** — Beranda, Jelajahi, Cari, Pustaka. Jelajahi berisi Tangga lagu Indonesia, Rilis baru, Suasana & genre, Artis populer, dan Album populer.
- **Halaman Artis dan Album** — ikuti artis, radio artis, lagu teratas, album artis, putar semua, acak, simpan album. Isi album berasal dari hasil pencarian API, bukan katalog resmi label.
- **Playlist buatan sendiri** — buat, ganti nama, hapus, tambah dan hapus lagu, putar semua atau acak.
- **Radio dan autoplay** — lagu mirip otomatis meneruskan antrean, bisa dimatikan di Pengaturan.
- **Beranda personal** — 12 rak kategori plus Campuran buat lu, Sering diputar, dan Favorit terlupakan. Chip suasana benar-benar mengganti isi.
- **Suasana keacak tiap refresh** — Galau, Semangat, Santai, dan suasana lain isinya ganti-ganti tiap di-refresh, tetap sesuai suasananya, ada tombol Acak ulang di halaman suasana.
- **Statistik dan Pengaturan** — total putaran, perkiraan menit dengar, artis dan lagu teratas, equalizer sistem, jeda riwayat.
- **Lirik sinkron** — baris aktif besar di tengah, auto-scroll mengikuti lagu, ketuk baris untuk lompat ke detik itu. Lirik dari LRCLib; lagu yang memang tidak punya lirik ditampilkan apa adanya.
- **Player lengkap** — cover besar, geser cover untuk ganti lagu, antrean Berikutnya yang bisa ditambah, dihapus, dibersihkan, dan disimpan jadi playlist, acak, ulang semua/satu, seek dengan garis buffering, mini player yang bisa digeser.
- **Putar di latar** — notifikasi, kontrol lockscreen, dan MediaSession.
- **Pustaka lengkap** — Playlist, Artis diikuti, Album tersimpan, Favorit, Riwayat, urut Terbaru atau A-Z. Favorit dan riwayat tersinkron ke akun bila login.
- **Login email** — daftar dan masuk dengan email, tamu tetap bisa mendengarkan tanpa login.
- **Timer tidur dan kecepatan putar** — 5 sampai 60 menit, kecepatan 0,5x sampai 2x.
- **UI hitam anti-slop** — satu ramp netral, satu aksen amber, ikon satu gaya, animasi halus yang bertujuan, tanpa background ramai.

## Install

Unduh `RidoMusic.apk` dari halaman **Releases**, lalu pasang di Android 8.0 (API 26) atau lebih baru. Versi baru bisa dipasang menimpa versi lama, data, akun, dan favorit tetap utuh.

## Build dari source

Butuh JDK 17+ dan Android SDK dengan build-tools 34.0.0 serta platform android-34.

```bash
export ANDROID_HOME="$HOME/Android/Sdk"
./build.sh
```

`build.sh` mengunduh library resmi AndroidX Media3 1.4.1 dan dependensinya dari Google Maven dan Maven Central ke folder `libs/`, lalu menghasilkan `RidoMusic.apk`. Aset artwork dan font sudah termasuk di repo; `generate-assets.py` bisa membuat ulang artwork originalnya (butuh Python, Pillow, dan numpy), dan `make-icon.py` membuat ulang ikon aplikasi.

Catatan tanda tangan: build dari source membuat keystore sendiri bila belum ada, jadi APK hasil build sendiri tidak bisa menimpa APK rilis resmi. Pakai APK dari Releases untuk update.

## Login Google

Alur login Google sudah terpasang di aplikasi, tetapi menunggu OAuth Client ID milik pemilik aplikasi. Selama Client ID belum diisi di Pengaturan, login email tetap berfungsi penuh dan aplikasi menampilkan statusnya apa adanya.

## Bug

Ada bug, lagu tidak bunyi, atau tampilan aneh? Laporkan ke Telegram **[@ridoTele](https://t.me/ridoTele)**. Sertakan nama lagu dan screenshot player bila bisa, supaya cepat ketemu biangnya.

## Lisensi

Kode aplikasi ini dirilis dengan lisensi [MIT](LICENSE). Font Noto Sans Display memakai SIL Open Font License, AndroidX Media3 memakai Apache License 2.0. Lagu, cover, dan lirik adalah milik pemiliknya masing-masing.
