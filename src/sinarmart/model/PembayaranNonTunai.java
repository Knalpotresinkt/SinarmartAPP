/*
 * Click nbfs://nbhost/SystemFileSystem/Templates/Licenses/license-default.txt to change this license
 * Click nbfs://nbhost/SystemFileSystem/Templates/Classes/Class.java to edit this template
 */
package sinarmart.model;

public class PembayaranNonTunai extends Pembayaran {
    private final boolean terkonfirmasiLunas;
    private final String nomorReferensi;

    // Constructor 3 parameter tetap dipertahankan agar PosController & SinarMartUnitTest tidak error
    public PembayaranNonTunai(String metode, long totalTagihan, boolean terkonfirmasiLunas) {
        this(
            metode,
            totalTagihan,
            terkonfirmasiLunas,
            terkonfirmasiLunas ? ("REF-" + System.currentTimeMillis()) : ""
        );
    }

    // Constructor 4 parameter untuk menerima Nomor Referensi dari DialogPembayaranNonTunai (P4c)
    public PembayaranNonTunai(String metode, long totalTagihan, boolean terkonfirmasiLunas, String nomorReferensi) {
        super(metode, totalTagihan); // QRIS atau Transfer Bank
        this.terkonfirmasiLunas = terkonfirmasiLunas;
        if (terkonfirmasiLunas && (nomorReferensi == null || nomorReferensi.trim().isEmpty())) {
            this.nomorReferensi = "REF-" + System.currentTimeMillis();
        } else {
            this.nomorReferensi = (nomorReferensi == null) ? "" : nomorReferensi.trim();
        }
    }

    @Override
    public void validasi(long totalTagihan) {
        if (!terkonfirmasiLunas) {
            throw new IllegalStateException("Bukti pembayaran " + metode + " belum dikonfirmasi lunas.");
        }
        if (nominalBayar < totalTagihan) {
            throw new IllegalArgumentException("Nominal " + metode + " tidak sesuai total belanja.");
        }
        if (nomorReferensi.isEmpty()) {
            throw new IllegalArgumentException("Nomor referensi pembayaran " + metode + " wajib diisi.");
        }
    }

    @Override
    public long hitungKembalian(long totalTagihan) {
        validasi(totalTagihan);
        return 0L;
    }

    public boolean isTerkonfirmasiLunas() {
        return terkonfirmasiLunas;
    }

    public String getNomorReferensi() {
        return nomorReferensi;
    }
}