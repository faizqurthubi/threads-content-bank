# Bukti perbaikan audit visual v0.4.0

Uji menggunakan data seed contoh (bukan data pengguna), Chromium headless, locale Indonesia dan zona Asia/Jakarta. Pengujian viewport 360×780 dan 1280×800, tanpa emulasi WebView/Android. Tidak ada error JavaScript selama alur uji. Script pemeriksaan berada di `tests/audit-v0.4.1.js`.

- `pengaturan-360.png`: peringatan backup terlihat dan toast di bawah modal.
- `filter-hari-360.png`: chip Hari ditata grid, tidak terpotong/scroll horizontal.
- `dijadwalkan-360.png`: hari dan tanggal lengkap, status lewat jam tayang dan aksi.
- `desktop-1280.png`: tiga kolom dan jumlah 39 / 1 / 2 dalam skenario uji.

Pemeriksaan programatik: satu isi utas terbuka saat berganti kartu, tetap terbuka saat hasil pencarian memuat ulang, tombol siap menggantikan checkbox dengan modal konfirmasi, copy memberi teks Tersalin dan toast sukses, toast dibatasi dua dengan penggabungan pesan sama, tanggal tidak tersedia diberi label, tombol belum waktunya nonaktif dan ber-opacity 1, tanggal & chip pada tiga halaman, modal pengaturan terlihat, status berubah setelah konfirmasi, aksi kosong kembali ke Bank, dan tidak ada overflow horizontal 360px. Build `assembleRelease` dan lint vital berhasil. `apksigner` menunjukkan sertifikat sama dengan v0.4.0, package tetap `com.yukcation.threadsbank`, versionCode 5, dan APK non-debuggable.

Pengujian ini **bukan** bukti perilaku pada HP Android: animasi, instalasi update, penyimpanan folder dan alur pengguna perlu diuji pada perangkat nyata. Cadangkan JSON sebelum instalasi.
