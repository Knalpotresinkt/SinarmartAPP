package sinarmart.model;

public class Pengguna {
    private final int id;
    private final String nama;
    private final String username;
    private final String passwordHash;
    private final String peran;
    private final boolean aktif;

    public Pengguna(int id, String nama, String username, String passwordHash, String peran, boolean aktif) {
        this.id = id;
        this.nama = nama;
        this.username = username;
        this.passwordHash = passwordHash;
        this.peran = peran;
        this.aktif = aktif;
    }

    public int getId() { return id; }
    public String getNama() { return nama; }
    public String getUsername() { return username; }
    public String getPasswordHash() { return passwordHash; }
    public String getPeran() { return peran; }
    public boolean isAktif() { return aktif; }

    public boolean bolehAkses(String modul) {
        if ("pemilik".equalsIgnoreCase(peran)) {
            return true;
        }
        if ("kasir".equalsIgnoreCase(peran)) {
            return "POS".equalsIgnoreCase(modul) || "RETUR".equalsIgnoreCase(modul);
        }
        if ("admin_gudang".equalsIgnoreCase(peran)) {
            return "BARANG".equalsIgnoreCase(modul) || "PENGADAAN".equalsIgnoreCase(modul);
        }
        if ("pemasok".equalsIgnoreCase(peran)) {
            return "PEMASOK".equalsIgnoreCase(modul);
        }
        return false;
    }

    public void pastikanBerwenang(String modul) {
        if (!bolehAkses(modul)) {
            throw new SecurityException("Akses Ditolak: Peran '" + peran.toUpperCase() + "' tidak memiliki hak akses ke modul " + modul + ".");
        }
    }
}