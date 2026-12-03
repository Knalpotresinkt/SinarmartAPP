/*
 * Click nbfs://nbhost/SystemFileSystem/Templates/Licenses/license-default.txt to change this license
 * Click nbfs://nbhost/SystemFileSystem/Templates/Classes/Class.java to edit this template
 */
package sinarmart.model;

public class DetailTransaksi {
    private final Barang barang;
    private final long hargaSatuan; // Mengunci harga saat transaksi terjadi (Proses Bisnis P1)
    private int jumlah;

    public DetailTransaksi(Barang barang, int jumlah) {
        if (barang == null) {
            throw new IllegalArgumentException("Barang tidak boleh kosong.");
        }
        if (jumlah <= 0) {
            throw new IllegalArgumentException("Jumlah barang minimal 1.");
        }
        this.barang = barang;
        this.hargaSatuan = barang.getHargaJual();
        this.jumlah = jumlah;
    }

    public long getSubtotal() {
        return hargaSatuan * jumlah;
    }

    public Barang getBarang() { return barang; }
    public long getHargaSatuan() { return hargaSatuan; }
    public int getJumlah() { return jumlah; }
    public void setJumlah(int jumlah) {
        if (jumlah <= 0) {
            throw new IllegalArgumentException("Jumlah barang minimal 1.");
        }
        this.jumlah = jumlah;
    }
}
