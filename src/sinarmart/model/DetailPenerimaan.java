/*
 * Click nbfs://nbhost/SystemFileSystem/Templates/Licenses/license-default.txt to change this license
 * Click nbfs://nbhost/SystemFileSystem/Templates/Classes/Class.java to edit this template
 */
package sinarmart.model;

public class DetailPenerimaan {
    private int id;
    private int penerimaanId;
    private Barang barang;
    private int jumlahFaktur;
    private int jumlahBaik;
    private int jumlahRusak;
    private String catatan;

    public DetailPenerimaan(Barang barang, int jumlahFaktur, int jumlahBaik, int jumlahRusak, String catatan) {
        if (jumlahBaik < 0 || jumlahRusak < 0 || (jumlahBaik + jumlahRusak) != jumlahFaktur) {
            throw new IllegalArgumentException("Jumlah baik + jumlah rusak harus sama dengan jumlah faktur (" + jumlahFaktur + ").");
        }
        this.barang = barang;
        this.jumlahFaktur = jumlahFaktur;
        this.jumlahBaik = jumlahBaik;
        this.jumlahRusak = jumlahRusak;
        this.catatan = catatan;
    }

    public Barang getBarang() { return barang; }
    public String getKodeBarang() { return barang.getKode(); }
    public int getJumlahFaktur() { return jumlahFaktur; }
    public int getJumlahBaik() { return jumlahBaik; }
    public int getJumlahRusak() { return jumlahRusak; }
    public String getCatatan() { return catatan; }
}
