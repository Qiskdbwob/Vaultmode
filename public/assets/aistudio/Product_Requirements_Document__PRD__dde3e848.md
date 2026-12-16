# Product Requirements Document (PRD)
**Versi Dokumen:** 1.0  
**Status:** Draft Final  
**Platform Target:** Android (Minimum SDK 26 / Android 8.0, Target SDK 35 / Android 15)  
**Bahasa Pemrograman:** Kotlin  

---

## 1. Identitas Produk & Branding

### 1.1. Rekomendasi Nama Aplikasi
* **Nama Utama (Rekomendasi): VaultMode** *(atau **PinjamAman** untuk nuansa lokal)*
  * **Alasan:** Singkat, mudah diingat, langsung menggambarkan fungsi aplikasi sebagai "brankas" sementara saat perangkat dipinjamkan tanpa terdengar seperti aplikasi mata-mata atau *malware*.
* **Alternatif Nama:**
  1. **GuestShield** — Menekankan aspek perlindungan saat perangkat berada di mode tamu/teman.
  2. **KunciTamu** — Jelas, lugas, dan langsung dipahami pengguna berbahasa Indonesia.
  3. **SafeHand** — Menggambarkan rasa aman saat ponsel berpindah tangan.

### 1.2. Konsep Desain Logo & Ikon Aplikasi
* **Bentuk Dasar (*Adaptive Icon*):** Perisai (*Shield*) bersudut membulat dengan siluet lubang kunci (*Keyhole*) atau gembok minimalis di bagian tengah.
* **Elemen Visual Tambahan:** Dua garis melengkung halus di sisi luar perisai yang melambangkan isolasi/batas akses (*sandbox*) serta gelombang sinkronisasi waktu (TOTP).
* **Palet Warna:**
  * **Primary Color:** *Deep Slate Navy* (`#1E293B`) — Memberikan kesan kokoh, privat, dan profesional.
  * **Accent Color:** *Emerald Teal* (`#10B981`) — Menandakan status aman/terlindungi saat mode terbatas aktif.
  * **Warning/Lock State:** *Amber Coral* (`#F59E0B`) — Digunakan sebagai indikator visual pada *status bar* atau notifikasi layanan saat mode pembatasan sedang berjalan.

---

## 2. Ringkasan Eksekutif & Tujuan Produk

### 2.1. Latar Belakang Masalah
Saat meminjamkan ponsel pribadi kepada teman atau kerabat (misalnya untuk bermain *game*, menonton video, atau melakukan panggilan), pemilik perangkat sering kali khawatir peminjam membuka aplikasi sensitif (galeri, pesan pribadi, perbankan) atau mengubah pengaturan sistem. Mengaktifkan izin *Accessibility Service* pada aplikasi pengunci pihak ketiga sering kali diblokir oleh kebijakan *Restricted Settings* pada Android 13 ke atas dan memicu peringatan keamanan agresif dari sistem.

### 2.2. Solusi Produk
**VaultMode** adalah aplikasi pembatas hak akses berbasis **Arsitektur Hibrida (Custom Launcher + Overlay + UsageStats Watchdog)** yang berjalan **100% tanpa izin Accessibility Service** dan **tanpa akses Root**. 

Aplikasi ini memungkinkan pemilik perangkat menentukan daftar putih (*whitelist*) aplikasi yang boleh diakses selama perangkat dipinjam, mengunci akses ke Pengaturan Sistem (`com.android.settings`), serta dilengkapi sistem pemulihan berlapis (**Biometrik Lokal + TOTP Offline**) agar pemilik perangkat tidak pernah terkunci keluar akibat lupa sandi maupun *bug* antarmuka.

---

## 3. Arsitektur Teknis (Non-Accessibility)

Aplikasi menggunakan **Tiga Lapisan Pertahanan** yang bekerja secara simultan saat Mode Terbatas diaktifkan:

### 3.1. Lapisan 1: Custom Launcher (Kontrol Tampilan & Whitelist)
* Aplikasi mendaftarkan `Intent.CATEGORY_HOME` dan `Intent.CATEGORY_DEFAULT` di dalam `AndroidManifest.xml`.
* Saat mode terbatas aktif, aplikasi bertindak sebagai layar utama (*Home Screen*) sementara.
* Layar utama hanya merender ikon aplikasi yang masuk dalam daftar *whitelist* pemilik, ditambah satu tombol akses khusus **"Keluar Mode Terbatas"**.
* Menekan tombol *Home* atau melakukan gestur navigasi pulang akan selalu mengarahkan layar kembali ke *Launcher* VaultMode.

### 3.2. Lapisan 2: Status Bar Shield (Overlay Pelindung Atas)
* Menjalankan *Foreground Service* yang memasang jendela transparan melalui `WindowManager` (`TYPE_APPLICATION_OVERLAY`) tepat di area *Status Bar* bagian paling atas layar (tinggi menyesuaikan `status_bar_height` sistem, sekitar `24dp`–`36dp`).
* Mencegah peminjam menarik bilah notifikasi (*Notification Shade*) dan *Quick Settings* untuk mengakses ikon Pengaturan atau mematikan koneksi/layanan.

### 3.3. Lapisan 3: Watchdog Service (`UsageStatsManager` + Lock Overlay)
* *Foreground Service* memantau transisi aplikasi di latar depan secara berkala (interval `300 ms`) menggunakan `UsageStatsManager.queryEvents()`.
* Jika terdeteksi *event* `ACTIVITY_RESUMED` / `MOVE_TO_FOREGROUND` dari paket aplikasi yang **tidak** terdaftar di *whitelist* (terutama `com.android.settings`, *Launcher* bawaan HP, *Package Installer*, atau asisten suara), layanan segera memunculkan layar kunci penuh (*Full-Screen Lock Overlay*) di atas aplikasi tersebut.

---

## 4. Spesifikasi Fungsional

### 4.1. Manajemen Profil & Whitelist Aplikasi
* **Daftar Aplikasi Terpasang:** Menampilkan seluruh aplikasi pengguna yang terpasang beserta kotak centang (*checkbox*) untuk memilih aplikasi yang diizinkan.
* **Preset Profil Cepat (Opsional):** Pengguna dapat menyimpan profil pilihan (misal: *Mode Gaming*, *Mode Nonton*, *Mode Anak*) agar tidak perlu memilih ulang aplikasi setiap kali meminjamkan ponsel.
* **Blokir Otomatis Aplikasi Sistem Sensitif:** Aplikasi seperti *Settings*, *File Manager*, *Play Store*, dan *Launcher* bawaan dikunci secara *default* dan diberi peringatan khusus jika pengguna mencoba memasukkannya ke *whitelist*.

### 4.2. Mekanisme Autentikasi & Keamanan Berlapis
Sistem autentikasi dibagi menjadi kunci utama dan dua jalur pemulihan darurat:

1. **Kunci Utama (PIN / Pola):**
   * Pengguna mengatur PIN (4–6 digit) atau Pola (*Pattern*) saat pertama kali menggunakan aplikasi.
   * Hash PIN/Pola disimpan menggunakan algoritma `PBKDF2WithHmacSHA256` atau `Argon2` di dalam `EncryptedSharedPreferences`.
2. **Pemulihan Lapis 1 — Biometrik Lokal (`BiometricPrompt`):**
   * Tersedia tombol *"Gunakan Sidik Jari / Wajah"* pada layar kunci.
   * Memanfaatkan AndroidX `BiometricPrompt` (`BIOMETRIC_STRONG`) yang terhubung langsung dengan *Keystore* perangkat keras ponsel.
   * Berfungsi secara *offline* sebagai jalur cepat jika pemilik lupa PIN atau ingin membuka kunci dengan cepat.
3. **Pemulihan Lapis 2 — TOTP Offline (Pembuka Jarak Jauh / Perangkat Kedua):**
   * Menggunakan standar **RFC 6238 (Time-based One-Time Password)** dengan algoritma `HMAC-SHA1`, panjang 6 digit, dan interval waktu 30 detik.
   * **Proses Pairing:** Pada menu Pengaturan Aplikasi, pemilik memindai *QR Code* (`otpauth://totp/...`) menggunakan aplikasi Authenticator (seperti Aegis, Ente Auth, atau Google Authenticator) di ponsel kedua. Setelah terverifikasi, tampilan *QR Code* disembunyikan dari aplikasi utama.
   * **Proses Verifikasi:** Pemilik menekan opsi *"Kode Darurat (TOTP)"* di layar kunci dan memasukkan 6 digit kode yang tampil di ponsel kedua. Sistem memvalidasi kode dengan toleransi pergeseran waktu $\pm 1$ langkah ($\pm 30$ detik) untuk mengantisipasi perbedaan jam antar perangkat.

### 4.3. Fitur Anti-Lockout (Pencegahan Terkunci Permanen)
* **Auto-Expire Timer:** Pemilik dapat mengatur batas waktu aktif maksimal (misalnya: 30 menit, 1 jam, 2 jam, atau tanpa batas). Jika waktu habis, mode terbatas otomatis nonaktif dan layanan berhenti.
* **Cooldown Anti Brute-Force:** Jika PIN atau kode TOTP salah dimasukkan sebanyak 3 kali berturut-turut, kolom input terkunci selama 30 detik (meningkat secara eksponensial jika terus gagal).
* **Kompatibilitas Safe Mode Android:** Aplikasi tidak memodifikasi partisi sistem sehingga jika terjadi *bug* UI fatal, pemilik tetap dapat me-*restart* ponsel ke *Safe Mode* bawaan Android untuk menonaktifkan aplikasi sementara.

---

## 5. Penanganan Celah Keamanan (*Edge Cases*)

| Skenario Celah | Dampak Potensial | Mitigasi Teknis |
| :--- | :--- | :--- |
| **Ponsel Di-restart oleh Peminjam** | Layanan latar belakang berhenti dan ponsel kembali ke *Launcher* bawaan. | Menyimpan status `is_restricted_active = true` secara persisten. Mendaftarkan `BroadcastReceiver` untuk `ACTION_BOOT_COMPLETED` guna langsung menjalankan kembali *Watchdog Service* dan layar kunci saat perangkat menyala. |
| **Membuka Settings via Recent Apps** | Peminjam membuka *Settings* dari riwayat aplikasi yang dibuka sebelum mode aktif. | *Watchdog* langsung mendeteksi paket `com.android.settings` saat jendela aplikasi berpindah ke *foreground* dan langsung menutupinya dengan layar kunci. |
| **Perintah Suara (Google Assistant / Gemini)** | Peminjam menahan tombol daya untuk menyuruh asisten membuka Pengaturan. | Memasukkan paket asisten digital (`com.google.android.googlequicksearchbox`) ke dalam daftar pantau *Watchdog* untuk langsung diblokir selama mode terbatas. |
| **Split Screen / Picture-in-Picture** | Peminjam membelah layar untuk membuka dua aplikasi sekaligus. | Mendeteksi status *multi-window* atau jendela sekunder melalui `UsageStatsManager` dan memblokir jika salah satu paket tidak berada dalam *whitelist*. |
| **Pembunuhan Proses oleh Battery Saver** | Sistem OS mematikan *Foreground Service* saat RAM penuh. | Meminta pengecualian optimasi baterai (`ACTION_REQUEST_IGNORE_BATTERY_OPTIMIZATIONS`) saat konfigurasi awal dan menampilkan notifikasi permanen (*ongoing notification*) berprioritas tinggi. |

---

## 6. Izin Sistem yang Dibutuhkan (`AndroidManifest.xml`)

Aplikasi hanya meminta izin standar Android yang sah dan transparan tanpa menggunakan *Accessibility Service*:

1. `android.permission.SYSTEM_ALERT_WINDOW` — Menampilkan pelindung *Status Bar* dan layar kunci PIN/TOTP di atas aplikasi lain.
2. `android.permission.PACKAGE_USAGE_STATS` — Mendeteksi perpindahan aplikasi di layar secara berkala melalui *Watchdog*.
3. `android.permission.FOREGROUND_SERVICE` & `FOREGROUND_SERVICE_SPECIAL_USE` — Menjaga layanan pemantau tetap berjalan stabil selama mode terbatas aktif.
4. `android.permission.USE_BIOMETRIC` — Autentikasi pemulihan menggunakan sidik jari atau pengenalan wajah.
5. `android.permission.RECEIVE_BOOT_COMPLETED` — Memulihkan status penguncian secara otomatis jika perangkat di-*restart*.
6. `android.permission.REQUEST_IGNORE_BATTERY_OPTIMIZATIONS` — Mencegah sistem menghentikan layanan secara paksa di latar belakang.

---

## 7. Alur Penggunaan (User Flow)

### 7.1. Konfigurasi Awal (First-Time Setup)
1. Pengguna membuka **VaultMode** dan membuat **PIN/Pola Utama**.
2. Pengguna mengaktifkan opsi **Biometrik** (jika didukung perangkat).
3. Pengguna mengatur **Kunci Pemulihan TOTP**: aplikasi menampilkan *QR Code* $\rightarrow$ pengguna memindai dengan ponsel kedua $\rightarrow$ pengguna memasukkan 1 kode valid untuk konfirmasi bahwa sinkronisasi berhasil.
4. Panduan izin langkah demi langkah (*Permission Wizard*) untuk mengaktifkan izin *Usage Access*, *Display Over Other Apps*, dan pengecualian baterai.

### 7.2. Mengaktifkan Mode Terbatas
1. Pengguna mencentang aplikasi yang diizinkan (misal: *YouTube* dan *Mobile Legends*).
2. Pengguna memilih durasi otomatis (opsional, misal: *1 Jam*).
3. Pengguna menekan tombol **"Aktifkan Mode Terbatas"**.
4. Sistem meminta pengguna memilih **VaultMode** sebagai *Default Home App* (jika belum disetel).
5. Layanan *Status Bar Shield* dan *Watchdog* aktif. Tampilan layar berubah menjadi *Launcher* minimalis yang hanya memuat dua ikon aplikasi pilihan tersebut.

### 7.3. Menonaktifkan Mode Terbatas
1. Pengguna menekan tombol **"Keluar Mode"** di sudut layar *Launcher*.
2. Layar autentikasi muncul menampilkan input **PIN/Pola**, ikon **Sidik Jari**, dan tombol kecil **"Gunakan Kode TOTP"**.
3. Setelah salah satu metode terverifikasi valid:
   * *Foreground Service* dihentikan (*Status Bar Shield* dan *Watchdog* mati).
   * Aplikasi memicu dialog pemilihan *Default Home App* agar pengguna dapat mengembalikan *Launcher* ke bawaan ponsel dengan satu ketukan.

---

## 8. Rencana Pengembangan Bertahap (Roadmap)

* **Fase 1 (MVP - Core Security & Launcher):**
  * Pembuatan UI *Custom Launcher* sederhana dengan filter *whitelist*.
  * Implementasi *Status Bar Overlay* dan *Watchdog* berbasis `UsageStatsManager`.
  * Sistem kunci PIN lokal + `BiometricPrompt`.
* **Fase 2 (TOTP & Ketahanan Sistem):**
  * Implementasi generator *Secret Key* Base32, tampilan *QR Code*, dan verifikator TOTP RFC 6238.
  * Penambahan *Auto-Expire Timer*, *Boot Receiver*, dan penyimpanan terenkripsi (`EncryptedSharedPreferences`).
* **Fase 3 (Polesan UI/UX & Profil):**
  * Pembuatan *Permission Onboarding Wizard* yang ramah pengguna.
  * Fitur penyimpanan profil *whitelist* (Profil Gaming, Profil Anak, Profil Tamu).