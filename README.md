# 3D Voleybol Arena

Android için 3D voleybol oyunu (Kotlin, OpenGL ES 2.0).

## APK indirme
1. GitHub'da **Actions** sekmesine gir.
2. Son başarılı "Android APK Build" çalıştırmasını aç.
3. **Artifacts** bölümünden `VoleybolArena-v<sürüm>-build<no>` dosyasını indir.
4. Bir sürümü resmi olarak yayınlamak için `v<sürüm>` etiketi (ör. `v0.1.0`) push'la; APK otomatik **Releases** sayfasına eklenir.

## Sürüm artırma
1. `VERSION` dosyasını güncelle (ör. `0.2.0`).
2. `CHANGELOG.md` dosyasına yeni bölüm ekle.
3. Commit'le ve etiketi push'la: `git tag v0.2.0 && git push --tags`

## Kontroller
- Sol alttaki joystick: seçili oyuncuyu hareket ettirir.
- VUR / SERVİS: topa vurur veya servis atar (servis sırasında yön joystick ile belirlenir).
- ZIPLA: seçili oyuncu zıplar.
- OYUNCU DEĞİŞ: topa en yakın kendi oyuncunu seçer.
