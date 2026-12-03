/*
 * Click nbfs://nbhost/SystemFileSystem/Templates/Licenses/license-default.txt to change this license
 * Click nbfs://nbhost/SystemFileSystem/Templates/Classes/Class.java to edit this template
 */
package sinarmart.model;

import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

public class Shift {
    private final String idShift;
    private final String namaKasir;
    private final LocalDateTime waktuBuka;
    private final long modalAwal;
    private final List<Transaksi> daftarTransaksi;

    private LocalDateTime waktuTutup;
    private long uangFisikLaci;
    private String catatanSelisih;
    private boolean terbuka;

    public Shift(String namaKasir, long modalAwal) {
        if (namaKasir == null || namaKasir.trim().isEmpty()) {
            throw new IllegalArgumentException("Nama kasir wajib diisi.");
        }
        if (modalAwal < 0) {
            throw new IllegalArgumentException("Modal awal tidak boleh negatif.");
        }
        this.namaKasir = namaKasir.trim();
        this.waktuBuka = LocalDateTime.now();
        this.idShift = "SHF-" + waktuBuka.format(DateTimeFormatter.ofPattern("yyyyMMdd-HHmmss"));
        this.modalAwal = modalAwal;
        this.daftarTransaksi = new ArrayList<>();
        this.terbuka = true;
        this.catatanSelisih = "";
    }

    public void catatTransaksi(Transaksi transaksi) {
        if (!terbuka) {
            throw new IllegalStateException("Shift sudah ditutup dan terkunci.");
        }
        if (transaksi != null && transaksi.isLunas()) {
            daftarTransaksi.add(transaksi);
        }
    }

    public long hitungTotalTunai() {
        long total = 0L;
        for (Transaksi t : daftarTransaksi) {
            if (t.isLunas() && t.getPembayaran() instanceof PembayaranTunai) {
                total += t.hitungTotal();
            }
        }
        return total;
    }

    public long hitungTotalQris() {
        long total = 0L;
        for (Transaksi t : daftarTransaksi) {
            if (t.isLunas() && "QRIS".equalsIgnoreCase(t.getPembayaran().getMetode())) {
                total += t.hitungTotal();
            }
        }
        return total;
    }

    public long hitungTotalTransfer() {
        long total = 0L;
        for (Transaksi t : daftarTransaksi) {
            if (t.isLunas() && "Transfer Bank".equalsIgnoreCase(t.getPembayaran().getMetode())) {
                total += t.hitungTotal();
            }
        }
        return total;
    }

    public long hitungUangSeharusnya() {
        return modalAwal + hitungTotalTunai();
    }

    public long hitungSelisih(long uangFisikAktual) {
        return uangFisikAktual - hitungUangSeharusnya();
    }

    public void tutupShift(long uangFisikAktual, String catatan) {
        if (!terbuka) {
            throw new IllegalStateException("Shift ini sudah ditutup dan terkunci (tidak dapat diubah).");
        }
        if (uangFisikAktual < 0) {
            throw new IllegalArgumentException("Nominal uang fisik di laci tidak valid.");
        }
        this.uangFisikLaci = uangFisikAktual;
        this.catatanSelisih = (catatan == null) ? "" : catatan.trim();
        this.waktuTutup = LocalDateTime.now();
        this.terbuka = false; // Proses Bisnis P6: Rekap tersimpan dan tidak dapat diubah
    }

    public String getIdShift() { return idShift; }
    public String getNamaKasir() { return namaKasir; }
    public LocalDateTime getWaktuBuka() { return waktuBuka; }
    public LocalDateTime getWaktuTutup() { return waktuTutup; }
    public long getModalAwal() { return modalAwal; }
    public long getUangFisikLaci() { return uangFisikLaci; }
    public String getCatatanSelisih() { return catatanSelisih; }
    public boolean isTerbuka() { return terbuka; }
    public List<Transaksi> getDaftarTransaksi() { return Collections.unmodifiableList(daftarTransaksi); }
}
