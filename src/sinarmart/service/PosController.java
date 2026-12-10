package sinarmart.service;

import sinarmart.model.Barang;
import sinarmart.model.Pembayaran;
import sinarmart.model.Retur;
import sinarmart.model.Shift;
import sinarmart.model.Struk;
import sinarmart.model.Transaksi;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.List;
import java.io.IOException;

public class PosController {
    private final List<Barang> daftarBarang = new ArrayList<>();
    private final List<Retur> daftarRetur = new ArrayList<>();
    private final PenyimpananLokal penyimpananLokal = new PenyimpananLokal("data");
    private final AntreanKirim antreanKirim = new AntreanKirim(penyimpananLokal);
    private final LayananServer layananServer = new LayananServer();

    private Shift shiftSaatIni;
    private Transaksi transaksiAktif;
    private int urutanTransaksi = 1;
    private int urutanRetur = 1;

    public PosController() {
        muatBarangDariDatabase();
    }

    /**
     * Memuat daftar barang terbaru dari tabel MySQL `barang`.
     * Jika koneksi database tidak tersedia, fallback ke data bawaan.
     */
    public void muatBarangDariDatabase() {
        List<Barang> hasilDb = new ArrayList<>();
        String sql = "SELECT kode, nama, kategori, satuan, harga_beli, harga_jual, stok, stok_minimum, aktif FROM barang ORDER BY kode ASC";
        try (Connection conn = DatabaseConnection.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql);
             ResultSet rs = ps.executeQuery()) {
            while (rs.next()) {
                boolean aktif = rs.getBoolean("aktif");
                hasilDb.add(new Barang(
                        rs.getString("kode"),
                        rs.getString("nama"),
                        rs.getString("kategori"),
                        rs.getString("satuan"),
                        rs.getLong("harga_beli"),
                        rs.getLong("harga_jual"),
                        rs.getInt("stok"),
                        rs.getInt("stok_minimum"),
                        true,
                        aktif
                ));
            }
            if (!hasilDb.isEmpty()) {
                daftarBarang.clear();
                daftarBarang.addAll(hasilDb);
                return;
            }
        } catch (Exception ignored) {
            // Fallback jika mode offline tanpa MySQL
        }

        if (daftarBarang.isEmpty()) {
            daftarBarang.add(new Barang("B001", "Beras 5 kg", "Sembako", "Sak", 60000, 68000, 20, 5, true, true));
            daftarBarang.add(new Barang("B002", "Minyak 1 L", "Sembako", "Pouch", 15000, 18000, 30, 10, true, true));
            daftarBarang.add(new Barang("B003", "Teh Botol", "Minuman", "Botol", 3500, 5000, 40, 10, true, true));
            daftarBarang.add(new Barang("B004", "Air Mineral", "Minuman", "Botol", 2500, 4000, 8, 15, true, true));
        }
    }

    /**
     * Khusus Kasir: hanya menampilkan barang berstatus AKTIF (aktif = 1).
     */
    public List<Barang> cariBarang(String keyword) {
        muatBarangDariDatabase();
        String q = (keyword == null) ? "" : keyword.trim().toLowerCase();
        List<Barang> hasil = new ArrayList<>();
        for (Barang b : daftarBarang) {
            if (!b.isAktif()) {
                continue;
            }
            if (q.isEmpty() || b.getKode().toLowerCase().contains(q) || b.getNama().toLowerCase().contains(q)) {
                hasil.add(b);
            }
        }
        return hasil;
    }

    public List<Barang> getSemuaBarangGudang() {
        muatBarangDariDatabase();
        return new ArrayList<>(daftarBarang);
    }

    public Barang getBarangByKode(String kode) {
        if (kode == null) return null;
        for (Barang b : daftarBarang) {
            if (b.getKode().equalsIgnoreCase(kode.trim())) {
                return b;
            }
        }
        return null;
    }

    public void tambahBarangBaru(Barang b) {
        if (getBarangByKode(b.getKode()) != null) {
            throw new IllegalArgumentException("Kode barang '" + b.getKode() + "' sudah terdaftar.");
        }
        daftarBarang.add(b);
    }

    public void bukaShift(String namaKasir, long modalAwal) {
        if (shiftSaatIni != null && shiftSaatIni.isTerbuka()) {
            throw new IllegalStateException("Shift masih terbuka. Tutup shift sebelumnya terlebih dahulu.");
        }
        shiftSaatIni = new Shift(namaKasir, modalAwal);
        mulaiTransaksiBaru();
    }

    public void mulaiTransaksiBaru() {
        if (shiftSaatIni == null || !shiftSaatIni.isTerbuka()) {
            throw new IllegalStateException("Silakan buka shift kasir terlebih dahulu.");
        }
        String noTrx = String.format("TRX-%s-%04d",
                LocalDateTime.now().format(DateTimeFormatter.BASIC_ISO_DATE),
                urutanTransaksi++);
        transaksiAktif = new Transaksi(noTrx, shiftSaatIni.getNamaKasir(), shiftSaatIni.getIdShift(), LocalDateTime.now());
    }

    public Struk selesaikanTransaksiAktif(Pembayaran pembayaran) {
        if (transaksiAktif == null) {
            throw new IllegalStateException("Tidak ada transaksi aktif.");
        }
        Struk struk = transaksiAktif.prosesPembayaran(pembayaran);
        try {
            struk.cetakDanSimpanSekali("struk");
        } catch (IOException e) {
            throw new RuntimeException("Gagal menyimpan file struk: " + e.getMessage(), e);
        }
        shiftSaatIni.catatTransaksi(transaksiAktif);
        antreanKirim.tambahkanDanSinkronkan(transaksiAktif, layananServer);
        return struk;
    }

    public Retur prosesRetur(String noTransaksiAsal, String kodeBarang, int jumlah,
                             boolean layakJual, boolean disetujuiPemilik) {
        if (noTransaksiAsal == null || noTransaksiAsal.trim().isEmpty()) {
            throw new IllegalArgumentException("Aturan 7 Ditolak: Nomor transaksi asal wajib diisi.");
        }
        if (kodeBarang == null || kodeBarang.trim().isEmpty()) {
            throw new IllegalArgumentException("Kode barang wajib diisi.");
        }

        String targetNoTrx = noTransaksiAsal.trim();
        Transaksi transaksiAsal = null;

        for (Transaksi t : antreanKirim.getRiwayatLokal()) {
            if (t.getNomorTransaksi().equalsIgnoreCase(targetNoTrx)) {
                transaksiAsal = t;
                break;
            }
        }
        if (transaksiAsal == null) {
            for (Transaksi t : layananServer.getTransaksiTersimpanDiServer()) {
                if (t.getNomorTransaksi().equalsIgnoreCase(targetNoTrx)) {
                    transaksiAsal = t;
                    break;
                }
            }
        }
        if (transaksiAsal == null && transaksiAktif != null
                && transaksiAktif.getNomorTransaksi().equalsIgnoreCase(targetNoTrx)) {
            transaksiAsal = transaksiAktif;
        }

        muatBarangDariDatabase();
        Barang barang = getBarangByKode(kodeBarang.trim());
        if (barang == null) {
            throw new IllegalArgumentException("Kode barang '" + kodeBarang.trim() + "' tidak ditemukan.");
        }

        String noRetur = String.format("RTR-%s-%04d",
                LocalDateTime.now().format(DateTimeFormatter.BASIC_ISO_DATE),
                urutanRetur++);

        Retur retur = new Retur(
                noRetur,
                transaksiAsal,
                barang,
                jumlah,
                layakJual,
                disetujuiPemilik,
                LocalDateTime.now()
        );

        if (layakJual) {
            try (Connection conn = DatabaseConnection.getConnection();
                 PreparedStatement ps = conn.prepareStatement("UPDATE barang SET stok = stok + ? WHERE kode = ?")) {
                ps.setInt(1, jumlah);
                ps.setString(2, barang.getKode());
                ps.executeUpdate();
            } catch (Exception ignored) {}
        }

        daftarRetur.add(retur);
        return retur;
    }

    public void tutupShiftSaatIni(long uangFisik, String catatan) {
        if (shiftSaatIni == null || !shiftSaatIni.isTerbuka()) {
            throw new IllegalStateException("Tidak ada shift yang sedang terbuka.");
        }
        shiftSaatIni.tutupShift(uangFisik, catatan);
        transaksiAktif = null;
    }

    public Shift getShiftSaatIni() { return shiftSaatIni; }
    public Transaksi getTransaksiAktif() { return transaksiAktif; }
    public AntreanKirim getAntreanKirim() { return antreanKirim; }
    public LayananServer getLayananServer() { return layananServer; }
    public List<Retur> getDaftarRetur() { return daftarRetur; }
}