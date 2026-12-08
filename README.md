# EventNote

Aplikasi Android pencatat agenda/acara (Kotlin, XML + Material 3, MVVM sederhana, Room).
Dibuat untuk UAS Mobile Programming.

## Tema desain: Organisasi Profesional 3D
- Palet navy korporat dengan **gradasi** (header, tombol utama, FAB, latar layar, garis aksen kartu). Ada varian mode gelap.
- **Kedalaman 3D**: elevasi dan bayangan berwarna navy, kartu form yang mengambang menumpuk di atas header, avatar dan logo timbul, bottom navigation melayang.
- **Interaksi 3D**: tombol, kartu, dan FAB "tertekan" saat disentuh (`res/animator/press_3d.xml`); kartu agenda masuk dengan efek jatuh miring berperspektif (`EventAdapter.animateEntrance`).
- **Performa**: semua efek memakai properti yang dirender GPU (elevation, alpha, translation, rotationX, scale). Tidak memakai blur, `RenderEffect`, OpenGL, atau gambar bitmap, jadi tetap mulus (60 fps atau lebih) di perangkat menengah.
- Warna dan gradasi diatur di `res/values/colors.xml` (dan `values-night`); bentuk gradasi di `res/drawable/bg_*.xml`.

## Cara menjalankan
1. Buka folder ini di **Android Studio** (Koala / Ladybug atau lebih baru), tunggu Gradle sync selesai.
   (JDK 17 sudah termasuk di Android Studio. Gradle 8.7 akan diunduh otomatis.)
2. Pilih emulator/perangkat (Android 8.0 / API 26 ke atas) lalu tekan **Run**.

## Pemetaan ke checklist soal
| No | Fitur | Implementasi |
|----|-------|--------------|
| 1 | Autentikasi | `LoginActivity`, `RegisterActivity`, sesi di `SessionManager`, logout di tab Profil, hash kata sandi PBKDF2 |
| 2 | CRUD + persisten | Entitas `Event` (judul, deskripsi, kategori, lokasi, tanggal-waktu, pengingat) di **Room**; Create/Update di `EventFormActivity`, Read di RecyclerView, Delete dengan dialog konfirmasi |
| 3 | Pencarian/filter | `SearchView` (judul/lokasi) + filter kategori (ChipGroup); pesan "Acara tidak ditemukan" |
| 4 | Detail + navigasi | Login, Register, Daftar, Detail, Form, Profil (6 layar); `BottomNavigationView`; ViewModel menjaga data saat rotasi |
| 5 | Integrasi | **Notifikasi lokal terjadwal** (WorkManager, izin `POST_NOTIFICATIONS` runtime, tetap normal bila ditolak) + tombol buka lokasi di aplikasi peta |
| 6 | UI/UX | Material 3, ConstraintLayout, dp/sp, loading/empty/error state, mode gelap (bonus), semua teks di `strings.xml` |
| 7 | Validasi | Semua form divalidasi (kosong, format email, panjang, tanggal/waktu, pengingat di masa lalu) |
| 8 | Deployment | Lihat di bawah |

## Build signed APK
1. Android Studio: **Build > Generate Signed App Bundle / APK > APK**, buat keystore baru, simpan di tempat aman.
   Atau lewat file `keystore.properties` di folder root (sudah di-`.gitignore`):
   ```
   storeFile=eventnote.jks
   storePassword=...
   keyAlias=eventnote
   keyPassword=...
   ```
   lalu jalankan `./gradlew assembleRelease`.
2. Hasil: `app/build/outputs/apk/release/app-release.apk`.

## Distribusi
- **GitHub Releases**: push proyek ke GitHub, buka *Releases > Draft a new release*, lampirkan `app-release.apk`. Link unduhnya dikumpulkan.
- Atau **Firebase App Distribution**: unggah APK di konsol Firebase dan undang penguji.

Jangan commit file `.jks` atau `keystore.properties`.
