/*
 * Click nbfs://nbhost/SystemFileSystem/Templates/Licenses/license-default.txt to change this license
 * Click nbfs://nbhost/SystemFileSystem/Templates/Classes/Class.java to edit this template
 */
package sinarmart.model;

import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;

public class Penerimaan {
    private int id;
    private String noFaktur;
    private int pemasokId;
    private LocalDate tanggal;
    private String statusVerifikasi; // "menunggu", "disetujui", "ditolak"
    private String statusBayar;      // "tunai", "utang"
    private LocalDate jatuhTempo;
    private int dibuatOleh;
    private Integer diverifikasiOleh;
    private final List<DetailPenerimaan> items = new ArrayList<>();

    public Penerimaan(String noFaktur, int pemasokId, LocalDate tanggal, String statusBayar, LocalDate jatuhTempo, int dibuatOleh) {
        this.noFaktur = noFaktur;
        this.pemasokId = pemasokId;
        this.tanggal = tanggal;
        this.statusVerifikasi = "menunggu"; // Bukti Kejadian 3: stok belum bertambah sebelum diverifikasi pemilik
        this.statusBayar = statusBayar;
        this.jatuhTempo = "utang".equalsIgnoreCase(statusBayar) ? jatuhTempo : null;
        this.dibuatOleh = dibuatOleh;
    }

    public void tambahDetail(DetailPenerimaan detail) {
        items.add(detail);
    }

    public void verifikasiPemilik(Pengguna pemilik, boolean disetujui) {
        pemilik.pastikanBerwenang("PENGADAAN_VERIFIKASI");
        if (!"pemilik".equalsIgnoreCase(pemilik.getPeran())) {
            throw new SecurityException("Akses Ditolak: Hanya Pemilik yang dapat memverifikasi penerimaan barang.");
        }
        this.diverifikasiOleh = pemilik.getId();
        this.statusVerifikasi = disetujui ? "disetujui" : "ditolak";
        if (disetujui) {
            for (DetailPenerimaan d : items) {
                // Hanya kondisi baik yang masuk stok jual; barang rusak ditahan untuk klaim retur pemasok
                if (d.getJumlahBaik() > 0) {
                    d.getBarang().tambahStok(d.getJumlahBaik());
                }
            }
        }
    }

    public void lunasiUtang() {
        if (!"utang".equalsIgnoreCase(this.statusBayar)) {
            throw new IllegalStateException("Faktur ini bukan transaksi utang dagang.");
        }
        this.statusBayar = "tunai";
    }

    public int getId() { return id; }
    public void setId(int id) { this.id = id; }
    public String getNoFaktur() { return noFaktur; }
    public int getPemasokId() { return pemasokId; }
    public LocalDate getTanggal() { return tanggal; }
    public String getStatusVerifikasi() { return statusVerifikasi; }
    public String getStatusBayar() { return statusBayar; }
    public LocalDate getJatuhTempo() { return jatuhTempo; }
    public int getDibuatOleh() { return dibuatOleh; }
    public Integer getDiverifikasiOleh() { return diverifikasiOleh; }
    public List<DetailPenerimaan> getItems() { return items; }
}