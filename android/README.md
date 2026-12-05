# Yukcation Threads Bank — Android

## Status v0.4.3

APK v0.4.3 berisi perbaikan audit UX dan keamanan (rincian di `releases/RELEASE-NOTES-v0.4.3.md`) dan memiliki versionCode 7. Tanda tangannya sama dengan v0.4.2, sehingga seharusnya dapat dipasang sebagai pembaruan. Di lingkungan rilis ini APK disusun dengan toolchain Android resmi (aapt2, kotlinc, d8) tanpa Gradle; tanda tangan, nomor versi, dan isi paket sudah diperiksa terhadap v0.4.2. APK belum diuji pada HP Android nyata.

## Riwayat v0.4.2

APK v0.4.2 tersedia di GitHub Releases dan `releases/Yukcation-Threads-v0.4.2.apk`. Versi ini menambahkan adaptive launcher icon kalender Yukcation; tanda tangan sama dengan v0.4.1 dan versionCode 6. Pemasangan serta tampilan ikon pada HP belum diuji langsung.

## Riwayat v0.4.1

APK v0.4.1 tersedia di GitHub Releases dan `releases/Yukcation-Threads-v0.4.1.apk`. Perubahan dan hasil uji audit visual dijelaskan di `bukti-audit/README.md`; tanda tangan sama dengan v0.4.0 dan versionCode 5. APK belum diuji pada perangkat Android nyata.

## Riwayat v0.4.0

`releases/Yukcation-Threads-v0.4.0.apk` adalah APK release untuk penggunaan pribadi, bukan build debug. APK tidak debuggable dan ditandatangani dengan sertifikat yang sama seperti APK uji v0.2 dan v0.3. Nomor versi meningkat sehingga seharusnya bisa dipasang sebagai update di atas v0.2/v0.3; tetap ekspor backup JSON sebelum memperbarui. APK uji pertama memakai sertifikat berbeda.

Build release dan pemeriksaan lint berhasil; tanda tangan dan nomor versi sudah diperiksa. Antarmuka dan animasi diuji di Chromium, tetapi APK dan penyimpanan belum diuji pada emulator atau HP Android nyata di lingkungan ini. Gunakan data contoh dan simpan backup di tempat aman. Memerlukan Android 8.0 (API 26) atau lebih baru.

## Animasi dan status

Animasi kartu dibuat lebih lambat, dan perpindahan dilakukan sesudah frame animasi dimulai. Aplikasi secara default menghormati pengaturan sistem yang mengurangi gerakan. Jika animasi tidak terlihat dan kamu ingin tetap menggunakannya, buka Pengaturan dan aktifkan **Tetap tampilkan animasi kartu saat sistem mengurangi gerakan**.

Atur tanggal mulai Hari 1. Tombol Sudah Tayang aktif saat waktu posting pertama tiba, menggunakan jam perangkat dan zona WIB; tanpa tanggal mulai tombol tetap nonaktif. Perubahan status tidak memposting atau membatalkan jadwal di Threads.

## Mencoba APK dan menyimpan data

1. Ekspor backup JSON sebelum memperbarui. Pasang APK di atas v0.2 atau v0.3. Jika Android meminta izin pemasangan dari aplikasi pengunduh, izin dapat dimatikan kembali sesudahnya.
2. Jika diminta, pilih folder penyimpanan internal seperti `Documents/Yukcation-Threads/` dan izinkan baca/tulis. Pilihan dan nama menu berbeda menurut perangkat.
3. Jika folder kosong, muat 42 kartu contoh atau impor backup JSON. Data browser/preview dan APK tidak otomatis sama.
4. Uji perubahan status, tutup dan buka kembali aplikasi, lalu periksa datanya. Uji tambah, ubah, hapus, ekspor/impor, pencabutan izin folder, dan pembaruan aplikasi. Jika gagal simpan, jangan tutup aplikasi sebelum mengekspor backup atau memperbaiki akses dan menekan Coba simpan.

Folder yang dipilih memakai dua snapshot (`threads-bank-a.json` dan `threads-bank-b.json`) dengan revisi dan checksum. Versi baru dibaca kembali untuk verifikasi. Jika data rusak atau akses tidak tersedia, aplikasi tidak menganggapnya data kosong. Jika keduanya tidak bisa dibuka, pilih folder kosong lain lalu impor backup JSON; jangan hapus file lama sebelum membuat salinan aman.

Perubahan yang gagal disimpan hanya ada dalam memori dan dapat hilang jika aplikasi ditutup. Memilih folder lain tidak memindahkan data otomatis. Backup JSON secara berkala tetap diperlukan. File folder ini tidak dienkripsi oleh aplikasi.

## Penandatanganan dan Google Drive

Untuk memenuhi permintaan update tanpa instal ulang, v0.4 memakai kunci yang semula dibuat sebagai kunci debug. **Kunci ini tidak direkomendasikan untuk distribusi publik/Play Store.** Jangan unggah atau bagikan private key. Kunci lokal `android/.debug/debug.keystore` dikecualikan dari Git; simpan salinan aman secara privat. Tanpa kunci tersebut, APK berikutnya tidak dapat dipasang sebagai update dengan identitas yang sama. GitHub hanya berisi APK yang sudah ditandatangani, bukan kuncinya.

Upload/update Google Drive langsung dari aplikasi belum diimplementasikan. Dialog ekspor sistem hanya menyimpan file ke lokasi yang dipilih dan bukan sinkronisasi otomatis. Untuk distribusi yang lebih luas, siapkan kunci rilis tersendiri, autentikasi Drive, deteksi konflik, serta pengujian nyata. Mengganti kunci tanpa mekanisme rotasi yang kompatibel biasanya memerlukan instal ulang dan pemulihan backup.

## Build dari sumber

1. Biarkan folder `android/` berada dalam `threads-dashboard/` di samping `index.html`, `seed.json`, `fonts/`, dan `icons/`.
2. Buka folder `android` di Android Studio dengan JDK 17 atau 21 dan Android SDK Platform 35.
3. Jalankan `./gradlew assembleRelease` (Windows: `gradlew.bat assembleRelease`) untuk membuat APK release **belum ditandatangani**. Agar cocok sebagai update v0.2/v0.3/v0.4, penandatanganan harus menggunakan kunci yang sama secara privat; jangan unggah kunci. Workflow GitHub hanya mempublikasikan APK yang sudah ditandatangani, bukan membangun atau menandatangani ulang.
