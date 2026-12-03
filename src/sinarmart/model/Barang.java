/*
 * Click nbfs://nbhost/SystemFileSystem/Templates/Licenses/license-default.txt to change this license
 * Click nbfs://nbhost/SystemFileSystem/Templates/Classes/Class.java to edit this template
 */
package sinarmart.model;

public class Barang {
    private final String kode;
    private String nama;
    private String kategori;
    private String satuan;
    private long hargaBeli;
    private long hargaJual;
    private int stok;
    private int stokMinimum;
    private boolean aktif;

    public Barang(String kode, String nama, String kategori, String satuan,
                  long hargaBeli, long hargaJual, int stok, int stokMinimum,
                  boolean disetujuiPemilik) {
        if (kode == null || kode.trim().isEmpty()) {
            throw new IllegalArgumentException("Kode barang wajib diisi.");
        }
        if (nama == null || nama.trim().isEmpty()) {
            throw new IllegalArgumentException("Nama barang wajib diisi.");
        }
        if (hargaBeli < 0 || hargaJual < 0) {
            throw new IllegalArgumentException("Harga tidak boleh negatif.");
        }
        // Aturan Bisnis 1: Harga jual tidak boleh < harga beli kecuali disetujui pemilik
        if (hargaJual < hargaBeli && !disetujuiPemilik) {
            throw new IllegalArgumentException(
                "Aturan 1 Ditolak: Harga jual (Rp" + hargaJual +
                ") lebih rendah dari harga beli (Rp" + hargaBeli +
                ") tanpa persetujuan pemilik."
            );
        }
        if (stok < 0 || stokMinimum < 0) {
            throw new IllegalArgumentException("Stok tidak boleh negatif.");
        }

        this.kode = kode.trim().toUpperCase();
        this.nama = nama.trim();
        this.kategori = kategori;
        this.satuan = satuan;
        this.hargaBeli = hargaBeli;
        this.hargaJual = hargaJual;
        this.stok = stok;
        this.stokMinimum = stokMinimum;
        this.aktif = true;
    }

    public boolean cekStokCukup(int jumlahDiminta) {
        return aktif && jumlahDiminta > 0 && this.stok >= jumlahDiminta;
    }

    public void kurangiStok(int jumlah) {
        if (!cekStokCukup(jumlah)) {
            throw new IllegalStateException(
                "Aturan 2 Ditolak: Stok '" + nama + "' tidak mencukupi (tersedia: " + stok + ", diminta: " + jumlah + ")."
            );
        }
        this.stok -= jumlah;
    }

    public void tambahStok(int jumlah) {
        if (jumlah <= 0) {
            throw new IllegalArgumentException("Jumlah penambahan stok harus lebih dari 0.");
        }
        this.stok += jumlah;
    }

    public boolean isStokMenipis() {
        return aktif && stok < stokMinimum;
    }

    public void perbaruiHarga(long hargaBeliBaru, long hargaJualBaru, boolean disetujuiPemilik) {
        if (hargaJualBaru < hargaBeliBaru && !disetujuiPemilik) {
            throw new IllegalArgumentException(
                "Aturan 1 Ditolak: Harga jual baru tidak boleh lebih rendah dari harga beli tanpa persetujuan pemilik."
            );
        }
        this.hargaBeli = hargaBeliBaru;
        this.hargaJual = hargaJualBaru;
    }

    public void nonaktifkan() {
        // Proses Bisnis P1: Barang yang tidak dijual lagi dinonaktifkan, bukan dihapus
        this.aktif = false;
    }

    public String getKode() { return kode; }
    public String getNama() { return nama; }
    public void setNama(String nama) { this.nama = nama; }
    public String getKategori() { return kategori; }
    public String getSatuan() { return satuan; }
    public long getHargaBeli() { return hargaBeli; }
    public long getHargaJual() { return hargaJual; }
    public int getStok() { return stok; }
    public int getStokMinimum() { return stokMinimum; }
    public void setStokMinimum(int stokMinimum) { this.stokMinimum = stokMinimum; }
    public boolean isAktif() { return aktif; }

    @Override
    public String toString() {
        return kode + " - " + nama + " (Rp" + hargaJual + " | Stok: " + stok + ")";
    }
}