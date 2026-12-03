/*
 * Click nbfs://nbhost/SystemFileSystem/Templates/Licenses/license-default.txt to change this license
 * Click nbfs://nbhost/SystemFileSystem/Templates/Classes/Class.java to edit this template
 */
package sinarmart.model;

public class PembayaranTunai extends Pembayaran {

    public PembayaranTunai(long nominalBayar) {
        super("Tunai", nominalBayar);
    }

    @Override
    public void validasi(long totalTagihan) {
        // Aturan Bisnis 4: Pembayaran tunai kurang dari total belanja ditolak
        if (nominalBayar < totalTagihan) {
            throw new IllegalArgumentException(
                "Aturan 4 Ditolak: Uang tunai (Rp" + nominalBayar +
                ") kurang dari total belanja (Rp" + totalTagihan + ")."
            );
        }
    }

    @Override
    public long hitungKembalian(long totalTagihan) {
        validasi(totalTagihan);
        return nominalBayar - totalTagihan;
    }
}