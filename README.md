# Zero Donghua — Cinematic Liquid Glass (v0.3.0)

Aplikasi Android native Kotlin + Jetpack Compose dengan beranda Cinematic Premium, tema Dark Liquid Glass, floating glass navigation, animasi transisi halus, serta antarmuka Bahasa Indonesia.

## Implementasi
- **Katalog live AniList GraphQL**: mengambil metadata publik untuk judul asal China (donghua) dan Jepang (anime).
- Poster dan cover dari image URL yang disediakan AniList, dimuat dengan Coil.
- Pencarian katalog lokal berdasarkan judul dan genre.
- Favorit dan riwayat tontonan disimpan lokal dengan Android SharedPreferences.
- Detail judul, status negara asal, genre, jumlah episode metadata, dan skor AniList.
- Navigasi floating glass, hero cinematic, ambient glow, shimmer, press-scale, dan animated screen transitions.
- Katalog demo tetap ditampilkan bila jaringan/API tidak tersedia.

## API dan batasan penting
- Endpoint katalog: `https://graphql.anilist.co`.
- API publik AniList menyediakan **metadata**, bukan file video, stream HLS/DASH, atau subtitle.
- Karena itu tombol pada detail saat ini menyimpan judul ke riwayat dan menampilkan mini-player UI demo; belum memutar video sungguhan.
- Streaming HD dan subtitle Indonesia baru dapat diaktifkan jika tersedia penyedia video yang mengizinkan distribusi, lengkap dengan URL manifest dan track subtitle.
- Jangan memakai URL stream hasil scraping atau konten tanpa izin.

## Menjalankan
1. Buka folder project di Android Studio versi terbaru.
2. Lakukan Gradle Sync (butuh koneksi internet untuk mengunduh dependensi).
3. Jalankan aplikasi pada emulator/perangkat Android.
4. Untuk APK: **Build > Build Bundle(s) / APK(s) > Build APK(s)**.

## Teknologi
- Kotlin, Jetpack Compose, Material 3
- Coil Compose untuk poster
- Kotlin Coroutines untuk request jaringan di background
- AniList GraphQL melalui HTTPS
- SharedPreferences untuk favorit dan riwayat lokal

## Versi
- `versionCode`: 3
- `versionName`: 0.3.0
- `applicationId`: `com.zerodonghua.app`
