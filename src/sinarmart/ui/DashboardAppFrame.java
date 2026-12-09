/*
 * Click nbfs://nbhost/SystemFileSystem/Templates/Licenses/license-default.txt to change this license
 * Click nbfs://nbhost/SystemFileSystem/Templates/Classes/Class.java to edit this template
 */
package sinarmart.ui;

import sinarmart.model.Pengguna;
import sinarmart.service.SinarMartRepository;

import javax.swing.*;
import javax.swing.table.DefaultTableModel;
import java.awt.*;
import java.time.LocalDate;

public class DashboardAppFrame extends JFrame {
    private final Pengguna penggunaAktif;
    private final SinarMartRepository repo = new SinarMartRepository();

    private DefaultTableModel modelBarang;
    private DefaultTableModel modelPenerimaan;
    private DefaultTableModel modelRetur;
    private DefaultTableModel modelLaba;
    private DefaultTableModel modelJejak;

    public DashboardAppFrame(Pengguna pengguna) {
        this.penggunaAktif = pengguna;
        setTitle("Toko Sinar Mart - Dashboard [" + pengguna.getNama() + " | Role: " + pengguna.getPeran().toUpperCase() + "]");
        setDefaultCloseOperation(JFrame.EXIT_ON_CLOSE);
        setSize(1020, 660);
        setLocationRelativeTo(null);

        JPanel topBar = new JPanel(new BorderLayout());
        topBar.setBorder(BorderFactory.createEmptyBorder(8, 14, 8, 14));
        JLabel lblUser = new JLabel("Pengguna: " + pengguna.getNama() + "  |  Hak Akses: " + pengguna.getPeran().toUpperCase());
        lblUser.setFont(new Font("SansSerif", Font.BOLD, 13));
        JButton btnLogout = new JButton("Logout / Ganti Akun");
        btnLogout.addActionListener(e -> {
            new LoginFrame().setVisible(true);
            dispose();
        });
        topBar.add(lblUser, BorderLayout.WEST);
        topBar.add(btnLogout, BorderLayout.EAST);

        JTabbedPane tabs = new JTabbedPane();
        tabs.addTab("1. Kasir POS & Shift (P3-P4)", buatPanelKasirPos());
        tabs.addTab("2. Master Barang & Harga (P1)", buatPanelBarangHarga());
        tabs.addTab("3. Pengadaan & Penerimaan (P2)", buatPanelPengadaan());
        tabs.addTab("4. Retur Barang (P5)", buatPanelRetur());
        tabs.addTab("5. Laporan & Jejak Perubahan (P6)", buatPanelLaporan());

        // Aturan 10 & Skenario 4: Validasi proteksi hak akses menu administratif
        tabs.addChangeListener(e -> {
            int idx = tabs.getSelectedIndex();
            String modul = switch (idx) {
                case 0 -> "POS";
                case 1 -> "BARANG";
                case 2 -> "PENGADAAN";
                case 3 -> "RETUR";
                case 4 -> "LAPORAN";
                default -> "POS";
            };
            if (!penggunaAktif.bolehAkses(modul)) {
                JOptionPane.showMessageDialog(this,
                        "Akses Ditolak: Anda tidak memiliki wewenang untuk membuka modul ini",
                        "Proteksi Hak Akses (Aturan 10)", JOptionPane.WARNING_MESSAGE);
                // Kembalikan ke tab default sesuai role
                if ("admin_gudang".equalsIgnoreCase(penggunaAktif.getPeran())) {
                    tabs.setSelectedIndex(1);
                } else {
                    tabs.setSelectedIndex(0);
                }
            }
        });

        // Arahkan tab awal sesuai role saat login
        if ("admin_gudang".equalsIgnoreCase(penggunaAktif.getPeran())) {
            tabs.setSelectedIndex(1);
        }

        add(topBar, BorderLayout.NORTH);
        add(tabs, BorderLayout.CENTER);
        muatSemuaData();
    }

    private JPanel buatPanelKasirPos() {
        JPanel p = new JPanel(new BorderLayout(10, 10));
        p.setBorder(BorderFactory.createEmptyBorder(20, 20, 20, 20));
        JLabel info = new JLabel("<html><h3>Modul Kasir POS, Shift & Sinkronisasi Offline-to-Online</h3>" +
                "<p>Mencakup Use Case: Buka Shift, Cari/Scan Barang, Validasi Stok, Diskon 5% (> Rp100.000),<br>" +
                "Pembayaran Tunai/QRIS/Transfer, Cetak Struk (.txt), Antrean Offline & Kirim Ulang Idempoten, serta Tutup Shift.</p></html>");
        JButton btnBukaPos = new JButton("Buka Layar Utama Kasir POS (MainFrame)");
        btnBukaPos.setFont(new Font("SansSerif", Font.BOLD, 14));
        btnBukaPos.addActionListener(e -> {
            try {
                penggunaAktif.pastikanBerwenang("POS");
                new MainFrame().setVisible(true);
            } catch (Exception ex) {
                JOptionPane.showMessageDialog(this, ex.getMessage(), "Akses Ditolak", JOptionPane.ERROR_MESSAGE);
            }
        });
        p.add(info, BorderLayout.NORTH);
        p.add(btnBukaPos, BorderLayout.CENTER);
        return p;
    }

    private JPanel buatPanelBarangHarga() {
        JPanel p = new JPanel(new BorderLayout(8, 8));
        p.setBorder(BorderFactory.createEmptyBorder(10, 10, 10, 10));

        modelBarang = new DefaultTableModel(new String[]{"Kode", "Nama", "Kategori", "Satuan", "Harga Beli", "Harga Jual", "Stok", "Stok Min", "Status", "Peringatan"}, 0);
        JTable tbl = new JTable(modelBarang);
        p.add(new JScrollPane(tbl), BorderLayout.CENTER);

        JPanel formPanel = new JPanel(new GridLayout(2, 1, 6, 6));

        // Baris 1: Admin Gudang - Tambah Barang Baru
        JPanel pGudang = new JPanel(new FlowLayout(FlowLayout.LEFT));
        pGudang.setBorder(BorderFactory.createTitledBorder("Admin Gudang: Tambah Barang Baru"));
        JTextField tKode = new JTextField(7);
        JTextField tNama = new JTextField(12);
        JTextField tKat = new JTextField("Sembako", 8);
        JTextField tSat = new JTextField("Pcs", 5);
        JTextField tBeli = new JTextField(7);
        JTextField tStok = new JTextField(5);
        JButton btnTambah = new JButton("Simpan Barang");
        pGudang.add(new JLabel("Kode:")); pGudang.add(tKode);
        pGudang.add(new JLabel("Nama:")); pGudang.add(tNama);
        pGudang.add(new JLabel("Kategori:")); pGudang.add(tKat);
        pGudang.add(new JLabel("Satuan:")); pGudang.add(tSat);
        pGudang.add(new JLabel("Harga Beli:")); pGudang.add(tBeli);
        pGudang.add(new JLabel("Stok Awal:")); pGudang.add(tStok);
        pGudang.add(btnTambah);

        btnTambah.addActionListener(e -> {
            try {
                repo.tambahBarangBaru(tKode.getText().trim(), tNama.getText().trim(), tKat.getText().trim(),
                        tSat.getText().trim(), Long.parseLong(tBeli.getText().trim()), Integer.parseInt(tStok.getText().trim()));
                JOptionPane.showMessageDialog(this, "Barang baru berhasil disimpan.");
                muatSemuaData();
            } catch (Exception ex) {
                JOptionPane.showMessageDialog(this, ex.getMessage(), "Validasi Barang", JOptionPane.ERROR_MESSAGE);
            }
        });

        // Baris 2: Pemilik - Atur Harga Jual, Stok Min & Nonaktifkan Barang
        JPanel pPemilik = new JPanel(new FlowLayout(FlowLayout.LEFT));
        pPemilik.setBorder(BorderFactory.createTitledBorder("Pemilik: Kelola Harga Jual, Stok Minimum & Status Aktif"));
        JTextField tKodeHarga = new JTextField(7);
        JTextField tJual = new JTextField(7);
        JTextField tMin = new JTextField(4);
        JCheckBox chkRugi = new JCheckBox("Otorisasi < Beli");
        JButton btnSetHarga = new JButton("Simpan Harga & Min");
        JButton btnNonaktif = new JButton("Nonaktifkan Barang");
        pPemilik.add(new JLabel("Kode:")); pPemilik.add(tKodeHarga);
        pPemilik.add(new JLabel("Harga Jual:")); pPemilik.add(tJual);
        pPemilik.add(new JLabel("Stok Min:")); pPemilik.add(tMin);
        pPemilik.add(chkRugi);
        pPemilik.add(btnSetHarga);
        pPemilik.add(btnNonaktif);

        tbl.getSelectionModel().addListSelectionListener(e -> {
            int r = tbl.getSelectedRow();
            if (r >= 0) {
                tKodeHarga.setText(modelBarang.getValueAt(r, 0).toString());
                tJual.setText(modelBarang.getValueAt(r, 5).toString());
                tMin.setText(modelBarang.getValueAt(r, 7).toString());
            }
        });

        btnSetHarga.addActionListener(e -> {
            try {
                String alasan = JOptionPane.showInputDialog(this, "Alasan penetapan/perubahan harga:", "Penetapan harga oleh Pemilik");
                if (alasan == null) return;
                repo.aturHargaDanStokMinimum(penggunaAktif, tKodeHarga.getText().trim(),
                        Long.parseLong(tJual.getText().trim()), Integer.parseInt(tMin.getText().trim()),
                        chkRugi.isSelected(), alasan);
                JOptionPane.showMessageDialog(this, "Harga jual & stok minimum berhasil diperbarui.");
                muatSemuaData();
            } catch (Exception ex) {
                JOptionPane.showMessageDialog(this, ex.getMessage(), "Validasi Harga", JOptionPane.ERROR_MESSAGE);
            }
        });

        btnNonaktif.addActionListener(e -> {
            try {
                String kode = tKodeHarga.getText().trim();
                if (kode.isEmpty()) throw new IllegalArgumentException("Pilih kode barang terlebih dahulu.");
                repo.ubahStatusAktifBarang(penggunaAktif, kode, false, "Barang diskontinu / tidak dijual lagi");
                JOptionPane.showMessageDialog(this, "Barang dinonaktifkan (riwayat transaksi lama tetap utuh).");
                muatSemuaData();
            } catch (Exception ex) {
                JOptionPane.showMessageDialog(this, ex.getMessage(), "Gagal", JOptionPane.ERROR_MESSAGE);
            }
        });

        formPanel.add(pGudang);
        formPanel.add(pPemilik);
        p.add(formPanel, BorderLayout.SOUTH);
        return p;
    }

    private JPanel buatPanelPengadaan() {
        JPanel p = new JPanel(new BorderLayout(8, 8));
        p.setBorder(BorderFactory.createEmptyBorder(10, 10, 10, 10));

        modelPenerimaan = new DefaultTableModel(new String[]{"ID", "No Faktur", "Pemasok", "Tanggal", "Kode", "Faktur", "Baik", "Rusak", "Verifikasi", "Bayar", "Jatuh Tempo"}, 0);
        JTable tbl = new JTable(modelPenerimaan);
        p.add(new JScrollPane(tbl), BorderLayout.CENTER);

        JPanel bawah = new JPanel(new GridLayout(2, 1, 6, 6));

        // Admin Gudang: Catat Penerimaan
        JPanel pInput = new JPanel(new FlowLayout(FlowLayout.LEFT));
        pInput.setBorder(BorderFactory.createTitledBorder("Admin Gudang: Catat Penerimaan Barang dari Pemasok"));
        JTextField tFaktur = new JTextField("FKT-" + (System.currentTimeMillis() % 10000), 9);
        JComboBox<String> cbPemasok = new JComboBox<>();
        try {
            for (String pm : repo.getDaftarPemasok()) cbPemasok.addItem(pm);
        } catch (Exception ignored) {}
        JTextField tKode = new JTextField("B004", 6);
        JTextField tJmlFak = new JTextField("24", 4);
        JTextField tJmlBaik = new JTextField("22", 4);
        JTextField tJmlRusak = new JTextField("2", 4);
        JComboBox<String> cbBayar = new JComboBox<>(new String[]{"tunai", "utang"});
        JTextField tTempo = new JTextField(LocalDate.now().plusDays(14).toString(), 9);
        JButton btnSimpanPen = new JButton("Catat Penerimaan");

        pInput.add(new JLabel("Faktur:")); pInput.add(tFaktur);
        pInput.add(new JLabel("Pemasok:")); pInput.add(cbPemasok);
        pInput.add(new JLabel("Kode:")); pInput.add(tKode);
        pInput.add(new JLabel("Faktur:")); pInput.add(tJmlFak);
        pInput.add(new JLabel("Baik:")); pInput.add(tJmlBaik);
        pInput.add(new JLabel("Rusak:")); pInput.add(tJmlRusak);
        pInput.add(new JLabel("Bayar:")); pInput.add(cbBayar);
        pInput.add(new JLabel("Tempo:")); pInput.add(tTempo);
        pInput.add(btnSimpanPen);

        btnSimpanPen.addActionListener(e -> {
            try {
                String selPm = (String) cbPemasok.getSelectedItem();
                int pmId = Integer.parseInt(selPm.split(" - ")[0]);
                repo.catatPenerimaanBarang(penggunaAktif.getId(), tFaktur.getText().trim(), pmId, tKode.getText().trim(),
                        Integer.parseInt(tJmlFak.getText().trim()), Integer.parseInt(tJmlBaik.getText().trim()),
                        Integer.parseInt(tJmlRusak.getText().trim()), (String) cbBayar.getSelectedItem(),
                        LocalDate.parse(tTempo.getText().trim()), "Pemeriksaan fisik penerimaan gudang");
                JOptionPane.showMessageDialog(this, "Penerimaan dicatat (Status: Menunggu Verifikasi Pemilik; stok belum bertambah).");
                muatSemuaData();
            } catch (Exception ex) {
                JOptionPane.showMessageDialog(this, ex.getMessage(), "Validasi Penerimaan", JOptionPane.ERROR_MESSAGE);
            }
        });

        // Aksi Verifikasi Pemilik & Pelunasan Utang
        JPanel pAksi = new JPanel(new FlowLayout(FlowLayout.LEFT));
        pAksi.setBorder(BorderFactory.createTitledBorder("Verifikasi Pemilik & Pelunasan Utang Dagang"));
        JButton btnSetujui = new JButton("Pemilik: Setujui Penerimaan (Tambah Stok Baik)");
        JButton btnTolak = new JButton("Pemilik: Tolak Penerimaan");
        JButton btnLunasi = new JButton("Lunasi Utang Dagang");
        pAksi.add(btnSetujui);
        pAksi.add(btnTolak);
        pAksi.add(btnLunasi);

        btnSetujui.addActionListener(e -> prosesVerifikasiPenerimaan(tbl, true));
        btnTolak.addActionListener(e -> prosesVerifikasiPenerimaan(tbl, false));
        btnLunasi.addActionListener(e -> {
            int r = tbl.getSelectedRow();
            if (r < 0) {
                JOptionPane.showMessageDialog(this, "Pilih baris penerimaan terlebih dahulu.");
                return;
            }
            try {
                int id = (int) modelPenerimaan.getValueAt(r, 0);
                repo.lunasiUtangPenerimaan(penggunaAktif, id, "Pelunasan utang faktur pemasok");
                JOptionPane.showMessageDialog(this, "Utang dagang berhasil dilunasi & tercatat di Jejak Perubahan.");
                muatSemuaData();
            } catch (Exception ex) {
                JOptionPane.showMessageDialog(this, ex.getMessage(), "Gagal", JOptionPane.ERROR_MESSAGE);
            }
        });

        bawah.add(pInput);
        bawah.add(pAksi);
        p.add(bawah, BorderLayout.SOUTH);
        return p;
    }

    private void prosesVerifikasiPenerimaan(JTable tbl, boolean setuju) {
        int r = tbl.getSelectedRow();
        if (r < 0) {
            JOptionPane.showMessageDialog(this, "Pilih baris penerimaan yang berstatus 'menunggu'.");
            return;
        }
        try {
            int id = (int) modelPenerimaan.getValueAt(r, 0);
            repo.verifikasiPenerimaanPemilik(penggunaAktif, id, setuju);
            JOptionPane.showMessageDialog(this, setuju ? "Penerimaan disetujui. Stok bertambah hanya sejumlah barang kondisi baik." : "Penerimaan ditolak.");
            muatSemuaData();
        } catch (Exception ex) {
            JOptionPane.showMessageDialog(this, ex.getMessage(), "Verifikasi Ditolak", JOptionPane.ERROR_MESSAGE);
        }
    }

    private JPanel buatPanelRetur() {
        JPanel p = new JPanel(new BorderLayout(8, 8));
        p.setBorder(BorderFactory.createEmptyBorder(10, 10, 10, 10));

        modelRetur = new DefaultTableModel(new String[]{"ID", "No Retur", "No Transaksi", "Kode Barang", "Jumlah", "Alasan", "Tindakan", "Kelayakan", "Status"}, 0);
        JTable tbl = new JTable(modelRetur);
        p.add(new JScrollPane(tbl), BorderLayout.CENTER);

        JPanel bawah = new JPanel(new GridLayout(2, 1, 6, 6));

        JPanel pAjukan = new JPanel(new FlowLayout(FlowLayout.LEFT));
        pAjukan.setBorder(BorderFactory.createTitledBorder("Kasir: Ajukan Permintaan Retur (Validasi Struk & Maksimal 2 Hari)"));
        JTextField tNoTrx = new JTextField("TRX-", 14);
        JTextField tKode = new JTextField("B003", 6);
        JTextField tJml = new JTextField("1", 3);
        JTextField tAlasan = new JTextField("Kemasan bocor", 14);
        JComboBox<String> cbTindakan = new JComboBox<>(new String[]{"uang_kembali", "tukar_barang"});
        JCheckBox chkLayak = new JCheckBox("Barang Layak Jual");
        JButton btnAjukan = new JButton("Ajukan Retur");

        pAjukan.add(new JLabel("No Transaksi:")); pAjukan.add(tNoTrx);
        pAjukan.add(new JLabel("Kode:")); pAjukan.add(tKode);
        pAjukan.add(new JLabel("Jml:")); pAjukan.add(tJml);
        pAjukan.add(new JLabel("Alasan:")); pAjukan.add(tAlasan);
        pAjukan.add(cbTindakan);
        pAjukan.add(chkLayak);
        pAjukan.add(btnAjukan);

        btnAjukan.addActionListener(e -> {
            try {
                repo.ajukanRetur(tNoTrx.getText().trim(), tKode.getText().trim(), Integer.parseInt(tJml.getText().trim()),
                        tAlasan.getText().trim(), (String) cbTindakan.getSelectedItem(), chkLayak.isSelected());
                JOptionPane.showMessageDialog(this, "Permintaan retur diterima & menunggu persetujuan Pemilik.");
                muatSemuaData();
            } catch (Exception ex) {
                JOptionPane.showMessageDialog(this, ex.getMessage(), "Retur Ditolak", JOptionPane.ERROR_MESSAGE);
            }
        });

        JPanel pOwner = new JPanel(new FlowLayout(FlowLayout.LEFT));
        pOwner.setBorder(BorderFactory.createTitledBorder("Pemilik: Persetujuan Retur"));
        JButton btnSetujuRetur = new JButton("Setujui Retur");
        JButton btnTolakRetur = new JButton("Tolak Retur");
        pOwner.add(btnSetujuRetur);
        pOwner.add(btnTolakRetur);

        btnSetujuRetur.addActionListener(e -> prosesKeputusanRetur(tbl, true));
        btnTolakRetur.addActionListener(e -> prosesKeputusanRetur(tbl, false));

        bawah.add(pAjukan);
        bawah.add(pOwner);
        p.add(bawah, BorderLayout.SOUTH);
        return p;
    }

    private void prosesKeputusanRetur(JTable tbl, boolean setuju) {
        int r = tbl.getSelectedRow();
        if (r < 0) {
            JOptionPane.showMessageDialog(this, "Pilih baris retur terlebih dahulu.");
            return;
        }
        try {
            int id = (int) modelRetur.getValueAt(r, 0);
            repo.verifikasiReturPemilik(penggunaAktif, id, setuju);
            JOptionPane.showMessageDialog(this, setuju ? "Retur disetujui. Stok hanya bertambah jika barang layak jual." : "Retur ditolak.");
            muatSemuaData();
        } catch (Exception ex) {
            JOptionPane.showMessageDialog(this, ex.getMessage(), "Akses Ditolak", JOptionPane.ERROR_MESSAGE);
        }
    }

    private JPanel buatPanelLaporan() {
        JPanel p = new JPanel(new BorderLayout(8, 8));
        p.setBorder(BorderFactory.createEmptyBorder(10, 10, 10, 10));

        JPanel filter = new JPanel(new FlowLayout(FlowLayout.LEFT));
        JComboBox<String> cbPeriode = new JComboBox<>(new String[]{"Harian", "Mingguan", "Bulanan"});
        JButton btnRefresh = new JButton("Tampilkan Laporan");
        filter.add(new JLabel("Periode Laporan:"));
        filter.add(cbPeriode);
        filter.add(btnRefresh);

        JTextArea txtRingkasan = new JTextArea(12, 32);
        txtRingkasan.setEditable(false);
        txtRingkasan.setFont(new Font("Monospaced", Font.PLAIN, 12));

        modelLaba = new DefaultTableModel(new String[]{"Kode", "Nama Barang", "Qty Terjual", "Omzet", "Laba Kotor"}, 0);
        modelJejak = new DefaultTableModel(new String[]{"ID", "Waktu", "Pelaku", "Tabel", "Aksi", "Nilai Lama", "Nilai Baru", "Alasan"}, 0);

        JSplitPane splitKanan = new JSplitPane(JSplitPane.VERTICAL_SPLIT,
                wrapTitled(new JScrollPane(new JTable(modelLaba)), "Laporan Laba Kotor per Barang"),
                wrapTitled(new JScrollPane(new JTable(modelJejak)), "Jejak Perubahan (Audit Trail)"));
        splitKanan.setDividerLocation(230);

        JSplitPane splitUtama = new JSplitPane(JSplitPane.HORIZONTAL_SPLIT,
                wrapTitled(new JScrollPane(txtRingkasan), "Rekap Penjualan & Barang Terlaris"),
                splitKanan);
        splitUtama.setDividerLocation(360);

        Runnable loadLap = () -> {
            try {
                txtRingkasan.setText(repo.getRingkasanLaporan((String) cbPeriode.getSelectedItem()));
                muatSemuaData();
            } catch (Exception ex) {
                txtRingkasan.setText("Gagal memuat laporan: " + ex.getMessage());
            }
        };
        btnRefresh.addActionListener(e -> loadLap.run());
        loadLap.run();

        p.add(filter, BorderLayout.NORTH);
        p.add(splitUtama, BorderLayout.CENTER);
        return p;
    }

    private JPanel wrapTitled(JComponent comp, String title) {
        JPanel p = new JPanel(new BorderLayout());
        p.setBorder(BorderFactory.createTitledBorder(title));
        p.add(comp, BorderLayout.CENTER);
        return p;
    }

    private void muatSemuaData() {
        try {
            if (modelBarang != null) {
                modelBarang.setRowCount(0);
                for (Object[] row : repo.getDaftarBarang(false)) modelBarang.addRow(row);
            }
            if (modelPenerimaan != null) {
                modelPenerimaan.setRowCount(0);
                for (Object[] row : repo.getDaftarPenerimaan()) modelPenerimaan.addRow(row);
            }
            if (modelRetur != null) {
                modelRetur.setRowCount(0);
                for (Object[] row : repo.getDaftarRetur()) modelRetur.addRow(row);
            }
            if (modelLaba != null) {
                modelLaba.setRowCount(0);
                for (Object[] row : repo.getLaporanLabaKotor()) modelLaba.addRow(row);
            }
            if (modelJejak != null) {
                modelJejak.setRowCount(0);
                for (Object[] row : repo.getDaftarJejakPerubahan()) modelJejak.addRow(row);
            }
        } catch (Exception ignored) {}
    }
}
