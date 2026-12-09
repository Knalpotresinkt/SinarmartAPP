/*
 * Click nbfs://nbhost/SystemFileSystem/Templates/Licenses/license-default.txt to change this license
 * Click nbfs://nbhost/SystemFileSystem/Templates/Classes/Class.java to edit this template
 */
package sinarmart.service;

import sinarmart.model.JejakPerubahan;
import sinarmart.model.Pengguna;

import java.sql.*;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.temporal.ChronoUnit;
import java.util.ArrayList;
import java.util.List;

public class SinarMartRepository {

    public void siapkanDatabaseDanAkunUji() {
        try (Connection conn = DatabaseConnection.getConnection();
             Statement st = conn.createStatement()) {
            // Pastikan kolom proses bertahap mengizinkan NULL
            try { st.execute("ALTER TABLE penerimaan MODIFY jatuh_tempo DATE NULL, MODIFY diverifikasi_oleh INT(11) NULL"); } catch (SQLException ignored) {}
            try { st.execute("ALTER TABLE retur MODIFY disetujui_oleh INT(11) NULL"); } catch (SQLException ignored) {}
            try { st.execute("ALTER TABLE shift MODIFY waktu_tutup DATETIME NULL, MODIFY uang_fisik DECIMAL(12,2) NULL, MODIFY selisih DECIMAL(12,2) NULL, MODIFY catatan_klarifikasi TEXT NULL"); } catch (SQLException ignored) {}

            // Seed akun uji sesuai LKPD Testing (Skenario 1-3 & akun nonaktif)
            insertAkunJikaBelumAda(conn, "Pemilik Sinar Mart", "owner", "owner123", "pemilik", 1);
            insertAkunJikaBelumAda(conn, "Rina (Kasir 1)", "kasir1", "kasir123", "kasir", 1);
            insertAkunJikaBelumAda(conn, "Budi (Admin Gudang)", "gudang1", "gudang123", "admin_gudang", 1);
            insertAkunJikaBelumAda(conn, "Kasir Nonaktif", "nonaktif1", "nonaktif123", "kasir", 0);

            // Seed pemasok & barang contoh Bukti Kejadian 1 & 3 jika kosong
            try (ResultSet rs = st.executeQuery("SELECT COUNT(*) FROM pemasok")) {
                if (rs.next() && rs.getInt(1) == 0) {
                    st.execute("INSERT INTO pemasok (nama, kontak) VALUES ('PT Sumber Sembako', '081211112222'), ('CV Tirta Segar', '081333334444')");
                }
            }
            insertBarangJikaBelumAda(conn, "B001", "Beras 5 kg", "Sembako", "Sak", 60000, 68000, 20, 5);
            insertBarangJikaBelumAda(conn, "B002", "Minyak 1 L", "Sembako", "Pouch", 15000, 18000, 30, 10);
            insertBarangJikaBelumAda(conn, "B003", "Teh Botol", "Minuman", "Botol", 3500, 5000, 40, 10);
            insertBarangJikaBelumAda(conn, "B004", "Air Mineral", "Minuman", "Botol", 2500, 4000, 8, 15);
        } catch (SQLException e) {
            System.err.println("[SinarMartRepository] Info inisialisasi DB: " + e.getMessage());
        }
    }

    private void insertAkunJikaBelumAda(Connection conn, String nama, String user, String pass, String peran, int aktif) throws SQLException {
        try (PreparedStatement cek = conn.prepareStatement("SELECT id FROM pengguna WHERE username = ?")) {
            cek.setString(1, user);
            try (ResultSet rs = cek.executeQuery()) {
                if (rs.next()) return;
            }
        }
        try (PreparedStatement ins = conn.prepareStatement("INSERT INTO pengguna (nama, username, password_hash, peran, aktif) VALUES (?, ?, ?, ?, ?)")) {
            ins.setString(1, nama);
            ins.setString(2, user);
            ins.setString(3, pass);
            ins.setString(4, peran);
            ins.setInt(5, aktif);
            ins.executeUpdate();
        }
    }

    private void insertBarangJikaBelumAda(Connection conn, String kode, String nama, String kat, String sat, long beli, long jual, int stok, int min) throws SQLException {
        try (PreparedStatement cek = conn.prepareStatement("SELECT kode FROM barang WHERE kode = ?")) {
            cek.setString(1, kode);
            try (ResultSet rs = cek.executeQuery()) {
                if (rs.next()) return;
            }
        }
        try (PreparedStatement ins = conn.prepareStatement("INSERT INTO barang (kode, nama, kategori, satuan, harga_beli, harga_jual, stok, stok_minimum, aktif) VALUES (?, ?, ?, ?, ?, ?, ?, ?, 1)")) {
            ins.setString(1, kode);
            ins.setString(2, nama);
            ins.setString(3, kat);
            ins.setString(4, sat);
            ins.setLong(5, beli);
            ins.setLong(6, jual);
            ins.setInt(7, stok);
            ins.setInt(8, min);
            ins.executeUpdate();
        }
    }

    // ==================== USE CASE: LOGIN ====================
    public Pengguna login(String username, String password) throws SQLException {
        String sql = "SELECT id, nama, username, password_hash, peran, aktif FROM pengguna WHERE username = ?";
        try (Connection conn = DatabaseConnection.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setString(1, username.trim());
            try (ResultSet rs = ps.executeQuery()) {
                if (!rs.next() || !password.equals(rs.getString("password_hash"))) {
                    throw new IllegalArgumentException("Login gagal: Username atau password tidak valid.");
                }
                if (!rs.getBoolean("aktif")) {
                    throw new IllegalStateException("Akun tidak aktif. Hubungi Pemilik toko.");
                }
                return new Pengguna(
                        rs.getInt("id"),
                        rs.getString("nama"),
                        rs.getString("username"),
                        rs.getString("password_hash"),
                        rs.getString("peran"),
                        true
                );
            }
        }
    }

    // ==================== USE CASE: KELOLA BARANG & HARGA (P1) ====================
    public List<Object[]> getDaftarBarang(boolean hanyaStokMenipis) throws SQLException {
        String sql = "SELECT kode, nama, kategori, satuan, harga_beli, harga_jual, stok, stok_minimum, aktif FROM barang " +
                     (hanyaStokMenipis ? "WHERE aktif = 1 AND stok <= stok_minimum " : "") +
                     "ORDER BY kode ASC";
        List<Object[]> list = new ArrayList<>();
        try (Connection conn = DatabaseConnection.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql);
             ResultSet rs = ps.executeQuery()) {
            while (rs.next()) {
                int stok = rs.getInt("stok");
                int min = rs.getInt("stok_minimum");
                list.add(new Object[]{
                        rs.getString("kode"),
                        rs.getString("nama"),
                        rs.getString("kategori"),
                        rs.getString("satuan"),
                        rs.getLong("harga_beli"),
                        rs.getLong("harga_jual"),
                        stok,
                        min,
                        rs.getBoolean("aktif") ? "Aktif" : "Nonaktif",
                        stok <= min ? "MENIPIS!" : "Aman"
                });
            }
        }
        return list;
    }

    public void tambahBarangBaru(String kode, String nama, String kategori, String satuan, long hargaBeli, int stokAwal) throws SQLException {
        if (kode.isEmpty() || nama.isEmpty()) {
            throw new IllegalArgumentException("Kode barcode dan nama barang wajib diisi.");
        }
        try (Connection conn = DatabaseConnection.getConnection()) {
            try (PreparedStatement cek = conn.prepareStatement("SELECT COUNT(*) FROM barang WHERE kode = ?")) {
                cek.setString(1, kode);
                try (ResultSet rs = cek.executeQuery()) {
                    if (rs.next() && rs.getInt(1) > 0) {
                        throw new IllegalArgumentException("Kode barcode sudah digunakan");
                    }
                }
            }
            // Harga jual awal diset sama dengan harga beli sampai ditetapkan Pemilik
            String sql = "INSERT INTO barang (kode, nama, kategori, satuan, harga_beli, harga_jual, stok, stok_minimum, aktif) VALUES (?, ?, ?, ?, ?, ?, ?, 5, 1)";
            try (PreparedStatement ps = conn.prepareStatement(sql)) {
                ps.setString(1, kode);
                ps.setString(2, nama);
                ps.setString(3, kategori);
                ps.setString(4, satuan);
                ps.setLong(5, hargaBeli);
                ps.setLong(6, hargaBeli);
                ps.setInt(7, stokAwal);
                ps.executeUpdate();
            }
        }
    }

    public void aturHargaDanStokMinimum(Pengguna pemilik, String kode, long hargaJualBaru, int stokMinBaru, boolean izinkanJualRugi, String alasan) throws SQLException {
        pemilik.pastikanBerwenang("HARGA");
        try (Connection conn = DatabaseConnection.getConnection()) {
            long hargaBeli, hargaJualLama;
            try (PreparedStatement ps = conn.prepareStatement("SELECT harga_beli, harga_jual FROM barang WHERE kode = ?")) {
                ps.setString(1, kode);
                try (ResultSet rs = ps.executeQuery()) {
                    if (!rs.next()) throw new IllegalArgumentException("Barang tidak ditemukan.");
                    hargaBeli = rs.getLong("harga_beli");
                    hargaJualLama = rs.getLong("harga_jual");
                }
            }
            if (hargaJualBaru < hargaBeli && !izinkanJualRugi) {
                throw new IllegalArgumentException("Harga jual (Rp" + hargaJualBaru + ") lebih rendah dari harga beli (Rp" + hargaBeli + "). Centang persetujuan khusus Pemilik jika tetap ingin menyimpan.");
            }
            try (PreparedStatement upd = conn.prepareStatement("UPDATE barang SET harga_jual = ?, stok_minimum = ? WHERE kode = ?")) {
                upd.setLong(1, hargaJualBaru);
                upd.setInt(2, stokMinBaru);
                upd.setString(3, kode);
                upd.executeUpdate();
            }
            catatJejakPerubahan(new JejakPerubahan(
                    pemilik.getId(), "barang", "UBAH_HARGA_STOK_MIN",
                    "kode=" + kode + ", harga_jual=" + hargaJualLama,
                    "harga_jual=" + hargaJualBaru + ", stok_min=" + stokMinBaru,
                    alasan.isEmpty() ? "Pembaruan harga jual & stok minimum oleh Pemilik" : alasan
            ));
        }
    }

    public void ubahStatusAktifBarang(Pengguna pemilik, String kode, boolean aktif, String alasan) throws SQLException {
        pemilik.pastikanBerwenang("HARGA");
        try (Connection conn = DatabaseConnection.getConnection();
             PreparedStatement ps = conn.prepareStatement("UPDATE barang SET aktif = ? WHERE kode = ?")) {
            ps.setBoolean(1, aktif);
            ps.setString(2, kode);
            ps.executeUpdate();
        }
        catatJejakPerubahan(new JejakPerubahan(
                pemilik.getId(), "barang", aktif ? "AKTIFKAN_BARANG" : "NONAKTIFKAN_BARANG",
                "kode=" + kode, "aktif=" + aktif,
                alasan.isEmpty() ? "Perubahan status jual barang (soft delete)" : alasan
        ));
    }

    // ==================== USE CASE: PENGADAAN & PENERIMAAN (P2) ====================
    public List<String> getDaftarPemasok() throws SQLException {
        List<String> list = new ArrayList<>();
        try (Connection conn = DatabaseConnection.getConnection();
             PreparedStatement ps = conn.prepareStatement("SELECT id, nama, kontak FROM pemasok ORDER BY id ASC");
             ResultSet rs = ps.executeQuery()) {
            while (rs.next()) {
                list.add(rs.getInt("id") + " - " + rs.getString("nama") + " (" + rs.getString("kontak") + ")");
            }
        }
        return list;
    }

    public void catatPenerimaanBarang(int adminId, String noFaktur, int pemasokId, String kodeBarang,
                                      int jmlFaktur, int jmlBaik, int jmlRusak, String statusBayar,
                                      LocalDate jatuhTempo, String catatan) throws SQLException {
        if (jmlBaik + jmlRusak != jmlFaktur) {
            throw new IllegalArgumentException("Jumlah baik + jumlah rusak harus sama dengan jumlah faktur (" + jmlFaktur + ").");
        }
        try (Connection conn = DatabaseConnection.getConnection()) {
            conn.setAutoCommit(false);
            try {
                String sqlPen = "INSERT INTO penerimaan (no_faktur, pemasok_id, tanggal, status_verifikasi, status_bayar, jatuh_tempo, dibuat_oleh, diverifikasi_oleh) " +
                                "VALUES (?, ?, ?, 'menunggu', ?, ?, ?, NULL)";
                int penId;
                try (PreparedStatement ps = conn.prepareStatement(sqlPen, Statement.RETURN_GENERATED_KEYS)) {
                    ps.setString(1, noFaktur);
                    ps.setInt(2, pemasokId);
                    ps.setDate(3, Date.valueOf(LocalDate.now()));
                    ps.setString(4, statusBayar.toLowerCase());
                    if ("utang".equalsIgnoreCase(statusBayar) && jatuhTempo != null) {
                        ps.setDate(5, Date.valueOf(jatuhTempo));
                    } else {
                        ps.setNull(5, Types.DATE);
                    }
                    ps.setInt(6, adminId);
                    ps.executeUpdate();
                    try (ResultSet keys = ps.getGeneratedKeys()) {
                        keys.next();
                        penId = keys.getInt(1);
                    }
                }
                String sqlDet = "INSERT INTO detail_penerimaan (penerimaan_id, kode_barang, jumlah_faktur, jumlah_baik, jumlah_rusak, catatan) VALUES (?, ?, ?, ?, ?, ?)";
                try (PreparedStatement psDet = conn.prepareStatement(sqlDet)) {
                    psDet.setInt(1, penId);
                    psDet.setString(2, kodeBarang);
                    psDet.setInt(3, jmlFaktur);
                    psDet.setInt(4, jmlBaik);
                    psDet.setInt(5, jmlRusak);
                    psDet.setString(6, catatan);
                    psDet.executeUpdate();
                }
                conn.commit();
            } catch (SQLException e) {
                conn.rollback();
                throw e;
            } finally {
                conn.setAutoCommit(true);
            }
        }
    }

    public List<Object[]> getDaftarPenerimaan() throws SQLException {
        String sql = "SELECT p.id, p.no_faktur, pm.nama AS pemasok, p.tanggal, dp.kode_barang, " +
                     "dp.jumlah_faktur, dp.jumlah_baik, dp.jumlah_rusak, p.status_verifikasi, p.status_bayar, p.jatuh_tempo " +
                     "FROM penerimaan p JOIN pemasok pm ON p.pemasok_id = pm.id " +
                     "JOIN detail_penerimaan dp ON dp.penerimaan_id = p.id ORDER BY p.id DESC";
        List<Object[]> list = new ArrayList<>();
        try (Connection conn = DatabaseConnection.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql);
             ResultSet rs = ps.executeQuery()) {
            while (rs.next()) {
                list.add(new Object[]{
                        rs.getInt("id"),
                        rs.getString("no_faktur"),
                        rs.getString("pemasok"),
                        rs.getDate("tanggal"),
                        rs.getString("kode_barang"),
                        rs.getInt("jumlah_faktur"),
                        rs.getInt("jumlah_baik"),
                        rs.getInt("jumlah_rusak"),
                        rs.getString("status_verifikasi"),
                        rs.getString("status_bayar"),
                        rs.getDate("jatuh_tempo")
                });
            }
        }
        return list;
    }

    public void verifikasiPenerimaanPemilik(Pengguna pemilik, int penerimaanId, boolean disetujui) throws SQLException {
        if (!"pemilik".equalsIgnoreCase(pemilik.getPeran())) {
            throw new SecurityException("Akses Ditolak: Hanya Pemilik yang dapat memverifikasi penerimaan barang.");
        }
        try (Connection conn = DatabaseConnection.getConnection()) {
            conn.setAutoCommit(false);
            try {
                String statusBaru = disetujui ? "disetujui" : "ditolak";
                try (PreparedStatement ps = conn.prepareStatement("UPDATE penerimaan SET status_verifikasi = ?, diverifikasi_oleh = ? WHERE id = ? AND status_verifikasi = 'menunggu'")) {
                    ps.setString(1, statusBaru);
                    ps.setInt(2, pemilik.getId());
                    ps.setInt(3, penerimaanId);
                    if (ps.executeUpdate() == 0) {
                        throw new IllegalStateException("Penerimaan sudah diverifikasi sebelumnya.");
                    }
                }
                if (disetujui) {
                    try (PreparedStatement psGet = conn.prepareStatement("SELECT kode_barang, jumlah_baik FROM detail_penerimaan WHERE penerimaan_id = ?")) {
                        psGet.setInt(1, penerimaanId);
                        try (ResultSet rs = psGet.executeQuery()) {
                            while (rs.next()) {
                                int baik = rs.getInt("jumlah_baik");
                                if (baik > 0) {
                                    try (PreparedStatement psStok = conn.prepareStatement("UPDATE barang SET stok = stok + ? WHERE kode = ?")) {
                                        psStok.setInt(1, baik);
                                        psStok.setString(2, rs.getString("kode_barang"));
                                        psStok.executeUpdate();
                                    }
                                }
                            }
                        }
                    }
                }
                conn.commit();
            } catch (SQLException e) {
                conn.rollback();
                throw e;
            } finally {
                conn.setAutoCommit(true);
            }
        }
    }

    public void lunasiUtangPenerimaan(Pengguna user, int penerimaanId, String alasan) throws SQLException {
        try (Connection conn = DatabaseConnection.getConnection();
             PreparedStatement ps = conn.prepareStatement("UPDATE penerimaan SET status_bayar = 'tunai' WHERE id = ? AND status_bayar = 'utang'")) {
            ps.setInt(1, penerimaanId);
            if (ps.executeUpdate() == 0) {
                throw new IllegalStateException("Faktur tidak berstatus utang.");
            }
        }
        catatJejakPerubahan(new JejakPerubahan(
                user.getId(), "penerimaan", "PELUNASAN_UTANG",
                "penerimaan_id=" + penerimaanId + ", status_bayar=utang",
                "status_bayar=tunai (lunas)",
                alasan.isEmpty() ? "Pelunasan utang dagang ke pemasok" : alasan
        ));
    }

    // ==================== USE CASE: RETUR BARANG (P5) ====================
    public void ajukanRetur(String noTransaksi, String kodeBarang, int jumlah, String alasan, String tindakan, boolean layakJual) throws SQLException {
        try (Connection conn = DatabaseConnection.getConnection()) {
            int trxId;
            Timestamp waktuTrx;
            try (PreparedStatement ps = conn.prepareStatement("SELECT id, waktu FROM transaksi WHERE no_transaksi = ?")) {
                ps.setString(1, noTransaksi.trim());
                try (ResultSet rs = ps.executeQuery()) {
                    if (!rs.next()) {
                        throw new IllegalArgumentException("Retur ditolak: Nomor transaksi tidak ditemukan.");
                    }
                    trxId = rs.getInt("id");
                    waktuTrx = rs.getTimestamp("waktu");
                }
            }
            long hariSelisih = ChronoUnit.DAYS.between(waktuTrx.toLocalDateTime().toLocalDate(), LocalDate.now());
            if (hariSelisih > 2) {
                throw new IllegalArgumentException("Retur ditolak: Melewati batas maksimal 2 hari setelah pembelian (" + hariSelisih + " hari).");
            }
            String noRetur = "RTR-" + System.currentTimeMillis();
            String sql = "INSERT INTO retur (no_retur, transaksi_id, kode_barang, jumlah, alasan, tindakan, layak_jual, status, disetujui_oleh) " +
                         "VALUES (?, ?, ?, ?, ?, ?, ?, 'menunggu', NULL)";
            try (PreparedStatement ps = conn.prepareStatement(sql)) {
                ps.setString(1, noRetur);
                ps.setInt(2, trxId);
                ps.setString(3, kodeBarang);
                ps.setInt(4, jumlah);
                ps.setString(5, alasan);
                ps.setString(6, tindakan);
                ps.setInt(7, layakJual ? 1 : 0);
                ps.executeUpdate();
            }
        }
    }

    public List<Object[]> getDaftarRetur() throws SQLException {
        String sql = "SELECT r.id, r.no_retur, t.no_transaksi, r.kode_barang, r.jumlah, r.alasan, r.tindakan, r.layak_jual, r.status " +
                     "FROM retur r JOIN transaksi t ON r.transaksi_id = t.id ORDER BY r.id DESC";
        List<Object[]> list = new ArrayList<>();
        try (Connection conn = DatabaseConnection.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql);
             ResultSet rs = ps.executeQuery()) {
            while (rs.next()) {
                list.add(new Object[]{
                        rs.getInt("id"),
                        rs.getString("no_retur"),
                        rs.getString("no_transaksi"),
                        rs.getString("kode_barang"),
                        rs.getInt("jumlah"),
                        rs.getString("alasan"),
                        rs.getString("tindakan"),
                        rs.getBoolean("layak_jual") ? "Layak Jual" : "Rusak/Kerugian",
                        rs.getString("status")
                });
            }
        }
        return list;
    }

    public void verifikasiReturPemilik(Pengguna pemilik, int returId, boolean disetujui) throws SQLException {
        if (!"pemilik".equalsIgnoreCase(pemilik.getPeran())) {
            throw new SecurityException("Akses Ditolak: Hanya Pemilik yang dapat menyetujui retur.");
        }
        try (Connection conn = DatabaseConnection.getConnection()) {
            conn.setAutoCommit(false);
            try {
                String kodeBarang;
                int jumlah;
                boolean layakJual;
                try (PreparedStatement psGet = conn.prepareStatement("SELECT kode_barang, jumlah, layak_jual, status FROM retur WHERE id = ?")) {
                    psGet.setInt(1, returId);
                    try (ResultSet rs = psGet.executeQuery()) {
                        if (!rs.next()) throw new IllegalArgumentException("Data retur tidak ditemukan.");
                        if (!"menunggu".equalsIgnoreCase(rs.getString("status"))) {
                            throw new IllegalStateException("Retur ini sudah diproses sebelumnya.");
                        }
                        kodeBarang = rs.getString("kode_barang");
                        jumlah = rs.getInt("jumlah");
                        layakJual = rs.getBoolean("layak_jual");
                    }
                }
                try (PreparedStatement psUpd = conn.prepareStatement("UPDATE retur SET status = ?, disetujui_oleh = ? WHERE id = ?")) {
                    psUpd.setString(1, disetujui ? "disetujui" : "ditolak");
                    psUpd.setInt(2, pemilik.getId());
                    psUpd.setInt(3, returId);
                    psUpd.executeUpdate();
                }
                // Aturan P5: Hanya barang layak jual yang masuk kembali ke stok tersedia
                if (disetujui && layakJual) {
                    try (PreparedStatement psStok = conn.prepareStatement("UPDATE barang SET stok = stok + ? WHERE kode = ?")) {
                        psStok.setInt(1, jumlah);
                        psStok.setString(2, kodeBarang);
                        psStok.executeUpdate();
                    }
                }
                conn.commit();
            } catch (SQLException e) {
                conn.rollback();
                throw e;
            } finally {
                conn.setAutoCommit(true);
            }
        }
    }

    // ==================== USE CASE: LAPORAN & AUDIT TRAIL (P6) ====================
    public String getRingkasanLaporan(String periode) throws SQLException {
        String filterWaktu = "";
        if ("Harian".equalsIgnoreCase(periode)) {
            filterWaktu = "WHERE DATE(waktu) = CURDATE()";
        } else if ("Mingguan".equalsIgnoreCase(periode)) {
            filterWaktu = "WHERE waktu >= DATE_SUB(NOW(), INTERVAL 7 DAY)";
        } else if ("Bulanan".equalsIgnoreCase(periode)) {
            filterWaktu = "WHERE MONTH(waktu) = MONTH(CURDATE()) AND YEAR(waktu) = YEAR(CURDATE())";
        }

        StringBuilder sb = new StringBuilder();
        try (Connection conn = DatabaseConnection.getConnection();
             Statement st = conn.createStatement()) {
            try (ResultSet rs = st.executeQuery("SELECT COUNT(*) AS jml, COALESCE(SUM(total),0) AS omzet FROM transaksi " + filterWaktu)) {
                if (rs.next()) {
                    sb.append("=== LAPORAN PENJUALAN (").append(periode.toUpperCase()).append(") ===\n");
                    sb.append("Jumlah Transaksi : ").append(rs.getInt("jml")).append("\n");
                    sb.append(String.format("Total Omzet      : Rp%,d\n\n", rs.getLong("omzet")));
                }
            }
            sb.append("--- Komposisi Metode Bayar ---\n");
            try (ResultSet rs = st.executeQuery("SELECT metode_bayar, COUNT(*) AS jml, COALESCE(SUM(total),0) AS tot FROM transaksi " + filterWaktu + " GROUP BY metode_bayar")) {
                while (rs.next()) {
                    sb.append(String.format("- %-10s : %d trx (Rp%,d)\n", rs.getString("metode_bayar").toUpperCase(), rs.getInt("jml"), rs.getLong("tot")));
                }
            }
            sb.append("\n--- Barang Terlaris ---\n");
            try (ResultSet rs = st.executeQuery("SELECT b.nama, SUM(dt.jumlah) AS qty FROM detail_transaksi dt JOIN barang b ON dt.kode_barang = b.kode GROUP BY b.kode, b.nama ORDER BY qty DESC LIMIT 5")) {
                while (rs.next()) {
                    sb.append(String.format("- %-20s : %d terjual\n", rs.getString("nama"), rs.getInt("qty")));
                }
            }
        }
        return sb.toString();
    }

    public List<Object[]> getLaporanLabaKotor() throws SQLException {
        String sql = "SELECT b.kode, b.nama, SUM(dt.jumlah) AS qty_terjual, " +
                     "SUM(dt.harga_satuan * dt.jumlah) AS omzet, " +
                     "SUM((dt.harga_satuan - dt.harga_beli) * dt.jumlah) AS laba_kotor " +
                     "FROM detail_transaksi dt JOIN barang b ON dt.kode_barang = b.kode " +
                     "GROUP BY b.kode, b.nama ORDER BY laba_kotor DESC";
        List<Object[]> list = new ArrayList<>();
        try (Connection conn = DatabaseConnection.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql);
             ResultSet rs = ps.executeQuery()) {
            while (rs.next()) {
                list.add(new Object[]{
                        rs.getString("kode"),
                        rs.getString("nama"),
                        rs.getInt("qty_terjual"),
                        rs.getLong("omzet"),
                        rs.getLong("laba_kotor")
                });
            }
        }
        return list;
    }

    public void catatJejakPerubahan(JejakPerubahan jp) throws SQLException {
        String sql = "INSERT INTO jejak_perubahan (waktu, pengguna_id, tabel, aksi, nilai_lama, nilai_baru, alasan) VALUES (?, ?, ?, ?, ?, ?, ?)";
        try (Connection conn = DatabaseConnection.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setTimestamp(1, Timestamp.valueOf(jp.getWaktu()));
            ps.setInt(2, jp.getPenggunaId());
            ps.setString(3, jp.getTabel());
            ps.setString(4, jp.getAksi());
            ps.setString(5, jp.getNilaiLama());
            ps.setString(6, jp.getNilaiBaru());
            ps.setString(7, jp.getAlasan());
            ps.executeUpdate();
        }
    }

    public List<Object[]> getDaftarJejakPerubahan() throws SQLException {
        String sql = "SELECT j.id, j.waktu, p.nama AS pelaku, j.tabel, j.aksi, j.nilai_lama, j.nilai_baru, j.alasan " +
                     "FROM jejak_perubahan j JOIN pengguna p ON j.pengguna_id = p.id ORDER BY j.id DESC";
        List<Object[]> list = new ArrayList<>();
        try (Connection conn = DatabaseConnection.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql);
             ResultSet rs = ps.executeQuery()) {
            while (rs.next()) {
                list.add(new Object[]{
                        rs.getInt("id"),
                        rs.getTimestamp("waktu"),
                        rs.getString("pelaku"),
                        rs.getString("tabel"),
                        rs.getString("aksi"),
                        rs.getString("nilai_lama"),
                        rs.getString("nilai_baru"),
                        rs.getString("alasan")
                });
            }
        }
        return list;
    }
}