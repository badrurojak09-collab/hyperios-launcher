# HyperIOS Launcher

Launcher Android yang menggabungkan tiga gaya:

- **Ikon iOS** — semua ikon aplikasi di-mask ke bentuk *squircle* (superellipse) iOS.
- **Pengaturan One UI** — kartu membulat, header bagian, switch, dan baris pilihan.
- **Gesture HyperOS** — usap ke atas membuka semua aplikasi, usap ke bawah membuka panel notifikasi, usap dari tepi layar untuk kembali.

Minimum Android 14 (API 34).

## Fitur

- Dua halaman home dengan titik halaman. Usap kiri atau kanan untuk pindah.
- Halaman kedua: jam besar, tombol cepat (Wi-Fi, Bluetooth, lampu, suara)
  dan daftar aplikasi yang sering dipakai.
- App drawer dengan pencarian, huruf A-Z, dan tab *All apps* / *Recent*.
- Tekan lama di ruang kosong untuk panel HyperOS (wallpaper, ikon, grid, pengaturan).
- Sembunyikan aplikasi dari home, drawer dan dock. Atur lagi di Settings > Hidden apps.
- Ukuran ikon: kecil, normal, besar.
- Grid home 4x5, 4x6, 5x5 atau 5x6.
- Bentuk ikon: iOS squircle, bulat, atau ikon asli.
- Wallpaper gradien (Aurora, Sunset, Ocean, Mono) atau wallpaper sistem.
- Tekan lama ikon untuk App info, Uninstall atau Hide.
- Ketuk dua kali di home untuk membuka pencarian.
- Tema gelap untuk halaman pengaturan.

## Build

Butuh JDK 17, Android SDK platform 34 dan build-tools 34.0.0.

```bash
export ANDROID_HOME=$HOME/Android/Sdk
./scripts/build.sh
```

APK hasil build: `build/HyperIOS-1.1.0.apk`.

## Pasang

1. Pasang APK di perangkat Android 14 atau lebih baru.
2. Buka **Settings > Apps > Default apps > Home app**.
3. Pilih **HyperIOS**.

## Catatan gesture

Gestur *recent apps* (usap ke atas lalu tahan) milik sistem Android, bukan milik launcher.
Launcher ini memakai gestur usap ke atas untuk drawer, usap ke bawah untuk panel
notifikasi, dan usap dari tepi untuk kembali.
