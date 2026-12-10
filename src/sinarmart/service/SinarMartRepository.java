package sinarmart.service;

import sinarmart.model.DetailTransaksi;
import sinarmart.model.JejakPerubahan;
import sinarmart.model.Pengguna;
import sinarmart.model.Transaksi;

import java.sql.*;
import java.time.LocalDate;
import java.time.format.DateTimeFormatter;
import java.time.temporal.ChronoUnit;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

public class SinarMartRepository {

    public void siapkanDatabaseDanAkunUji() {
        try (Connection conn = DatabaseConnection.getConnection();
             Statement st = conn.createStatement()) {
            try { st.execute("ALTER TABLE pengguna MODIFY peran VARCHAR(30) NOT NULL"); } catch (SQLException ignored) {}
            try { st.execute("ALTER TABLE penerimaan MODIFY status_bayar ENUM('tunai','utang','lunas') NOT NULL DEFAULT 'tunai'"); } catch (SQLException ignored) {}
            try { st.execute("ALTER TABLE penerimaan MODIFY jatuh_tempo DATE NULL, MODIFY diverifikasi_oleh INT(11) NULL"); } catch (SQLException ignored) {}
            try { st.execute("ALTER TABLE retur MODIFY disetujui_oleh INT(11) NULL"); } catch (SQLException ignored) {}
            try { st.execute("ALTER TABLE shift MODIFY waktu_tutup DATETIME NULL, MODIFY uang_fisik DECIMAL(12,2) NULL, MODIFY selisih DECIMAL(12,2) NULL, MODIFY catatan_klarifikasi TEXT NULL"); } catch (SQLException ignored) {}
            try { st.execute("ALTER TABLE transaksi MODIFY kunci_idempoten VARCHAR(64) NULL"); } catch (SQLException ignored) {}
            try { st.execute("ALTER TABLE transaksi ADD COLUMN status ENUM('lunas','diduga_duplikat') NOT NULL DEFAULT 'lunas'"); } catch (SQLException ignored) {}
            try { st.execute("ALTER TABLE transaksi ADD COLUMN no_referensi VARCHAR(60) NULL"); } catch (SQLException ignored) {}

            st.execute("CREATE TABLE IF NOT EXISTS pesanan_pembelian (" +
                    "id INT(11) AUTO_INCREMENT PRIMARY KEY, " +
                    "no_po VARCHAR(30) NOT NULL UNIQUE, " +
                    "pemasok_id INT(11) NOT NULL, " +
                    "kode_barang VARCHAR(20) NOT NULL, " +
                    "jumlah_pesan INT(11) NOT NULL, " +
                    "tanggal_pesan DATE NOT NULL, " +
                    "status_po VARCHAR(45) NOT NULL DEFAULT 'Menunggu Penerimaan', " +
                    "catatan_pemasok VARCHAR(255) NULL, " +
                    "dibuat_oleh INT(11) NOT NULL)");
            try { st.execute("ALTER TABLE pesanan_pembelian ADD COLUMN catatan_pemasok VARCHAR(255) NULL"); } catch (SQLException ignored) {}

            st.execute("CREATE TABLE IF NOT EXISTS retur_pemasok (" +
                    "id INT(11) AUTO_INCREMENT PRIMARY KEY, " +
                    "no_retur_pemasok VARCHAR(30) NOT NULL UNIQUE, " +
                    "penerimaan_id INT(11) NOT NULL, " +
                    "pemasok_id INT(11) NOT NULL, " +
                    "kode_barang VARCHAR(20) NOT NULL, " +
                    "jumlah_rusak INT(11) NOT NULL, " +
                    "alasan VARCHAR(255) NOT NULL, " +
                    "status_klaim VARCHAR(60) NOT NULL DEFAULT 'Menunggu Klaim Pemasok', " +
                    "diverifikasi_oleh INT(11) NOT NULL)");
            try { st.execute("ALTER TABLE retur_pemasok MODIFY status_klaim VARCHAR(60) NOT NULL DEFAULT 'Menunggu Klaim Pemasok'"); } catch (SQLException ignored) {}

            insertAkunJikaBelumAda(conn, "Pemilik Sinar Mart", "owner", "owner123", "pemilik", 1);
            insertAkunJikaBelumAda(conn, "Rina (Kasir 1)", "kasir1", "kasir123", "kasir", 1);
            insertAkunJikaBelumAda(conn, "Budi (Admin Gudang)", "gudang1", "gudang123", "admin_gudang", 1);
            insertAkunJikaBelumAda(conn, "PT Sumber Sembako (Pemasok 1)", "pemasok1", "pemasok123", "pemasok", 1);
            insertAkunJikaBelumAda(conn, "CV Tirta Segar (Pemasok 2)", "pemasok2", "pemasok123", "pemasok", 1);
            insertAkunJikaBelumAda(conn, "Kasir Nonaktif", "nonaktif1", "nonaktif123", "kasir", 0);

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

    public void tambahBarangBaru(String kode, String nama, String kategori, String satuan,
                                 long hargaBeli, long hargaJual, int stokAwal, int stokMinimum) throws SQLException {
        if (kode.isEmpty() || nama.isEmpty()) {
            throw new IllegalArgumentException("Kode barcode dan nama barang wajib diisi.");
        }
        if (hargaBeli < 0 || hargaJual < 0 || stokAwal < 0 || stokMinimum < 0) {
            throw new IllegalArgumentException("Harga dan stok tidak boleh bernilai negatif.");
        }
        if (hargaJual < hargaBeli) {
            throw new IllegalArgumentException("Harga jual tidak boleh lebih rendah dari harga beli kecuali disetujui Pemilik.");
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
            String sql = "INSERT INTO barang (kode, nama, kategori, satuan, harga_beli, harga_jual, stok, stok_minimum, aktif) " +
                         "VALUES (?, ?, ?, ?, ?, ?, ?, ?, 1)";
            try (PreparedStatement ps = conn.prepareStatement(sql)) {
                ps.setString(1, kode);
                ps.setString(2, nama);
                ps.setString(3, kategori);
                ps.setString(4, satuan);
                ps.setLong(5, hargaBeli);
                ps.setLong(6, hargaJual);
                ps.setInt(7, stokAwal);
                ps.setInt(8, stokMinimum);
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
                throw new IllegalArgumentException("Harga jual (Rp" + hargaJualBaru + ") lebih rendah dari harga beli (Rp" + hargaBeli + "). Centang otorisasi khusus Pemilik.");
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

    // ==================== USE CASE: PURCHASE ORDER / PO (P2b) ====================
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

    public String buatPurchaseOrder(Pengguna adminGudang, int pemasokId, String kodeBarang, int jumlahPesan) throws SQLException {
        adminGudang.pastikanBerwenang("PENGADAAN");
        if (jumlahPesan <= 0) {
            throw new IllegalArgumentException("Jumlah pesanan PO harus lebih dari 0.");
        }
        try (Connection conn = DatabaseConnection.getConnection()) {
            String namaBarang;
            try (PreparedStatement psCek = conn.prepareStatement("SELECT nama FROM barang WHERE kode = ?")) {
                psCek.setString(1, kodeBarang);
                try (ResultSet rs = psCek.executeQuery()) {
                    if (!rs.next()) throw new IllegalArgumentException("Kode barang tidak ditemukan.");
                    namaBarang = rs.getString("nama");
                }
            }

            String tglKode = LocalDate.now().format(DateTimeFormatter.BASIC_ISO_DATE);
            int urutan = 1;
            try (PreparedStatement psCnt = conn.prepareStatement("SELECT COUNT(*) FROM pesanan_pembelian WHERE no_po LIKE ?")) {
                psCnt.setString(1, "PO-" + tglKode + "-%");
                try (ResultSet rs = psCnt.executeQuery()) {
                    if (rs.next()) urutan = rs.getInt(1) + 1;
                }
            }
            String noPo = String.format("PO-%s-%04d", tglKode, urutan);

            String sql = "INSERT INTO pesanan_pembelian (no_po, pemasok_id, kode_barang, jumlah_pesan, tanggal_pesan, status_po, dibuat_oleh) " +
                         "VALUES (?, ?, ?, ?, ?, 'Menunggu Penerimaan', ?)";
            try (PreparedStatement ps = conn.prepareStatement(sql)) {
                ps.setString(1, noPo);
                ps.setInt(2, pemasokId);
                ps.setString(3, kodeBarang);
                ps.setInt(4, jumlahPesan);
                ps.setDate(5, Date.valueOf(LocalDate.now()));
                ps.setInt(6, adminGudang.getId());
                ps.executeUpdate();
            }

            catatJejakPerubahan(new JejakPerubahan(
                    adminGudang.getId(), "pesanan_pembelian", "BUAT_PO",
                    "-",
                    noPo + " | " + kodeBarang + " (" + namaBarang + ") qty=" + jumlahPesan + " | status=Menunggu Penerimaan",
                    "Penerbitan dokumen PO pengadaan barang di bawah stok minimum"
            ));
            return noPo;
        }
    }

    public List<Object[]> getDaftarPurchaseOrder() throws SQLException {
        String sql = "SELECT po.id, po.no_po, po.tanggal_pesan, po.pemasok_id, pm.nama AS pemasok, " +
                     "po.kode_barang, b.nama AS nama_barang, po.jumlah_pesan, po.status_po, COALESCE(po.catatan_pemasok, '-') AS catatan_pemasok " +
                     "FROM pesanan_pembelian po " +
                     "JOIN pemasok pm ON po.pemasok_id = pm.id " +
                     "JOIN barang b ON po.kode_barang = b.kode " +
                     "ORDER BY po.id DESC";
        List<Object[]> list = new ArrayList<>();
        try (Connection conn = DatabaseConnection.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql);
             ResultSet rs = ps.executeQuery()) {
            while (rs.next()) {
                list.add(new Object[]{
                        rs.getInt("id"),
                        rs.getString("no_po"),
                        rs.getDate("tanggal_pesan"),
                        rs.getInt("pemasok_id") + " - " + rs.getString("pemasok"),
                        rs.getString("kode_barang"),
                        rs.getString("nama_barang"),
                        rs.getInt("jumlah_pesan"),
                        rs.getString("status_po"),
                        rs.getString("catatan_pemasok")
                });
            }
        }
        return list;
    }

    // ==================== PORTAL PEMASOK: LIHAT ORDERAN & TERIMA / KIRIM / TOLAK PO ====================
    public List<Object[]> getDaftarOrderanPemasok(Integer pemasokId, String filterStatus) throws SQLException {
        StringBuilder sql = new StringBuilder(
                "SELECT po.id, po.no_po, po.tanggal_pesan, po.pemasok_id, pm.nama AS pemasok, " +
                "po.kode_barang, b.nama AS nama_barang, b.satuan, b.harga_beli, " +
                "po.jumlah_pesan, (b.harga_beli * po.jumlah_pesan) AS estimasi_tagihan, " +
                "po.status_po, COALESCE(po.catatan_pemasok, '-') AS catatan_pemasok " +
                "FROM pesanan_pembelian po " +
                "JOIN pemasok pm ON po.pemasok_id = pm.id " +
                "JOIN barang b ON po.kode_barang = b.kode WHERE 1=1 "
        );

        if (pemasokId != null && pemasokId > 0) {
            sql.append("AND po.pemasok_id = ").append(pemasokId).append(" ");
        }
        if (filterStatus != null && !"Semua Orderan".equalsIgnoreCase(filterStatus)) {
            if ("Orderan Baru (Menunggu Respon)".equalsIgnoreCase(filterStatus)) {
                sql.append("AND po.status_po = 'Menunggu Penerimaan' ");
            } else {
                sql.append("AND po.status_po = '").append(filterStatus.replace("'", "''")).append("' ");
            }
        }
        sql.append("ORDER BY po.id DESC");

        List<Object[]> list = new ArrayList<>();
        try (Connection conn = DatabaseConnection.getConnection();
             Statement st = conn.createStatement();
             ResultSet rs = st.executeQuery(sql.toString())) {
            while (rs.next()) {
                list.add(new Object[]{
                        rs.getInt("id"),
                        rs.getString("no_po"),
                        rs.getDate("tanggal_pesan"),
                        rs.getInt("pemasok_id") + " - " + rs.getString("pemasok"),
                        rs.getString("kode_barang"),
                        rs.getString("nama_barang"),
                        rs.getInt("jumlah_pesan") + " " + rs.getString("satuan"),
                        rs.getLong("harga_beli"),
                        rs.getLong("estimasi_tagihan"),
                        rs.getString("status_po"),
                        rs.getString("catatan_pemasok")
                });
            }
        }
        return list;
    }

    public void responOrderanPemasok(int penggunaId, int poId, String statusBaru, String catatanPemasok) throws SQLException {
        try (Connection conn = DatabaseConnection.getConnection()) {
            String noPo, statusLama;
            try (PreparedStatement psGet = conn.prepareStatement("SELECT no_po, status_po FROM pesanan_pembelian WHERE id = ?")) {
                psGet.setInt(1, poId);
                try (ResultSet rs = psGet.executeQuery()) {
                    if (!rs.next()) {
                        throw new IllegalArgumentException("Data Purchase Order tidak ditemukan.");
                    }
                    noPo = rs.getString("no_po");
                    statusLama = rs.getString("status_po");
                }
            }

            if ("Selesai Diterima".equalsIgnoreCase(statusLama) || "Penerimaan Ditolak".equalsIgnoreCase(statusLama)) {
                throw new IllegalStateException("Orderan " + noPo + " sudah selesai diverifikasi gudang dan tidak dapat diubah lagi.");
            }

            String catatanFinal = (catatanPemasok == null || catatanPemasok.trim().isEmpty())
                    ? "Dikonfirmasi oleh Pemasok"
                    : catatanPemasok.trim();

            try (PreparedStatement psUpd = conn.prepareStatement(
                    "UPDATE pesanan_pembelian SET status_po = ?, catatan_pemasok = ? WHERE id = ?")) {
                psUpd.setString(1, statusBaru);
                psUpd.setString(2, catatanFinal);
                psUpd.setInt(3, poId);
                psUpd.executeUpdate();
            }

            catatJejakPerubahan(new JejakPerubahan(
                    penggunaId,
                    "pesanan_pembelian",
                    "RESPON_PO_PEMASOK",
                    "no_po=" + noPo + ", status=" + statusLama,
                    "no_po=" + noPo + ", status=" + statusBaru,
                    catatanFinal
            ));
        }
    }

    public List<Object[]> getDaftarReturPemasokByPemasok(Integer pemasokId) throws SQLException {
        StringBuilder sql = new StringBuilder(
                "SELECT rp.id, rp.no_retur_pemasok, p.no_faktur, pm.nama AS pemasok, " +
                "rp.kode_barang, b.nama AS nama_barang, rp.jumlah_rusak, rp.alasan, rp.status_klaim " +
                "FROM retur_pemasok rp " +
                "JOIN penerimaan p ON rp.penerimaan_id = p.id " +
                "JOIN pemasok pm ON rp.pemasok_id = pm.id " +
                "JOIN barang b ON rp.kode_barang = b.kode "
        );
        if (pemasokId != null && pemasokId > 0) {
            sql.append("WHERE rp.pemasok_id = ").append(pemasokId).append(" ");
        }
        sql.append("ORDER BY rp.id DESC");

        List<Object[]> list = new ArrayList<>();
        try (Connection conn = DatabaseConnection.getConnection();
             Statement st = conn.createStatement();
             ResultSet rs = st.executeQuery(sql.toString())) {
            while (rs.next()) {
                list.add(new Object[]{
                        rs.getInt("id"),
                        rs.getString("no_retur_pemasok"),
                        rs.getString("no_faktur"),
                        rs.getString("pemasok"),
                        rs.getString("kode_barang") + " - " + rs.getString("nama_barang"),
                        rs.getInt("jumlah_rusak"),
                        rs.getString("alasan"),
                        rs.getString("status_klaim")
                });
            }
        }
        return list;
    }

    public void selesaikanKlaimReturPemasok(int penggunaId, int returPemasokId, String keputusanKlaim) throws SQLException {
        try (Connection conn = DatabaseConnection.getConnection()) {
            String noKlaim, statusLama;
            try (PreparedStatement psGet = conn.prepareStatement("SELECT no_retur_pemasok, status_klaim FROM retur_pemasok WHERE id = ?")) {
                psGet.setInt(1, returPemasokId);
                try (ResultSet rs = psGet.executeQuery()) {
                    if (!rs.next()) throw new IllegalArgumentException("Data klaim retur pemasok tidak ditemukan.");
                    noKlaim = rs.getString("no_retur_pemasok");
                    statusLama = rs.getString("status_klaim");
                }
            }

            try (PreparedStatement psUpd = conn.prepareStatement("UPDATE retur_pemasok SET status_klaim = ? WHERE id = ?")) {
                psUpd.setString(1, keputusanKlaim);
                psUpd.setInt(2, returPemasokId);
                psUpd.executeUpdate();
            }

            catatJejakPerubahan(new JejakPerubahan(
                    penggunaId,
                    "retur_pemasok",
                    "PROSES_KLAIM_RETUR_PEMASOK",
                    "no_klaim=" + noKlaim + ", status=" + statusLama,
                    "no_klaim=" + noKlaim + ", status=" + keputusanKlaim,
                    "Konfirmasi tindak lanjut barang rusak oleh Pemasok"
            ));
        }
    }

    // ==================== USE CASE: PENERIMAAN BARANG & VERIFIKASI (P2c-P2e) ====================
    public void catatPenerimaanBarang(int adminId, String noFakturOrPo, int pemasokId, String kodeBarang,
                                      int jmlFaktur, int jmlBaik, int jmlRusak, String statusBayar,
                                      LocalDate jatuhTempo, String catatan) throws SQLException {
        if (noFakturOrPo.isEmpty()) throw new IllegalArgumentException("Nomor PO / Faktur wajib diisi.");
        if (jmlFaktur <= 0) throw new IllegalArgumentException("Jumlah faktur harus lebih dari 0.");
        if (jmlBaik < 0 || jmlRusak < 0 || (jmlBaik + jmlRusak != jmlFaktur)) {
            throw new IllegalArgumentException("Jumlah baik (" + jmlBaik + ") + jumlah rusak (" + jmlRusak + ") harus sama dengan jumlah faktur (" + jmlFaktur + ").");
        }
        if ("utang".equalsIgnoreCase(statusBayar) && jatuhTempo == null) {
            throw new IllegalArgumentException("Tanggal jatuh tempo wajib diisi untuk pembayaran Utang Dagang.");
        }

        try (Connection conn = DatabaseConnection.getConnection()) {
            conn.setAutoCommit(false);
            try {
                String sqlPen = "INSERT INTO penerimaan (no_faktur, pemasok_id, tanggal, status_verifikasi, status_bayar, jatuh_tempo, dibuat_oleh, diverifikasi_oleh) " +
                                "VALUES (?, ?, ?, 'menunggu', ?, ?, ?, NULL)";
                int penId;
                try (PreparedStatement ps = conn.prepareStatement(sqlPen, Statement.RETURN_GENERATED_KEYS)) {
                    ps.setString(1, noFakturOrPo);
                    ps.setInt(2, pemasokId);
                    ps.setDate(3, Date.valueOf(LocalDate.now()));
                    ps.setString(4, statusBayar.toLowerCase());
                    if ("utang".equalsIgnoreCase(statusBayar)) {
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

                try (PreparedStatement psPo = conn.prepareStatement("UPDATE pesanan_pembelian SET status_po = 'Menunggu Verifikasi Pemilik' WHERE no_po = ?")) {
                    psPo.setString(1, noFakturOrPo);
                    psPo.executeUpdate();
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
        String sql = "SELECT p.id, p.no_faktur, pm.nama AS pemasok, p.tanggal, dp.kode_barang, b.nama AS nama_barang, " +
                     "dp.jumlah_faktur, dp.jumlah_baik, dp.jumlah_rusak, p.status_verifikasi, p.status_bayar, p.jatuh_tempo " +
                     "FROM penerimaan p " +
                     "JOIN pemasok pm ON p.pemasok_id = pm.id " +
                     "JOIN detail_penerimaan dp ON dp.penerimaan_id = p.id " +
                     "JOIN barang b ON dp.kode_barang = b.kode " +
                     "ORDER BY p.id DESC";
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
                        rs.getString("kode_barang") + " - " + rs.getString("nama_barang"),
                        rs.getInt("jumlah_faktur"),
                        rs.getInt("jumlah_baik"),
                        rs.getInt("jumlah_rusak"),
                        rs.getString("status_verifikasi"),
                        rs.getString("status_bayar").toUpperCase(),
                        rs.getDate("jatuh_tempo") == null ? "-" : rs.getDate("jatuh_tempo").toString()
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
                String noFaktur;
                int pemasokId;
                try (PreparedStatement psInfo = conn.prepareStatement("SELECT no_faktur, pemasok_id, status_verifikasi FROM penerimaan WHERE id = ?")) {
                    psInfo.setInt(1, penerimaanId);
                    try (ResultSet rs = psInfo.executeQuery()) {
                        if (!rs.next()) throw new IllegalArgumentException("Data penerimaan tidak ditemukan.");
                        if (!"menunggu".equalsIgnoreCase(rs.getString("status_verifikasi"))) {
                            throw new IllegalStateException("Penerimaan ini sudah diverifikasi sebelumnya.");
                        }
                        noFaktur = rs.getString("no_faktur");
                        pemasokId = rs.getInt("pemasok_id");
                    }
                }

                String statusBaru = disetujui ? "disetujui" : "ditolak";
                try (PreparedStatement ps = conn.prepareStatement("UPDATE penerimaan SET status_verifikasi = ?, diverifikasi_oleh = ? WHERE id = ?")) {
                    ps.setString(1, statusBaru);
                    ps.setInt(2, pemilik.getId());
                    ps.setInt(3, penerimaanId);
                    ps.executeUpdate();
                }

                if (disetujui) {
                    try (PreparedStatement psGet = conn.prepareStatement("SELECT kode_barang, jumlah_baik, jumlah_rusak, catatan FROM detail_penerimaan WHERE penerimaan_id = ?")) {
                        psGet.setInt(1, penerimaanId);
                        try (ResultSet rs = psGet.executeQuery()) {
                            while (rs.next()) {
                                String kodeBarang = rs.getString("kode_barang");
                                int baik = rs.getInt("jumlah_baik");
                                int rusak = rs.getInt("jumlah_rusak");
                                String catatan = rs.getString("catatan");

                                if (baik > 0) {
                                    try (PreparedStatement psStok = conn.prepareStatement("UPDATE barang SET stok = stok + ? WHERE kode = ?")) {
                                        psStok.setInt(1, baik);
                                        psStok.setString(2, kodeBarang);
                                        psStok.executeUpdate();
                                    }
                                }

                                if (rusak > 0) {
                                    String noKlaim = "RTRP-" + System.currentTimeMillis() % 100000;
                                    String sqlKlaim = "INSERT INTO retur_pemasok (no_retur_pemasok, penerimaan_id, pemasok_id, kode_barang, jumlah_rusak, alasan, status_klaim, diverifikasi_oleh) " +
                                                      "VALUES (?, ?, ?, ?, ?, ?, 'Menunggu Klaim Pemasok', ?)";
                                    try (PreparedStatement psKlaim = conn.prepareStatement(sqlKlaim)) {
                                        psKlaim.setString(1, noKlaim);
                                        psKlaim.setInt(2, penerimaanId);
                                        psKlaim.setInt(3, pemasokId);
                                        psKlaim.setString(4, kodeBarang);
                                        psKlaim.setInt(5, rusak);
                                        psKlaim.setString(6, catatan == null || catatan.isEmpty() ? "Barang rusak/penyok saat penerimaan" : catatan);
                                        psKlaim.setInt(7, pemilik.getId());
                                        psKlaim.executeUpdate();
                                    }
                                }
                            }
                        }
                    }

                    try (PreparedStatement psPo = conn.prepareStatement("UPDATE pesanan_pembelian SET status_po = 'Selesai Diterima' WHERE no_po = ?")) {
                        psPo.setString(1, noFaktur);
                        psPo.executeUpdate();
                    }
                } else {
                    try (PreparedStatement psPo = conn.prepareStatement("UPDATE pesanan_pembelian SET status_po = 'Penerimaan Ditolak' WHERE no_po = ?")) {
                        psPo.setString(1, noFaktur);
                        psPo.executeUpdate();
                    }
                }

                catatJejakPerubahan(new JejakPerubahan(
                        pemilik.getId(), "penerimaan", "VERIFIKASI_PENERIMAAN",
                        "no_faktur=" + noFaktur + ", status=menunggu",
                        "status=" + statusBaru,
                        disetujui ? "Verifikasi barang masuk disetujui Pemilik" : "Verifikasi barang masuk ditolak Pemilik"
                ));

                conn.commit();
            } catch (SQLException e) {
                conn.rollback();
                throw e;
            } finally {
                conn.setAutoCommit(true);
            }
        }
    }

    public List<Object[]> getDaftarReturPemasok() throws SQLException {
        return getDaftarReturPemasokByPemasok(null);
    }

    public void lunasiUtangPenerimaan(Pengguna user, int penerimaanId, String alasan) throws SQLException {
        user.pastikanBerwenang("PENGADAAN");
        try (Connection conn = DatabaseConnection.getConnection()) {
            String noFaktur;
            try (PreparedStatement psCek = conn.prepareStatement("SELECT no_faktur, status_bayar FROM penerimaan WHERE id = ?")) {
                psCek.setInt(1, penerimaanId);
                try (ResultSet rs = psCek.executeQuery()) {
                    if (!rs.next()) throw new IllegalArgumentException("Data penerimaan tidak ditemukan.");
                    if (!"utang".equalsIgnoreCase(rs.getString("status_bayar"))) {
                        throw new IllegalStateException("Faktur ini tidak berstatus UTANG (status saat ini: " + rs.getString("status_bayar").toUpperCase() + ").");
                    }
                    noFaktur = rs.getString("no_faktur");
                }
            }

            try (PreparedStatement ps = conn.prepareStatement("UPDATE penerimaan SET status_bayar = 'lunas' WHERE id = ?")) {
                ps.setInt(1, penerimaanId);
                ps.executeUpdate();
            }

            catatJejakPerubahan(new JejakPerubahan(
                    user.getId(), "penerimaan", "PELUNASAN_UTANG_DAGANG",
                    "no_faktur=" + noFaktur + ", status_bayar=utang",
                    "status_bayar=lunas",
                    alasan == null || alasan.trim().isEmpty() ? "Pelunasan utang dagang kepada pemasok" : alasan
            ));
        }
    }

    // ==================== HISTORY TRANSAKSI, VALIDASI BARANG AKTIF & SIMPAN POS ====================
    public List<Object[]> getDaftarHistoryTransaksi() throws SQLException {
        String sql = "SELECT t.id, t.no_transaksi, t.waktu, COALESCE(u.nama, 'Kasir') AS kasir, " +
                     "t.subtotal, t.diskon, t.total, t.metode_bayar, COALESCE(t.no_referensi, '-') AS no_ref, " +
                     "t.status, COALESCE(t.kunci_idempoten, '-') AS kunci " +
                     "FROM transaksi t " +
                     "LEFT JOIN shift s ON t.shift_id = s.id " +
                     "LEFT JOIN pengguna u ON s.kasir_id = u.id " +
                     "ORDER BY t.waktu DESC, t.id DESC";
        List<Object[]> list = new ArrayList<>();
        try (Connection conn = DatabaseConnection.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql);
             ResultSet rs = ps.executeQuery()) {
            while (rs.next()) {
                list.add(new Object[]{
                        rs.getInt("id"),
                        rs.getString("no_transaksi"),
                        rs.getTimestamp("waktu"),
                        rs.getString("kasir"),
                        rs.getLong("subtotal"),
                        rs.getLong("diskon"),
                        rs.getLong("total"),
                        rs.getString("metode_bayar").toUpperCase(),
                        rs.getString("no_ref"),
                        rs.getString("status"),
                        rs.getString("kunci")
                });
            }
        }
        return list;
    }

    public void pastikanSemuaBarangAktifDiDb(List<String> kodeBarangs) throws SQLException {
        if (kodeBarangs == null || kodeBarangs.isEmpty()) return;
        try (Connection conn = DatabaseConnection.getConnection();
             PreparedStatement ps = conn.prepareStatement("SELECT nama, aktif FROM barang WHERE kode = ?")) {
            for (String kode : kodeBarangs) {
                ps.setString(1, kode);
                try (ResultSet rs = ps.executeQuery()) {
                    if (!rs.next()) {
                        throw new IllegalArgumentException("Barang dengan kode '" + kode + "' tidak ditemukan di database.");
                    }
                    if (!rs.getBoolean("aktif")) {
                        throw new IllegalStateException("Transaksi ditolak: Barang '" + rs.getString("nama") + "' (" + kode + ") berstatus NONAKTIF dan tidak boleh dijual.");
                    }
                }
            }
        }
    }

    public void simpanTransaksiPosKeMySQL(Transaksi trx, String metodeBayar, String noReferensi) throws SQLException {
        simpanTransaksiPosKeMySQL(trx, metodeBayar, trx.hitungTotal(), noReferensi);
    }

    public void simpanTransaksiPosKeMySQL(Transaksi trx, String metodeBayar, long nominalBayar, String noReferensi) throws SQLException {
        try (Connection conn = DatabaseConnection.getConnection()) {
            // Cegah duplikat jika kunci idempoten sudah pernah tersimpan di MySQL
            if (trx.getKunciUnik() != null && !trx.getKunciUnik().trim().isEmpty()) {
                try (PreparedStatement cek = conn.prepareStatement("SELECT id FROM transaksi WHERE kunci_idempoten = ?")) {
                    cek.setString(1, trx.getKunciUnik().trim());
                    try (ResultSet rs = cek.executeQuery()) {
                        if (rs.next()) return;
                    }
                }
            }

            conn.setAutoCommit(false);
            try {
                int shiftId = 1;
                try (Statement st = conn.createStatement();
                     ResultSet rs = st.executeQuery("SELECT id FROM shift ORDER BY terkunci ASC, id DESC LIMIT 1")) {
                    if (rs.next()) {
                        shiftId = rs.getInt("id");
                    } else {
                        try (PreparedStatement insShift = conn.prepareStatement(
                                "INSERT INTO shift (kasir_id, waktu_buka, modal_awal, terkunci) VALUES (1, NOW(), 200000, 0)",
                                Statement.RETURN_GENERATED_KEYS)) {
                            insShift.executeUpdate();
                            try (ResultSet keys = insShift.getGeneratedKeys()) {
                                if (keys.next()) shiftId = keys.getInt(1);
                            }
                        }
                    }
                }

                String metodeDb = "Transfer Bank".equalsIgnoreCase(metodeBayar) ? "transfer" : metodeBayar.toLowerCase();
                long total = trx.hitungTotal();
                long bayarFinal = nominalBayar > 0 ? nominalBayar : total;
                long kembalian = Math.max(0, bayarFinal - total);

                String sqlTrx = "INSERT INTO transaksi (no_transaksi, kunci_idempoten, shift_id, waktu, subtotal, diskon, total, metode_bayar, nominal_bayar, kembalian, no_referensi, status) " +
                                "VALUES (?, ?, ?, NOW(), ?, ?, ?, ?, ?, ?, ?, 'lunas')";
                int trxId;
                try (PreparedStatement psTrx = conn.prepareStatement(sqlTrx, Statement.RETURN_GENERATED_KEYS)) {
                    psTrx.setString(1, trx.getNomorTransaksi());
                    psTrx.setString(2, trx.getKunciUnik());
                    psTrx.setInt(3, shiftId);
                    psTrx.setLong(4, trx.hitungSubtotal());
                    psTrx.setLong(5, trx.hitungDiskon());
                    psTrx.setLong(6, total);
                    psTrx.setString(7, metodeDb);
                    psTrx.setLong(8, bayarFinal);
                    psTrx.setLong(9, kembalian);
                    psTrx.setString(10, noReferensi);
                    psTrx.executeUpdate();
                    try (ResultSet keys = psTrx.getGeneratedKeys()) {
                        keys.next();
                        trxId = keys.getInt(1);
                    }
                }

                String sqlDet = "INSERT INTO detail_transaksi (transaksi_id, kode_barang, jumlah, harga_satuan, harga_beli) VALUES (?, ?, ?, ?, ?)";
                String sqlStok = "UPDATE barang SET stok = GREATEST(0, stok - ?) WHERE kode = ?";
                try (PreparedStatement psDet = conn.prepareStatement(sqlDet);
                     PreparedStatement psStok = conn.prepareStatement(sqlStok)) {
                    for (DetailTransaksi d : trx.getDaftarDetail()) {
                        psDet.setInt(1, trxId);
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
            } catch (SQLException e) {
                conn.rollback();
                throw e;
            } finally {
                conn.setAutoCommit(true);
            }
        }
    }

    public String getRingkasanDetailTransaksi(int transaksiId) throws SQLException {
        String sql = "SELECT dt.kode_barang, COALESCE(b.nama, dt.kode_barang) AS nama, dt.jumlah, dt.harga_satuan " +
                     "FROM detail_transaksi dt LEFT JOIN barang b ON dt.kode_barang = b.kode " +
                     "WHERE dt.transaksi_id = ?";
        StringBuilder sb = new StringBuilder();
        try (Connection conn = DatabaseConnection.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setInt(1, transaksiId);
            try (ResultSet rs = ps.executeQuery()) {
                while (rs.next()) {
                    long sub = rs.getLong("harga_satuan") * rs.getInt("jumlah");
                    sb.append(String.format("- %s (%s) x%d @ Rp%,d = Rp%,d\n",
                            rs.getString("nama"),
                            rs.getString("kode_barang"),
                            rs.getInt("jumlah"),
                            rs.getLong("harga_satuan"),
                            sub));
                }
            }
        }
        return sb.length() == 0 ? "(Tidak ada detail item)" : sb.toString();
    }

    public void tandaiTransaksiDidugaDuplikat(int penggunaId, List<Integer> transaksiIds, String alasan) throws SQLException {
        if (transaksiIds == null || transaksiIds.isEmpty()) {
            throw new IllegalArgumentException("Pilih minimal satu transaksi yang akan ditandai diduga duplikat.");
        }
        if (alasan == null || alasan.trim().isEmpty()) {
            throw new IllegalArgumentException("Alasan penandaan diduga duplikat wajib diisi.");
        }

        try (Connection conn = DatabaseConnection.getConnection()) {
            conn.setAutoCommit(false);
            try {
                for (int id : transaksiIds) {
                    String noTrx, statusLama;
                    try (PreparedStatement psGet = conn.prepareStatement("SELECT no_transaksi, status FROM transaksi WHERE id = ?")) {
                        psGet.setInt(1, id);
                        try (ResultSet rs = psGet.executeQuery()) {
                            if (!rs.next()) continue;
                            noTrx = rs.getString("no_transaksi");
                            statusLama = rs.getString("status");
                        }
                    }

                    try (PreparedStatement psUpd = conn.prepareStatement("UPDATE transaksi SET status = 'diduga_duplikat' WHERE id = ?")) {
                        psUpd.setInt(1, id);
                        psUpd.executeUpdate();
                    }

                    catatJejakPerubahan(new JejakPerubahan(
                            penggunaId,
                            "transaksi",
                            "TANDAI_DIDUGA_DUPLIKAT",
                            "no_transaksi=" + noTrx + ", status=" + statusLama,
                            "no_transaksi=" + noTrx + ", status=diduga_duplikat",
                            alasan.trim()
                    ));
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

    public List<Integer> siapkanDanDeteksiBuktiKejadian2() throws SQLException {
        try (Connection conn = DatabaseConnection.getConnection()) {
            int kasirId = 1;
            try (PreparedStatement psUser = conn.prepareStatement("SELECT id FROM pengguna WHERE username = 'kasir1' LIMIT 1");
                 ResultSet rs = psUser.executeQuery()) {
                if (rs.next()) kasirId = rs.getInt("id");
            }

            int shiftId;
            try (PreparedStatement psShift = conn.prepareStatement("SELECT id FROM shift WHERE kasir_id = ? ORDER BY id DESC LIMIT 1")) {
                psShift.setInt(1, kasirId);
                try (ResultSet rs = psShift.executeQuery()) {
                    if (rs.next()) {
                        shiftId = rs.getInt("id");
                    } else {
                        try (PreparedStatement insS = conn.prepareStatement(
                                "INSERT INTO shift (kasir_id, waktu_buka, modal_awal, terkunci) VALUES (?, '2026-12-05 08:00:00', 200000, 0)",
                                Statement.RETURN_GENERATED_KEYS)) {
                            insS.executeUpdate();
                            try (ResultSet keys = insS.getGeneratedKeys()) {
                                keys.next();
                                shiftId = keys.getInt(1);
                            }
                        }
                    }
                }
            }

            int id7 = pastikanContohTransaksiBukti2(conn, "TRX-20261205-0007", shiftId, Timestamp.valueOf("2026-12-05 09:41:00"));
            int id8 = pastikanContohTransaksiBukti2(conn, "TRX-20261205-0008", shiftId, Timestamp.valueOf("2026-12-05 09:42:00"));

            List<Integer> ids = new ArrayList<>();
            ids.add(id7);
            ids.add(id8);
            return ids;
        }
    }

    private int pastikanContohTransaksiBukti2(Connection conn, String noTrx, int shiftId, Timestamp waktu) throws SQLException {
        try (PreparedStatement cek = conn.prepareStatement("SELECT id FROM transaksi WHERE no_transaksi = ?")) {
            cek.setString(1, noTrx);
            try (ResultSet rs = cek.executeQuery()) {
                if (rs.next()) return rs.getInt("id");
            }
        }
        String sqlTrx = "INSERT INTO transaksi (no_transaksi, kunci_idempoten, shift_id, waktu, subtotal, diskon, total, metode_bayar, nominal_bayar, kembalian, status) " +
                        "VALUES (?, NULL, ?, ?, 119000, 5950, 113050, 'tunai', 120000, 6950, 'lunas')";
        int trxId;
        try (PreparedStatement ins = conn.prepareStatement(sqlTrx, Statement.RETURN_GENERATED_KEYS)) {
            ins.setString(1, noTrx);
            ins.setInt(2, shiftId);
            ins.setTimestamp(3, waktu);
            ins.executeUpdate();
            try (ResultSet keys = ins.getGeneratedKeys()) {
                keys.next();
                trxId = keys.getInt(1);
            }
        }
        String sqlDet = "INSERT INTO detail_transaksi (transaksi_id, kode_barang, jumlah, harga_satuan, harga_beli) VALUES (?, ?, ?, ?, ?)";
        try (PreparedStatement det = conn.prepareStatement(sqlDet)) {
            det.setInt(1, trxId); det.setString(2, "B001"); det.setInt(3, 1); det.setLong(4, 68000); det.setLong(5, 60000); det.addBatch();
            det.setInt(1, trxId); det.setString(2, "B002"); det.setInt(3, 2); det.setLong(4, 18000); det.setLong(5, 15000); det.addBatch();
            det.setInt(1, trxId); det.setString(2, "B003"); det.setInt(3, 3); det.setLong(4, 5000);  det.setLong(5, 3500);  det.addBatch();
            det.executeBatch();
        }
        return trxId;
    }

    // ==================== USE CASE: RETUR BARANG PELANGGAN (P5 / ATURAN 7) ====================
    public void ajukanRetur(String noTransaksi, String kodeBarang, int jumlah, String alasan, String tindakan, boolean layakJual) throws SQLException {
        if (noTransaksi == null || noTransaksi.trim().isEmpty()) {
            throw new IllegalArgumentException("Retur ditolak (Aturan 7): Nomor transaksi / struk wajib disertakan.");
        }
        if (kodeBarang == null || kodeBarang.trim().isEmpty()) {
            throw new IllegalArgumentException("Retur ditolak: Kode barang wajib diisi.");
        }
        if (jumlah <= 0) {
            throw new IllegalArgumentException("Retur ditolak: Jumlah retur minimal 1.");
        }

        try (Connection conn = DatabaseConnection.getConnection()) {
            int trxId;
            Timestamp waktuTrx;
            try (PreparedStatement ps = conn.prepareStatement("SELECT id, waktu FROM transaksi WHERE no_transaksi = ?")) {
                ps.setString(1, noTransaksi.trim());
                try (ResultSet rs = ps.executeQuery()) {
                    if (!rs.next()) {
                        throw new IllegalArgumentException("Retur ditolak (Aturan 7): Struk/Nomor transaksi '" + noTransaksi.trim() + "' tidak ditemukan.");
                    }
                    trxId = rs.getInt("id");
                    waktuTrx = rs.getTimestamp("waktu");
                }
            }

            long hariSelisih = ChronoUnit.DAYS.between(waktuTrx.toLocalDateTime().toLocalDate(), LocalDate.now());
            if (hariSelisih > 2) {
                throw new IllegalArgumentException("Retur ditolak (Aturan 7): Pembelian sudah hari ke-" + hariSelisih + " (batas maksimal 2 hari setelah transaksi).");
            }

            try (PreparedStatement psItem = conn.prepareStatement("SELECT SUM(jumlah) AS qty_beli FROM detail_transaksi WHERE transaksi_id = ? AND kode_barang = ?")) {
                psItem.setInt(1, trxId);
                psItem.setString(2, kodeBarang.trim());
                try (ResultSet rs = psItem.executeQuery()) {
                    if (!rs.next() || rs.getInt("qty_beli") <= 0) {
                        throw new IllegalArgumentException("Retur ditolak: Kode barang " + kodeBarang.trim() + " tidak tercatat pada struk " + noTransaksi.trim() + ".");
                    }
                    if (jumlah > rs.getInt("qty_beli")) {
                        throw new IllegalArgumentException("Retur ditolak: Jumlah retur (" + jumlah + ") melebihi jumlah beli pada struk (" + rs.getInt("qty_beli") + ").");
                    }
                }
            }

            String noRetur = "RTR-" + System.currentTimeMillis();
            String sql = "INSERT INTO retur (no_retur, transaksi_id, kode_barang, jumlah, alasan, tindakan, layak_jual, status, disetujui_oleh) " +
                         "VALUES (?, ?, ?, ?, ?, ?, ?, 'menunggu', NULL)";
            try (PreparedStatement ps = conn.prepareStatement(sql)) {
                ps.setString(1, noRetur);
                ps.setInt(2, trxId);
                ps.setString(3, kodeBarang.trim());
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

    // ==================== USE CASE: EVALUASI CATATAN TUTUP SHIFT (BUKTI KEJADIAN 5) ====================
    public String evaluasiCatatanTutupShift(long selisih, String catatan) {
        if (selisih == 0) {
            return "COCOK (Tidak ada selisih kas)";
        }
        String c = (catatan == null) ? "" : catatan.trim();
        if (c.isEmpty()) {
            return "PERLU KLARIFIKASI: Terjadi selisih Rp" + Math.abs(selisih) + " tanpa catatan waktu, tujuan, dan persetujuan.";
        }
        String lower = c.toLowerCase();
        boolean adaWaktu = lower.matches(".*(\\d{1,2}[:.]\\d{2}|pukul|jam|pagi|siang|sore|malam).*");
        boolean adaTujuan = lower.matches(".*(untuk|keperluan|beli|bayar|parkir|galon|plastik|ongkir|operasional|tujuan).*");
        boolean adaPersetujuan = lower.matches(".*(setuju|disetujui|acc|izin|pemilik|owner).*");

        List<String> kurang = new ArrayList<>();
        if (!adaWaktu) kurang.add("waktu");
        if (!adaTujuan) kurang.add("tujuan");
        if (!adaPersetujuan) kurang.add("persetujuan");

        if (!kurang.isEmpty()) {
            return "PERLU KLARIFIKASI: Catatan '" + c + "' tidak mencantumkan " + String.join(", ", kurang) + ".";
        }
        return "TERKLARIFIKASI LENGKAP: " + c;
    }

    public void catatAuditTutupShift(String namaKasir, String idShift, long modalAwal, long uangSeharusnya, long uangFisik, long selisih, String hasilKlarifikasi) {
        try (Connection conn = DatabaseConnection.getConnection()) {
            int userId = 1;
            try (PreparedStatement ps = conn.prepareStatement("SELECT id FROM pengguna WHERE nama LIKE ? OR peran = 'kasir' LIMIT 1")) {
                ps.setString(1, "%" + namaKasir + "%");
                try (ResultSet rs = ps.executeQuery()) {
                    if (rs.next()) userId = rs.getInt("id");
                }
            }
            catatJejakPerubahan(new JejakPerubahan(
                    userId,
                    "shift",
                    hasilKlarifikasi.startsWith("PERLU KLARIFIKASI") ? "TUTUP_SHIFT_PERLU_KLARIFIKASI" : "TUTUP_SHIFT_TERKUNCI",
                    "shift=" + idShift + ", modal=" + modalAwal + ", seharusnya=" + uangSeharusnya,
                    "fisik=" + uangFisik + ", selisih=" + selisih + ", status=TERKUNCI",
                    hasilKlarifikasi
            ));
        } catch (SQLException ignored) {}
    }

    // ==================== USE CASE: LAPORAN PEMILIK, GRAFIK & AUDIT TRAIL (P6e & ATURAN 8) ====================
    private String buildFilterWaktu(String periode) {
        if ("Harian".equalsIgnoreCase(periode)) {
            return "WHERE DATE(t.waktu) = CURDATE()";
        } else if ("Mingguan".equalsIgnoreCase(periode)) {
            return "WHERE t.waktu >= DATE_SUB(NOW(), INTERVAL 7 DAY)";
        } else if ("Bulanan".equalsIgnoreCase(periode)) {
            return "WHERE MONTH(t.waktu) = MONTH(CURDATE()) AND YEAR(t.waktu) = YEAR(CURDATE())";
        }
        return "";
    }

    public String getRingkasanLaporan(String periode) throws SQLException {
        String filterWaktu = buildFilterWaktu(periode);

        StringBuilder sb = new StringBuilder();
        try (Connection conn = DatabaseConnection.getConnection();
             Statement st = conn.createStatement()) {
            try (ResultSet rs = st.executeQuery("SELECT COUNT(*) AS jml, COALESCE(SUM(t.total),0) AS omzet FROM transaksi t " + filterWaktu)) {
                if (rs.next()) {
                    sb.append("=== LAPORAN PENJUALAN (").append(periode.toUpperCase()).append(") ===\n");
                    sb.append("Jumlah Transaksi : ").append(rs.getInt("jml")).append("\n");
                    sb.append(String.format("Total Omzet      : Rp%,d\n\n", rs.getLong("omzet")));
                }
            }
            sb.append("--- Komposisi Metode Bayar ---\n");
            try (ResultSet rs = st.executeQuery("SELECT t.metode_bayar, COUNT(*) AS jml, COALESCE(SUM(t.total),0) AS tot FROM transaksi t " + filterWaktu + " GROUP BY t.metode_bayar")) {
                boolean ada = false;
                while (rs.next()) {
                    ada = true;
                    sb.append(String.format("- %-10s : %d trx (Rp%,d)\n", rs.getString("metode_bayar").toUpperCase(), rs.getInt("jml"), rs.getLong("tot")));
                }
                if (!ada) sb.append("- Belum ada transaksi pada periode ini.\n");
            }
            sb.append("\n--- Barang Terlaris (").append(periode).append(") ---\n");
            try (ResultSet rs = st.executeQuery(
                    "SELECT b.nama, SUM(dt.jumlah) AS qty FROM detail_transaksi dt " +
                    "JOIN transaksi t ON dt.transaksi_id = t.id " +
                    "JOIN barang b ON dt.kode_barang = b.kode " +
                    filterWaktu + " GROUP BY b.kode, b.nama ORDER BY qty DESC LIMIT 5")) {
                boolean ada = false;
                while (rs.next()) {
                    ada = true;
                    sb.append(String.format("- %-20s : %d terjual\n", rs.getString("nama"), rs.getInt("qty")));
                }
                if (!ada) sb.append("- Belum ada penjualan produk.\n");
            }
            sb.append("\n--- Monitoring Utang Dagang Aktif ---\n");
            try (ResultSet rs = st.executeQuery("SELECT p.no_faktur, pm.nama, p.jatuh_tempo FROM penerimaan p JOIN pemasok pm ON p.pemasok_id = pm.id WHERE p.status_bayar = 'utang' ORDER BY p.jatuh_tempo ASC")) {
                boolean adaUtang = false;
                while (rs.next()) {
                    adaUtang = true;
                    sb.append(String.format("- %s | %s | Jatuh Tempo: %s\n",
                            rs.getString("no_faktur"), rs.getString("nama"), rs.getDate("jatuh_tempo")));
                }
                if (!adaUtang) sb.append("- Tidak ada utang dagang aktif.\n");
            }
        }
        return sb.toString();
    }

    public Map<String, Integer> getDataGrafikTerlaris(String periode) throws SQLException {
        String filterWaktu = buildFilterWaktu(periode);
        Map<String, Integer> data = new LinkedHashMap<>();
        String sql = "SELECT b.nama, SUM(dt.jumlah) AS qty FROM detail_transaksi dt " +
                     "JOIN transaksi t ON dt.transaksi_id = t.id " +
                     "JOIN barang b ON dt.kode_barang = b.kode " +
                     filterWaktu + " GROUP BY b.kode, b.nama ORDER BY qty DESC LIMIT 6";
        try (Connection conn = DatabaseConnection.getConnection();
             Statement st = conn.createStatement();
             ResultSet rs = st.executeQuery(sql)) {
            while (rs.next()) {
                data.put(rs.getString("nama"), rs.getInt("qty"));
            }
        }
        return data;
    }

    public List<Object[]> getLaporanLabaKotor(Pengguna peminta, String periode) throws SQLException {
        if (peminta == null || !"pemilik".equalsIgnoreCase(peminta.getPeran())) {
            throw new SecurityException("Akses Ditolak (Aturan 8): Laporan laba kotor & margin finansial eksklusif hanya untuk Pemilik.");
        }
        String filterWaktu = buildFilterWaktu(periode);
        String sql = "SELECT b.kode, b.nama, b.harga_beli, b.harga_jual, (b.harga_jual - b.harga_beli) AS margin_unit, " +
                     "SUM(dt.jumlah) AS qty_terjual, " +
                     "SUM(dt.harga_satuan * dt.jumlah) AS omzet, " +
                     "SUM((dt.harga_satuan - dt.harga_beli) * dt.jumlah) AS laba_kotor " +
                     "FROM detail_transaksi dt " +
                     "JOIN transaksi t ON dt.transaksi_id = t.id " +
                     "JOIN barang b ON dt.kode_barang = b.kode " +
                     filterWaktu + " GROUP BY b.kode, b.nama, b.harga_beli, b.harga_jual ORDER BY laba_kotor DESC";
        List<Object[]> list = new ArrayList<>();
        try (Connection conn = DatabaseConnection.getConnection();
             Statement st = conn.createStatement();
             ResultSet rs = st.executeQuery(sql)) {
            while (rs.next()) {
                list.add(new Object[]{
                        rs.getString("kode"),
                        rs.getString("nama"),
                        rs.getLong("harga_beli"),
                        rs.getLong("harga_jual"),
                        rs.getLong("margin_unit"),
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