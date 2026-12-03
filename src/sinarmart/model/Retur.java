/*
 * Click nbfs://nbhost/SystemFileSystem/Templates/Licenses/license-default.txt to change this license
 * Click nbfs://nbhost/SystemFileSystem/Templates/Classes/Class.java to edit this template
 */
package sinarmart.model;

import java.time.LocalDateTime;
import java.time.temporal.ChronoUnit;

public class Retur {
    private final String nomorRetur;
    private final String nomorTransaksiAsal;
    private final Barang barang;
    private final int jumlah;
    private final boolean layakJual;
    private final long nominalPengembalian;
    private final long nilaiKerugian;
    private final LocalDateTime waktuRetur;

    public Retur(String nomorRetur, Transaksi transaksiAsal, Barang barang,
                 int jumlah, boolean layakJual, boolean disetujuiPemilik,
                 LocalDateTime waktuRetur) {
        if (!disetujuiPemilik) {
            throw new IllegalArgumentException("Proses Bisnis P5: Retur wajib disetujui pemilik.");
        }
        if (transaksiAsal == null || !transaksiAsal.isLunas()) {
            throw new IllegalArgumentException("Aturan 7 Ditolak: Nomor transaksi tidak ditemukan atau belum lunas.");
        }

        LocalDateTime waktu = (waktuRetur != null) ? waktuRetur : LocalDateTime.now();
        // Aturan Bisnis 7: Retur maksimal 2 hari setelah pembelian
        long selisihHari = ChronoUnit.DAYS.between(
            transaksiAsal.getWaktuTransaksi().toLocalDate(),
            waktu.toLocalDate()
        );
        if (selisihHari > 2 || selisihHari < 0) {
            throw new IllegalArgumentException(
                "Aturan 7 Ditolak: Batas retur maksimal 2 hari setelah pembelian (selisih: " + selisihHari + " hari)."
            );
        }

        DetailTransaksi detailCocok = null;
        for (DetailTransaksi d : transaksiAsal.getDaftarDetail()) {
            if (d.getBarang().getKode().equals(barang.getKode())) {
                detailCocok = d;
                break;
            }
        }
        if (detailCocok == null || jumlah <= 0 || jumlah > detailCocok.getJumlah()) {
            throw new IllegalArgumentException("Jumlah atau jenis barang retur tidak sesuai struk transaksi.");
        }

        this.nomorRetur = nomorRetur;
        this.nomorTransaksiAsal = transaksiAsal.getNomorTransaksi();
        this.barang = barang;
        this.jumlah = jumlah;
        this.layakJual = layakJual;
        this.waktuRetur = waktu;

        long nilaiBarang = detailCocok.getHargaSatuan() * jumlah;
        this.nominalPengembalian = nilaiBarang;

        // Proses Bisnis P5 & Bukti 4: Layak jual masuk kembali ke stok; rusak dicatat kerugian
        if (layakJual) {
            barang.tambahStok(jumlah);
            this.nilaiKerugian = 0L;
        } else {
            this.nilaiKerugian = barang.getHargaBeli() * jumlah;
        }
    }

    public String getNomorRetur() { return nomorRetur; }
    public String getNomorTransaksiAsal() { return nomorTransaksiAsal; }
    public Barang getBarang() { return barang; }
    public int getJumlah() { return jumlah; }
    public boolean isLayakJual() { return layakJual; }
    public long getNominalPengembalian() { return nominalPengembalian; }
    public long getNilaiKerugian() { return nilaiKerugian; }
    public LocalDateTime getWaktuRetur() { return waktuRetur; }
}
