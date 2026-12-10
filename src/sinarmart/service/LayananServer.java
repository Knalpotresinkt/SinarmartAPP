/*
 * Click nbfs://nbhost/SystemFileSystem/Templates/Licenses/license-default.txt to change this license
 * Click nbfs://nbhost/SystemFileSystem/Templates/Classes/Class.java to edit this template
 */
package sinarmart.service;

import sinarmart.model.Barang;
import sinarmart.model.DetailTransaksi;
import sinarmart.model.PembayaranNonTunai;
import sinarmart.model.Retur;
import sinarmart.model.Shift;
import sinarmart.model.Transaksi;

import java.sql.Connection;
import java.sql.DriverManager;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Statement;
import java.sql.Timestamp;
import java.sql.Types;
import java.util.ArrayList;
import java.util.Collections;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;

public class LayananServer {
    public enum HasilPenerimaan {
        BERHASIL_DISIMPAN,
        DUPLIKAT_DIABAIKAN
    }

    private static final String DB_URL = "jdbc:mysql://localhost:3306/sinar_mart?useSSL=false&allowPublicKeyRetrieval=true&serverTimezone=Asia/Jakarta";
    private static final String DB_USER = "root";
    private static final String DB_PASS = "";

    private boolean online;
    private boolean simulasiResponsHilangSekali;
    private final Set<String> kunciUnikDiterima;
    private final List<Transaksi> transaksiTersimpanDiServer;
    private final Map<String, Integer> mapShiftKodeKeDbId;

    public LayananServer() {
        this.online = true;
        this.simulasiResponsHilangSekali = false;
        this.kunciUnikDiterima = new HashSet<>();
        this.transaksiTersimpanDiServer = new ArrayList<>();
        this.mapShiftKodeKeDbId = new HashMap<>();
    }

    private Connection bukaKoneksi() throws SQLException {
        return DriverManager.getConnection(DB_URL, DB_USER, DB_PASS);
    }

    /**
     * Memastikan kolom status & no_referensi (P4c QRIS/Transfer) tersedia di tabel transaksi
     * sebelum memulai transaksi database (autoCommit = false).
     */
    private void pastikanKolomTransaksi(Connection conn) {
        try (Statement st = conn.createStatement()) {
            st.execute("ALTER TABLE transaksi ADD COLUMN status ENUM('lunas','diduga_duplikat') NOT NULL DEFAULT 'lunas'");
        } catch (SQLException ignored) {}

        try (Statement st = conn.createStatement()) {
            st.execute("ALTER TABLE transaksi ADD COLUMN no_referensi VARCHAR(60) NULL");
        } catch (SQLException ignored) {}
    }

    private String deteksiKolomKodeBarang(Connection conn) throws SQLException {
        try (ResultSet rs = conn.getMetaData().getColumns(conn.getCatalog(), null, "barang", "%")) {
            while (rs.next()) {
                String col = rs.getString("COLUMN_NAME");
                if ("kode_barang".equalsIgnoreCase(col) || "kode".equalsIgnoreCase(col)) {
                    return col;
                }
            }
        }
        return "kode_barang";
    }

    private int pastikanPemasokAda(Connection conn) throws SQLException {
        try (PreparedStatement ps = conn.prepareStatement("SELECT id FROM pemasok LIMIT 1");
             ResultSet rs = ps.executeQuery()) {
            if (rs.next()) return rs.getInt("id");
        }
        try (PreparedStatement ps = conn.prepareStatement(
                "INSERT INTO pemasok (nama, kontak) VALUES ('Distributor Utama', '08120000000')",
                Statement.RETURN_GENERATED_KEYS)) {
            ps.executeUpdate();
            try (ResultSet keys = ps.getGeneratedKeys()) {
                if (keys.next()) return keys.getInt(1);
            }
        }
        return 1;
    }

    /**
     * Memastikan baris barang tersedia di tabel sinar_mart.barang
     * agar Foreign Key detail_transaksi.kode_barang tidak pernah gagal.
     */
    private void pastikanBarangAda(Connection conn, Barang b) throws SQLException {
        String colKode = deteksiKolomKodeBarang(conn);
        String sqlCek = "SELECT 1 FROM barang WHERE " + colKode + " = ? LIMIT 1";
        try (PreparedStatement ps = conn.prepareStatement(sqlCek)) {
            ps.setString(1, b.getKode());
            try (ResultSet rs = ps.executeQuery()) {
                if (rs.next()) return;
            }
        }

        List<String> cols = new ArrayList<>();
        List<Object> vals = new ArrayList<>();

        try (ResultSet rs = conn.getMetaData().getColumns(conn.getCatalog(), null, "barang", "%")) {
            while (rs.next()) {
                String col = rs.getString("COLUMN_NAME");
                String autoInc = rs.getString("IS_AUTOINCREMENT");
                if ("YES".equalsIgnoreCase(autoInc)) continue;

                String lower = col.toLowerCase();
                if (lower.equals("kode_barang") || lower.equals("kode")) {
                    cols.add(col); vals.add(b.getKode());
                } else if (lower.equals("nama") || lower.equals("nama_barang")) {
                    cols.add(col); vals.add(b.getNama());
                } else if (lower.equals("kategori")) {
                    cols.add(col); vals.add(b.getKategori());
                } else if (lower.equals("satuan")) {
                    cols.add(col); vals.add(b.getSatuan());
                } else if (lower.equals("harga_beli")) {
                    cols.add(col); vals.add(b.getHargaBeli());
                } else if (lower.equals("harga_jual") || lower.equals("harga")) {
                    cols.add(col); vals.add(b.getHargaJual());
                } else if (lower.equals("stok")) {
                    cols.add(col); vals.add(b.getStok());
                } else if (lower.equals("stok_minimum") || lower.equals("stok_min")) {
                    cols.add(col); vals.add(b.getStokMinimum());
                } else if (lower.equals("aktif")) {
                    cols.add(col); vals.add(1);
                } else if (lower.equals("pemasok_id")) {
                    cols.add(col); vals.add(pastikanPemasokAda(conn));
                } else if ("NO".equalsIgnoreCase(rs.getString("IS_NULLABLE")) && rs.getString("COLUMN_DEF") == null) {
                    int type = rs.getInt("DATA_TYPE");
                    cols.add(col);
                    if (type == Types.INTEGER || type == Types.BIGINT || type == Types.DECIMAL
                            || type == Types.DOUBLE || type == Types.FLOAT || type == Types.SMALLINT || type == Types.TINYINT) {
                        vals.add(0);
                    } else {
                        vals.add("-");
                    }
                }
            }
        }

        StringBuilder sb = new StringBuilder("INSERT INTO barang (");
        StringBuilder qm = new StringBuilder();
        for (int i = 0; i < cols.size(); i++) {
            if (i > 0) { sb.append(", "); qm.append(", "); }
            sb.append(cols.get(i));
            qm.append("?");
        }
        sb.append(") VALUES (").append(qm).append(")");

        try (PreparedStatement ps = conn.prepareStatement(sb.toString())) {
            for (int i = 0; i < vals.size(); i++) {
                ps.setObject(i + 1, vals.get(i));
            }
            ps.executeUpdate();
        }
    }

    public void sinkronkanKatalogAwalKeServer(List<Barang> daftarBarang) {
        if (!online) return;
        try (Connection conn = bukaKoneksi()) {
            for (Barang b : daftarBarang) {
                pastikanBarangAda(conn, b);
            }
        } catch (SQLException e) {
            System.err.println("[LayananServer] Peringatan sinkron katalog awal: " + e.getMessage());
        }
    }

    private int pastikanPenggunaAda(Connection conn, String namaPengguna, String peran) throws SQLException {
        String sqlCari = "SELECT id FROM pengguna WHERE nama = ? LIMIT 1";
        try (PreparedStatement ps = conn.prepareStatement(sqlCari)) {
            ps.setString(1, namaPengguna);
            try (ResultSet rs = ps.executeQuery()) {
                if (rs.next()) return rs.getInt("id");
            }
        }

        String username = namaPengguna.toLowerCase().replaceAll("[^a-z0-9]", "") + "_" + (System.currentTimeMillis() % 10000);
        String sqlInsert = "INSERT INTO pengguna (nama, username, password_hash, peran, aktif) VALUES (?, ?, ?, ?, 1)";
        try (PreparedStatement ps = conn.prepareStatement(sqlInsert, Statement.RETURN_GENERATED_KEYS)) {
            ps.setString(1, namaPengguna);
            ps.setString(2, username);
            ps.setString(3, "hash_default_sas");
            ps.setString(4, peran);
            ps.executeUpdate();
            try (ResultSet keys = ps.getGeneratedKeys()) {
                if (keys.next()) return keys.getInt(1);
            }
        }
        throw new SQLException("Gagal mendapatkan ID pengguna dari tabel pengguna.");
    }

    public void simpanBukaShiftKeServer(Shift shift) {
        if (!online || shift == null) return;
        try (Connection conn = bukaKoneksi()) {
            int kasirId = pastikanPenggunaAda(conn, shift.getNamaKasir(), "kasir");
            String sql = "INSERT INTO shift (kasir_id, waktu_buka, modal_awal, terkunci) VALUES (?, ?, ?, 0)";
            try (PreparedStatement ps = conn.prepareStatement(sql, Statement.RETURN_GENERATED_KEYS)) {
                ps.setInt(1, kasirId);
                ps.setTimestamp(2, Timestamp.valueOf(shift.getWaktuBuka()));
                ps.setLong(3, shift.getModalAwal());
                ps.executeUpdate();
                try (ResultSet keys = ps.getGeneratedKeys()) {
                    if (keys.next()) mapShiftKodeKeDbId.put(shift.getIdShift(), keys.getInt(1));
                }
            }
        } catch (SQLException e) {
            throw new RuntimeException("Gagal menyimpan data buka shift ke MySQL: " + e.getMessage(), e);
        }
    }

    public void simpanTutupShiftKeServer(Shift shift) {
        if (!online || shift == null) return;
        Integer dbShiftId = mapShiftKodeKeDbId.get(shift.getIdShift());
        if (dbShiftId == null) return;

        String sql = "UPDATE shift SET waktu_tutup = ?, uang_fisik = ?, selisih = ?, terkunci = 1, catatan_klarifikasi = ? WHERE id = ?";
        try (Connection conn = bukaKoneksi();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setTimestamp(1, Timestamp.valueOf(shift.getWaktuTutup()));
            ps.setLong(2, shift.getUangFisikLaci());
            ps.setLong(3, shift.hitungSelisih(shift.getUangFisikLaci()));
            ps.setString(4, shift.getCatatanSelisih());
            ps.setInt(5, dbShiftId);
            ps.executeUpdate();
        } catch (SQLException e) {
            throw new RuntimeException("Gagal memperbarui tutup shift di MySQL: " + e.getMessage(), e);
        }
    }

    private int pastikanShiftDbId(Connection conn, Transaksi trx) throws SQLException {
        Integer existing = mapShiftKodeKeDbId.get(trx.getIdShift());
        if (existing != null) return existing;

        int kasirId = pastikanPenggunaAda(conn, trx.getNamaKasir(), "kasir");
        String sql = "INSERT INTO shift (kasir_id, waktu_buka, modal_awal, terkunci) VALUES (?, ?, 0, 0)";
        try (PreparedStatement ps = conn.prepareStatement(sql, Statement.RETURN_GENERATED_KEYS)) {
            ps.setInt(1, kasirId);
            ps.setTimestamp(2, Timestamp.valueOf(trx.getWaktuTransaksi()));
            ps.executeUpdate();
            try (ResultSet keys = ps.getGeneratedKeys()) {
                if (keys.next()) {
                    int idBaru = keys.getInt(1);
                    mapShiftKodeKeDbId.put(trx.getIdShift(), idBaru);
                    return idBaru;
                }
            }
        }
        throw new SQLException("Gagal membuat referensi shift_id di MySQL.");
    }

    private boolean sudahAdaDiMySql(Connection conn, String kunciIdempoten) throws SQLException {
        String sql = "SELECT id FROM transaksi WHERE kunci_idempoten = ? LIMIT 1";
        try (PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setString(1, kunciIdempoten);
            try (ResultSet rs = ps.executeQuery()) {
                return rs.next();
            }
        }
    }

    private String pastikanNomorTransaksiUnik(Connection conn, String noTransaksi) throws SQLException {
        String sql = "SELECT id FROM transaksi WHERE no_transaksi = ? LIMIT 1";
        try (PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setString(1, noTransaksi);
            try (ResultSet rs = ps.executeQuery()) {
                if (!rs.next()) return noTransaksi;
            }
        }
        return noTransaksi + "-" + (System.currentTimeMillis() % 10000);
    }

    private String mapMetodeBayarEnum(String metodeJava) {
        if (metodeJava == null) return "tunai";
        String m = metodeJava.trim().toLowerCase();
        if (m.contains("qris")) return "qris";
        if (m.contains("transfer")) return "transfer";
        return "tunai";
    }

    public HasilPenerimaan terimaTransaksi(Transaksi transaksi) {
        if (!online) {
            throw new IllegalStateException("Koneksi jaringan terputus (Server Offline).");
        }
        if (transaksi == null || !transaksi.isLunas()) {
            throw new IllegalArgumentException("Hanya transaksi lunas yang dapat dikirim ke server.");
        }

        HasilPenerimaan hasil;

        try (Connection conn = bukaKoneksi()) {
            pastikanKolomTransaksi(conn);

            if (kunciUnikDiterima.contains(transaksi.getKunciUnik()) || sudahAdaDiMySql(conn, transaksi.getKunciUnik())) {
                kunciUnikDiterima.add(transaksi.getKunciUnik());
                hasil = HasilPenerimaan.DUPLIKAT_DIABAIKAN;
            } else {
                for (DetailTransaksi d : transaksi.getDaftarDetail()) {
                    pastikanBarangAda(conn, d.getBarang());
                }

                // Ambil nomor referensi jika metode pembayaran non-tunai (QRIS / Transfer Bank)
                String noReferensi = null;
                if (transaksi.getPembayaran() instanceof PembayaranNonTunai nonTunai) {
                    String ref = nonTunai.getNomorReferensi();
                    if (ref != null && !ref.trim().isEmpty()) {
                        noReferensi = ref.trim();
                    }
                }

                conn.setAutoCommit(false);
                try {
                    int shiftDbId = pastikanShiftDbId(conn, transaksi);
                    String colKodeBarang = deteksiKolomKodeBarang(conn);
                    String noTrxDb = pastikanNomorTransaksiUnik(conn, transaksi.getNomorTransaksi());

                    String sqlTrx = "INSERT INTO transaksi " +
                        "(no_transaksi, kunci_idempoten, shift_id, waktu, subtotal, diskon, total, metode_bayar, nominal_bayar, kembalian, status, no_referensi) " +
                        "VALUES (?, ?, ?, ?, ?, ?, ?, ?, ?, ?, 'lunas', ?)";

                    int transaksiDbId;
                    try (PreparedStatement ps = conn.prepareStatement(sqlTrx, Statement.RETURN_GENERATED_KEYS)) {
                        ps.setString(1, noTrxDb);
                        ps.setString(2, transaksi.getKunciUnik());
                        ps.setInt(3, shiftDbId);
                        ps.setTimestamp(4, Timestamp.valueOf(transaksi.getWaktuTransaksi()));
                        ps.setLong(5, transaksi.hitungSubtotal());
                        ps.setLong(6, transaksi.hitungDiskon());
                        ps.setLong(7, transaksi.hitungTotal());
                        ps.setString(8, mapMetodeBayarEnum(transaksi.getPembayaran().getMetode()));
                        ps.setLong(9, transaksi.getPembayaran().getNominalBayar());
                        ps.setLong(10, transaksi.hitungKembalian());
                        if (noReferensi != null) {
                            ps.setString(11, noReferensi);
                        } else {
                            ps.setNull(11, Types.VARCHAR);
                        }
                        ps.executeUpdate();

                        try (ResultSet keys = ps.getGeneratedKeys()) {
                            if (!keys.next()) throw new SQLException("Gagal mengambil ID transaksi baru.");
                            transaksiDbId = keys.getInt(1);
                        }
                    }

                    String sqlDetail = "INSERT INTO detail_transaksi " +
                        "(transaksi_id, kode_barang, jumlah, harga_satuan, harga_beli) " +
                        "VALUES (?, ?, ?, ?, ?)";
                    String sqlUpdateStok = "UPDATE barang SET stok = GREATEST(stok - ?, 0) WHERE " + colKodeBarang + " = ?";

                    try (PreparedStatement psDet = conn.prepareStatement(sqlDetail);
                         PreparedStatement psStok = conn.prepareStatement(sqlUpdateStok)) {
                        for (DetailTransaksi d : transaksi.getDaftarDetail()) {
                            psDet.setInt(1, transaksiDbId);
                            psDet.setString(2, d.getBarang().getKode());
                            psDet.setInt(3, d.getJumlah());
                            psDet.setLong(4, d.getHargaSatuan());
                            psDet.setLong(5, d.getBarang().getHargaBeli());
                            psDet.addBatch();

                            psStok.setInt(1, d.getJumlah());
                            psStok.setString(2, d.getBarang().getKode());
                            psStok.addBatch();
                        }
                        psDet.executeBatch();
                        psStok.executeBatch();
                    }

                    conn.commit();
                    kunciUnikDiterima.add(transaksi.getKunciUnik());
                    transaksiTersimpanDiServer.add(transaksi);
                    hasil = HasilPenerimaan.BERHASIL_DISIMPAN;
                } catch (SQLException e) {
                    conn.rollback();
                    throw e;
                } finally {
                    conn.setAutoCommit(true);
                }
            }
        } catch (SQLException e) {
            throw new RuntimeException("Gagal menyimpan ke MySQL sinar_mart: " + e.getMessage(), e);
        }

        if (simulasiResponsHilangSekali) {
            simulasiResponsHilangSekali = false;
            throw new RuntimeException("Timeout: Respons dari server hilang setelah transaksi masuk ke MySQL.");
        }

        return hasil;
    }

    public void simpanReturKeServer(Retur retur) {
        if (!online || retur == null) return;
        try (Connection conn = bukaKoneksi()) {
            int pemilikId = pastikanPenggunaAda(conn, "Pemilik Sinar Mart", "pemilik");
            int transaksiId = -1;
            try (PreparedStatement ps = conn.prepareStatement("SELECT id FROM transaksi WHERE no_transaksi LIKE ? ORDER BY id DESC LIMIT 1")) {
                ps.setString(1, retur.getNomorTransaksiAsal() + "%");
                try (ResultSet rs = ps.executeQuery()) {
                    if (rs.next()) transaksiId = rs.getInt("id");
                }
            }
            if (transaksiId == -1) return;

            String sql = "INSERT INTO retur (no_retur, transaksi_id, kode_barang, jumlah, alasan, tindakan, layak_jual, status, disetujui_oleh) " +
                         "VALUES (?, ?, ?, ?, ?, 'uang_kembali', ?, 'disetujui', ?)";
            try (PreparedStatement ps = conn.prepareStatement(sql)) {
                ps.setString(1, retur.getNomorRetur());
                ps.setInt(2, transaksiId);
                ps.setString(3, retur.getBarang().getKode());
                ps.setInt(4, retur.getJumlah());
                ps.setString(5, retur.isLayakJual() ? "Retur barang layak jual" : "Barang rusak/bocor");
                ps.setInt(6, retur.isLayakJual() ? 1 : 0);
                ps.setInt(7, pemilikId);
                ps.executeUpdate();
            }
        } catch (SQLException e) {
            throw new RuntimeException("Gagal menyimpan data retur ke MySQL: " + e.getMessage(), e);
        }
    }

    public boolean isOnline() { return online; }
    public void setOnline(boolean online) { this.online = online; }

    public void aktifkanSimulasiResponsHilangSekali() {
        this.simulasiResponsHilangSekali = true;
    }

    public List<Transaksi> getTransaksiTersimpanDiServer() {
        return Collections.unmodifiableList(transaksiTersimpanDiServer);
    }

    public int getJumlahTransaksiServer() {
        return transaksiTersimpanDiServer.size();
    }
}