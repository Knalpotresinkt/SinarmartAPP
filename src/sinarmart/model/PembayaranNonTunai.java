/*
 * Click nbfs://nbhost/SystemFileSystem/Templates/Licenses/license-default.txt to change this license
 * Click nbfs://nbhost/SystemFileSystem/Templates/Classes/Class.java to edit this template
 */
package sinarmart.model;

public class PembayaranNonTunai extends Pembayaran {
    private final boolean terkonfirmasiLunas;

    public PembayaranNonTunai(String metode, long totalTagihan, boolean terkonfirmasiLunas) {
        super(metode, totalTagihan); // QRIS atau Transfer Bank
        this.terkonfirmasiLunas = terkonfirmasiLunas;
    }

    @Override
    public void validasi(long totalTagihan) {
        if (!terkonfirmasiLunas) {
            throw new IllegalStateException("Bukti pembayaran " + metode + " belum dikonfirmasi lunas.");
        }
        if (nominalBayar < totalTagihan) {
            throw new IllegalArgumentException("Nominal " + metode + " tidak sesuai total belanja.");
        }
    }

    @Override
    public long hitungKembalian(long totalTagihan) {
        validasi(totalTagihan);
        return 0L;
    }
}
