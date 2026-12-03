# Toko Sinar Mart — Aplikasi Point of Sale (POS) Desktop (Offline-to-Online)

Aplikasi kasir (*Point of Sale*) desktop berbasis **Java Swing** yang dirancang untuk menggantikan pencatatan manual pada studi kasus **Toko Sinar Mart** (Sumatif Akhir Semester Ganjil 2026/2027 — Pemrograman Berbasis Teks dan Grafis). Aplikasi ini menerapkan pemrograman berorientasi objek (OOP) murni dengan pemisahan logika bisnis dari antarmuka grafis, validasi aturan bisnis toko, serta mekanisme sinkronisasi **Offline-to-Online** yang mencegah duplikasi transaksi (*idempotent*).

---

## Identitas Pengembang

* **Nama Lengkap** : Randika Fauzy Atmataruna
* **Kelas** : XI RPL (Rekayasa Perangkat Lunak)
* **Sekolah** : SMK Bina Informatika Bintaro
* **Mata Pelajaran** : Pemrograman Berbasis Teks dan Grafis (PBTG)
* **Guru Pengampu** : Nia Adiyanti, S.Kom.
* **Repositori GitHub** : [https://github.com/Knalpotresinkt/TokoSinarMartPOS](https://github.com/Knalpotresinkt/TokoSinarMartPOS)

---

## Fitur Utama & Aturan Bisnis

1. **Manajemen Shift Kasir (Aturan 9)**: Kasir membuka shift dengan mengisi modal awal laci kas. Satu kasir hanya diizinkan memiliki satu shift aktif pada satu waktu.
2. **Katalog & Validasi Stok (Aturan 1, 2, 8)**: Pencarian barang berdasarkan kode atau nama, peringatan otomatis untuk barang dengan stok di bawah batas minimum, serta penolakan transaksi jika stok tidak mencukupi.
3. **Perhitungan Transaksi & Diskon Otomatis (Aturan 3 & 5)**:
   * Penomoran transaksi otomatis dan berurutan dengan format `TRX-yyyymmdd-nnnn`.
   * Diskon otomatis **5%** diberikan **hanya jika subtotal belanja lebih dari Rp100.000** (belanja tepat Rp100.000 tidak mendapatkan diskon).
4. **Multi-Metode Pembayaran & Validasi Tunai (Aturan 4)**: Mendukung pembayaran **Tunai**, **QRIS**, dan **Transfer Bank**. Pembayaran tunai di bawah total tagihan otomatis ditolak; kelebihan bayar dihitung sebagai kembalian.
5. **Penguncian Transaksi Lunas & Cetak Struk (Aturan 6)**: Transaksi yang sudah lunas tidak dapat diubah atau dihapus. Struk penjualan otomatis ditampilkan pada pratinjau dan disimpan satu kali ke berkas `.txt` di folder `struk/`.
6. **Sinkronisasi Offline-to-Online Idempoten**:
   * **Mode Offline**: Transaksi lunas tetap diproses, struk tercetak satu kali, dan data disimpan ke penyimpanan lokal (`data/transaksi_lokal.json`) dengan status `MENUNGGU_KIRIM`.
   * **Mode Online**: Antrean lokal dikirim otomatis ke database server **MySQL (`sinar_mart`)**. Setiap transaksi membawa `kunciUnik` (UUID / `kunci_idempoten`) yang dibuat satu kali sehingga pengiriman ulang (*retry*)—termasuk saat respons server hilang—tidak pernah menggandakan transaksi.
7. **Tutup Shift & Rekonsiliasi Kas**: Menghitung perbandingan antara uang seharusnya (`modal awal + penjualan tunai`) dengan uang fisik di laci, menampilkan selisih, dan mengunci shift secara permanen.
8. **Retur Barang Pelanggan (Aturan 7)**: Validasi batas waktu maksimal 2 hari dari tanggal transaksi dengan persetujuan pemilik; barang layak jual dikembalikan ke stok, sedangkan barang rusak dicatat sebagai kerugian.

---

## Arsitektur Kelas & Struktur Project

```text
TokoSinarMartPOS/
├── src/
│   └── sinarmart/
│       ├── Main.java                      # Entry point aplikasi GUI
│       ├── SinarMartUnitTest.java         # 8 pengujian otomatis (unit test)
│       ├── model/
│       │   ├── Barang.java                # Entitas barang, harga, dan mutasi stok
│       │   ├── DetailTransaksi.java       # Item baris keranjang belanja
│       │   ├── Transaksi.java             # Logika subtotal, diskon 5%, validasi, & kunciUnik
│       │   ├── Pembayaran.java            # Superclass abstrak metode pembayaran
│       │   ├── PembayaranTunai.java       # Subclass validasi nominal tunai & kembalian
│       │   ├── PembayaranNonTunai.java    # Subclass pembayaran QRIS & Transfer Bank
│       │   ├── Shift.java                 # Pengelolaan buka/tutup shift & selisih laci kas
│       │   ├── Struk.java                 # Pemformatan dan penyimpanan struk .txt
│       │   └── Retur.java                 # Validasi batas waktu retur & status kelayakan
│       ├── service/
│       │   ├── PosController.java         # Orkestrasi alur transaksi, shift, dan retur
│       │   ├── AntreanKirim.java          # Manajemen antrean offline & pengiriman ulang
│       │   ├── PenyimpananLokal.java      # Persistensi transaksi lokal ke berkas JSON
│       │   └── LayananServer.java         # Koneksi JDBC ke MySQL sinar_mart & cek duplikat
│       └── ui/
│           └── MainFrame.java             # Antarmuka grafis Java Swing (tanpa logika bisnis)
├── data/                                  # Penyimpanan lokal JSON saat mode offline
├── struk/                                 # Arsip bukti struk transaksi (.txt)
├── dist/                                  # Hasil build file eksekusi TokoSinarMartPOS.jar
└── README.md
