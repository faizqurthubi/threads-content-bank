# Yukcation Threads Bank — APK Android uji

## Status

`Yukcation-Threads-UJI-v0.3.apk` adalah **APK debug untuk pengujian**, bukan rilis final. Versi ini menambahkan konfirmasi dan animasi di Dijadwalkan/Selesai, serta mengunci tombol Sudah Tayang sampai waktu Postingan Pertama tiba. APK versi sebelumnya disimpan untuk kemungkinan rollback. Proyek Kotlin dikompilasi dengan `assembleDebug` dan tanda tangan APK diverifikasi. Antarmuka penyimpanan juga diuji dengan simulasi di Chromium, **tetapi APK dan pemilih folder belum diuji pada emulator atau HP Android nyata**. Gunakan data contoh, bukan satu-satunya salinan data penting.

APK ini membutuhkan Android 8.0 atau lebih baru (API 26). Penampil dashboard adalah WebView yang memuat aset lokal; tautan keluar dibuka di browser. Fitur posting ke Threads tetap manual.

## Penting jika sudah memasang versi uji sebelumnya

Versi 0.3 dan 0.2 menggunakan tanda tangan debug yang sama sehingga 0.3 dapat dipasang sebagai pembaruan dari 0.2. Versi 0.1 (`Yukcation-Threads-UJI-debug.apk`) ditandatangani dengan kunci berbeda dan tidak dapat langsung diperbarui ke 0.3. **Sebelum menghapus versi sebelumnya**, ekspor backup JSON lewat Lainnya dan pastikan file backup tersimpan di lokasi aman. Setelah itu, hapus aplikasi lama, pasang v0.3, pilih ulang folder lokal, lalu periksa data. Jika diperlukan, impor backup JSON. Jangan mengandalkan folder lokal sebagai satu-satunya salinan.

Kunci debug untuk versi 0.2 dan 0.3 tersimpan di `.debug/debug.keystore` agar build debug berikutnya bisa menggunakan identitas yang sama selama file itu dipertahankan. File ini diabaikan Git dan hanya untuk pengujian; jangan gunakan atau publikasikan sebagai kunci rilis.

## Mencoba APK

1. Unduh APK uji ke HP dan pasang. Android mungkin meminta izin pemasangan dari aplikasi yang mengunduh file. Izin tersebut bisa dimatikan lagi sesudahnya.
2. Saat diminta pilih folder, buat/pilih subfolder penyimpanan internal seperti `Documents/Yukcation-Threads/`, lalu berikan izin baca/tulis. Pemilih Android dan nama tampilan bisa berbeda menurut perangkat. Aplikasi saat ini hanya menerima provider penyimpanan eksternal bawaan Android, bukan provider Google Drive.
3. Jika folder kosong, gunakan tombol muat 42 kartu contoh. Untuk data browser, ekspor backup JSON dari browser kemudian impor melalui menu Lainnya di aplikasi. Jangan mengganti backup asli selama pengujian.
4. Atur tanggal mulai Hari 1. Tombol Sudah Tayang aktif saat waktu posting pertama tiba, menggunakan jam perangkat dan zona WIB; tanpa tanggal mulai tombol tetap nonaktif. Uji perubahan status lalu tutup dan buka kembali aplikasi; pastikan status dan isi tetap ada. Uji tambah, ubah, hapus, ekspor dan impor backup serta cabut izin folder. Bila gagal simpan, jangan tutup aplikasi sebelum mengekspor backup atau memperbaiki akses dan menekan Coba simpan.
5. Laporkan pesan kesalahan dan model/versi Android. Folder yang dipilih tidak boleh diubah sembarangan oleh aplikasi lain saat aplikasi terbuka.

## Cara penyimpanan lokal

Aplikasi mencoba menyimpan ke folder yang dipilih dengan dua file snapshot (`threads-bank-a.json` dan `threads-bank-b.json`), revisi, serta checksum. Snapshot sebelumnya dipertahankan saat menulis versi berikutnya; penulisan baru dibaca kembali dan diverifikasi. Folder kosong tidak menghapus penyimpanan lain. Jika data rusak atau akses tidak tersedia, aplikasi tidak menganggapnya data kosong dan tidak menimpa kedua snapshot. Jika kedua snapshot tidak bisa dibuka, pilih folder kosong lain dan impor backup JSON yang diekspor sebelumnya; jangan hapus file lama sebelum punya salinan aman.

Jika penyimpanan gagal, perubahan terakhir hanya ada dalam memori sampai berhasil disimpan atau diekspor dan dapat hilang jika proses/aplikasi ditutup. Jika memilih folder lain, data folder lama tidak dipindahkan otomatis. Perubahan eksternal yang terdeteksi perlu diselesaikan dengan mengekspor perubahan dalam memori dan membuka ulang aplikasi. Backup JSON secara berkala tetap diperlukan. File folder ini tidak dienkripsi oleh aplikasi.

## Google Drive dan rilis

Upload dan update file yang sama secara langsung di Google Drive **belum diimplementasikan**. Dialog ekspor sistem hanya menyimpan file ke lokasi yang dipilih; jangan anggap sebagai sinkronisasi atau update file Drive otomatis.

Sebelum rilis: implementasikan autentikasi dan OAuth Google, scope minimal, penyimpanan ID backup Drive, deteksi konflik sebelum update, serta uji tanpa internet dan izin yang dicabut. Tambahkan pengujian perangkat nyata untuk folder, snapshot, pemulihan, impor/ekspor, aplikasi ditutup paksa, dan upgrade. Untuk distribusi, buat APK rilis dengan kunci penandatanganan yang disimpan aman dan tidak dimasukkan ke repositori.

APK ini memakai kunci debug, bukan kunci rilis. Versi berikutnya bisa diperbarui langsung hanya jika memakai kunci debug yang sama; ekspor cadangan JSON sebelum mengganti atau menghapus instalasi.

## Build dari sumber

1. Biarkan folder `android/` berada di dalam `threads-dashboard/`, sejajar dengan `index.html`, `seed.json`, `fonts/`, dan `icons/`.
2. Buka `threads-dashboard/android` di Android Studio dengan JDK 17 atau 21 dan Android SDK Platform 35.
3. Jalankan `./gradlew assembleDebug` (Windows `gradlew.bat assembleDebug`). Hasil build ada di `app/build/outputs/apk/debug/`.
