/*
 * Click nbfs://nbhost/SystemFileSystem/Templates/Licenses/license-default.txt to change this license
 * Click nbfs://nbhost/SystemFileSystem/Templates/Classes/Class.java to edit this template
 */
package sinarmart.model;

public class Pengguna {
    private int id;
    private String nama;
    private String username;
    private String passwordHash;
    private String peran; // "pemilik", "kasir", "admin_gudang"
    private boolean aktif;

    public Pengguna(int id, String nama, String username, String passwordHash, String peran, boolean aktif) {
        this.id = id;
        this.nama = nama;
        this.username = username;
        this.passwordHash = passwordHash;
        this.peran = peran;
        this.aktif = aktif;
    }

    public boolean bolehAkses(String modul) {
        if (!aktif) return false;
        if ("pemilik".equalsIgnoreCase(peran)) return true; // Superadmin
        if ("kasir".equalsIgnoreCase(peran)) {
            return modul.equals("POS") || modul.equals("SHIFT") || modul.equals("RETUR");
        }
        if ("admin_gudang".equalsIgnoreCase(peran)) {
            return modul.equals("BARANG") || modul.equals("PENGADAAN");
        }
        return false;
    }

    public void pastikanBerwenang(String modul) {
        if (!bolehAkses(modul)) {
            throw new SecurityException("Akses Ditolak: Anda tidak memiliki wewenang untuk membuka modul ini");
        }
    }

    public int getId() { return id; }
    public String getNama() { return nama; }
    public String getUsername() { return username; }
    public String getPasswordHash() { return passwordHash; }
    public String getPeran() { return peran; }
    public boolean isAktif() { return aktif; }
}