# Arif Mika (fork)

Fork pribadi dari [wangzan101/Mika](https://github.com/wangzan101/Mika)
(Apache License 2.0; lihat `LICENSE` dan `NOTICE` yang tetap utuh).

Tujuan fork: menambah mode Direct Control via MCP supaya Muse
(Renggy Agent) bisa mengontrol HP Arif langsung melalui tool Mika,
tanpa model AI di dalam Mika. Fitur upstream tidak dibuang.

Perubahan Tahap 1 (identitas fork saja, tanpa fitur baru):

- `applicationId` menjadi `com.arifrenggy.mika` (install berdampingan
  dengan Mika upstream). Namespace kode tetap `com.wangzan101.mika`,
  jadi nama kelas, action string internal, dan helper class tidak berubah.
  Provider authority sudah memakai `${applicationId}` dari upstream.
- Label aplikasi menjadi "Arif Mika" (`app_name`).
- Nama pairing adb mengikuti applicationId fork.
- Cek update mengarah ke repo fork ini, bukan rilis upstream.
- Workflow `.github/workflows/arif-mika-apk.yml` membangun APK release
  dan menandatanganinya dengan keystore fork dari Actions secret.

Upstream base: commit 5215a43.
