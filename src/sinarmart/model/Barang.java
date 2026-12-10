package sinarmart.model;

public class Barang {
    private String kode;
    private String nama;
    private String kategori;
    private String satuan;
    private long hargaBeli;
    private long hargaJual;
    private int stok;
    private int stokMinimum;
    private boolean aktif;

    public Barang(String kode, String nama, String kategori, String satuan,
                  long hargaBeli, long hargaJual, int stok, int stokMinimum, boolean disetujuiPemilik) {
        this(kode, nama, kategori, satuan, hargaBeli, hargaJual, stok, stokMinimum, disetujuiPemilik, true);
    }

    public Barang(String kode, String nama, String kategori, String satuan,
                  long hargaBeli, long hargaJual, int stok, int stokMinimum,
                  boolean disetujuiPemilik, boolean aktif) {
        if (kode == null || kode.trim().isEmpty()) {
            throw new IllegalArgumentException("Kode barang tidak boleh kosong.");
        }
        if (nama == null || nama.trim().isEmpty()) {
            throw new IllegalArgumentException("Nama barang tidak boleh kosong.");
        }
        if (hargaBeli < 0 || hargaJual < 0 || stok < 0 || stokMinimum < 0) {
            throw new IllegalArgumentException("Harga dan stok tidak boleh bernilai negatif.");
        }
        if (hargaJual < hargaBeli && !disetujuiPemilik) {
            throw new IllegalArgumentException("Harga jual tidak boleh lebih rendah dari harga beli tanpa persetujuan Pemilik.");
        }
        this.kode = kode.trim();
        this.nama = nama.trim();
        this.kategori = kategori;
        this.satuan = satuan;
        this.hargaBeli = hargaBeli;
        this.hargaJual = hargaJual;
        this.stok = stok;
        this.stokMinimum = stokMinimum;
        this.aktif = aktif;
    }

    public String getKode() { return kode; }
    public String getNama() { return nama; }
    public String getKategori() { return kategori; }
    public String getSatuan() { return satuan; }
    public long getHargaBeli() { return hargaBeli; }
    public long getHargaJual() { return hargaJual; }
    public int getStok() { return stok; }
    public int getStokMinimum() { return stokMinimum; }
    public boolean isAktif() { return aktif; }
    public void setAktif(boolean aktif) { this.aktif = aktif; }

    public boolean cekStokCukup(int jumlah) {
        return jumlah > 0 && this.stok >= jumlah;
    }

    public boolean isStokMenipis() {
        return stok <= stokMinimum;
    }

    public void tambahStok(int jumlah) {
        if (jumlah <= 0) {
            throw new IllegalArgumentException("Jumlah penambahan stok harus lebih dari 0.");
        }
        this.stok += jumlah;
    }

    public void kurangiStok(int jumlah) {
        if (jumlah <= 0) {
            throw new IllegalArgumentException("Jumlah pengurangan stok harus lebih dari 0.");
        }
        if (jumlah > this.stok) {
            throw new IllegalStateException("Stok '" + nama + "' tidak mencukupi (tersedia: " + stok + ").");
        }
        this.stok -= jumlah;
    }
}