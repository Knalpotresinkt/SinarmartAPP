/*
 * Click nbfs://nbhost/SystemFileSystem/Templates/Licenses/license-default.txt to change this license
 * Click nbfs://nbhost/SystemFileSystem/Templates/Classes/Class.java to edit this template
 */
package sinarmart.model;

public abstract class Pembayaran {
    protected final String metode;
    protected final long nominalBayar;

    protected Pembayaran(String metode, long nominalBayar) {
        this.metode = metode;
        this.nominalBayar = nominalBayar;
    }

    public abstract void validasi(long totalTagihan);
    public abstract long hitungKembalian(long totalTagihan);

    public String getMetode() { return metode; }
    public long getNominalBayar() { return nominalBayar; }
}