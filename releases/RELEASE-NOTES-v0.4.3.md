## Threads Content Bank 0.4.3

Versi ini adalah hasil audit UX dan keamanan menyeluruh atas dashboard, dikerjakan dan diverifikasi dengan uji regresi baru (`tests/audit-v0.4.3.js`) serta screenshot perbandingan.

**Keamanan**

- Celah XSS tersimpan lewat `id` kartu impor ditutup: semua `data-id` di kartu kini di-escape, dan id kartu divalidasi mengikuti pola resmi aplikasi saat impor maupun saat data dimuat — id di luar pola atau duplikat diganti id baru. Backup JSON dari sumber lain tidak lagi bisa menyisipkan atribut handler ke tombol kartu.

**Perbaikan tampilan dan alur**

- Blok "Postingan Pertama" dan "Balasan 1" kini menampilkan pratinjau 2 baris teks (sebelumnya harus membuka akordeon dulu untuk memeriksa isi sebelum menyalin). Akordeon berganti judul "Lihat isi lengkap". Kartu menjadi sedikit lebih tinggi (±86px) sebagai biaya ruangnya.
- Filter aktif terlihat jelas: tombol berubah menjadi gaya putih-teks hitam seperti tombol "Tambah Manual", lengkap dengan label filter dan badge jumlah, dan tombol Reset muncul di toolbar selama filter aktif.
- Chip produk di modal Filter kini memiliki petunjuk gulir (tepi memudar + scroll-snap), tidak terpotong diam-diam di layar sempit.
- Tab Bank/Dijadwalkan/Selesai memiliki status ARIA (`role="tab"` + `aria-selected`) untuk pembaca layar.
- Label hitung mundur jujur: "Tanggal belum diatur" saat tanggal mulai memang kosong.
- Subjudul merek dihitung dari data aktif, tidak lagi angka hardcode.
- Fokus awal modal masuk ke field pertama, bukan tombol tutup.
- Kode mati `renderNotes()` di halaman utama dihapus (catatan modal Pengaturan tetap tampil); tampilan tidak berubah.
- Hitungan tab Selesai kini konsisten dengan filter arsip, dan status kosongnya membedakan "belum ada yang selesai" dari "semua yang selesai sedang terarsip".
- Timer hitung mundur hanya berjalan saat halaman terlihat dan tab terkait aktif — lebih hemat baterai.
- Tautan hasil `linkify` tidak lagi menelan tanda baca di akhir URL.
- Toast "Versi baru tersedia — Muat ulang" saat service worker menemukan versi baru: selesai di kode, tetapi alur runtime-nya belum terverifikasi di perangkat/hosting nyata (pendaftaran service worker tidak dapat diuji di lingkungan audit).

APK release non-debuggable menggunakan sertifikat yang sama dengan v0.4.2 dan versionCode lebih tinggi (7), sehingga seharusnya dapat dipasang sebagai pembaruan tanpa menghapus aplikasi. Ekspor backup JSON sebelum memperbarui. Di lingkungan rilis ini APK disusun dengan toolchain Android resmi (aapt2, kotlinc, d8) tanpa Gradle; tanda tangan, nomor versi, daftar komponen manifest, dan isi paket sudah diperiksa terhadap v0.4.2. APK belum diuji pada HP Android nyata sehingga instalasi pembaruan masih perlu diverifikasi di perangkat.

Penandatanganan masih memakai kunci debug lama untuk menjaga kompatibilitas, tidak ideal untuk distribusi publik atau Play Store. Upload/update Google Drive langsung dari aplikasi belum tersedia.
