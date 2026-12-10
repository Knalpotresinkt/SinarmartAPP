package sinarmart.ui;

import sinarmart.model.Pengguna;
import sinarmart.service.SinarMartRepository;

import javax.swing.*;
import javax.swing.table.DefaultTableModel;
import java.awt.*;
import java.io.File;
import java.io.FileWriter;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

public class DashboardAppFrame extends JFrame {
    private final Pengguna penggunaAktif;
    private final SinarMartRepository repo = new SinarMartRepository();

    private DefaultTableModel modelBarang;
    private DefaultTableModel modelStokMenipisPo;
    private DefaultTableModel modelPo;
    private DefaultTableModel modelPenerimaan;
    private DefaultTableModel modelReturPemasok;
    private DefaultTableModel modelPembayaranPengadaan;
    private DefaultTableModel modelRetur;
    private DefaultTableModel modelLaba;
    private DefaultTableModel modelStokMenipisLap;
    private DefaultTableModel modelJejak;
    private DefaultTableModel modelHistoryTrx;

    // Portal Pemasok
    private DefaultTableModel modelOrderPemasok;
    private DefaultTableModel modelKlaimReturPemasok;
    private JComboBox<String> cbPilihPemasokPortal;
    private JComboBox<String> cbFilterStatusOrderPemasok;
    private JLabel lblKpiPemasok;

    private JCheckBox chkFilterMenipis;
    private JComboBox<String> cbBarangPo;
    private JComboBox<String> cbPoAktif;
    private PanelGrafikTerlaris panelGrafik;

    public DashboardAppFrame(Pengguna pengguna) {
        this.penggunaAktif = pengguna;
        setTitle("Toko Sinar Mart - Dashboard [" + pengguna.getNama() + " | Role: " + pengguna.getPeran().toUpperCase() + "]");
        setDefaultCloseOperation(JFrame.EXIT_ON_CLOSE);
        setSize(1180, 750);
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
        tabs.addTab("1. Kasir POS & History Transaksi (P3-P4)", buatPanelKasirPos());
        tabs.addTab("2. Master Barang & Harga (P1)", buatPanelBarangHarga());
        tabs.addTab("3. Pengadaan & Penerimaan (P2)", buatPanelPengadaan());
        tabs.addTab("4. Retur Barang (P5)", buatPanelRetur());
        tabs.addTab("5. Laporan & Jejak Perubahan (P6)", buatPanelLaporan());
        tabs.addTab("6. Portal Pemasok (Terima Order Gudang)", buatPanelPortalPemasok());

        tabs.addChangeListener(e -> {
            int idx = tabs.getSelectedIndex();
            String modul = switch (idx) {
                case 0 -> "POS";
                case 1 -> "BARANG";
                case 2 -> "PENGADAAN";
                case 3 -> "RETUR";
                case 4 -> "LAPORAN";
                case 5 -> "PEMASOK";
                default -> "POS";
            };
            boolean diizinkan = penggunaAktif.bolehAkses(modul)
                    || ("pemilik".equalsIgnoreCase(penggunaAktif.getPeran()) && idx == 5)
                    || ("admin_gudang".equalsIgnoreCase(penggunaAktif.getPeran()) && idx == 5);

            if (!diizinkan) {
                JOptionPane.showMessageDialog(this,
                        "Akses Ditolak (Aturan 8 & 10): Modul ini tidak sesuai hak akses peran Anda.",
                        "Proteksi Hak Akses", JOptionPane.WARNING_MESSAGE);
                if ("pemasok".equalsIgnoreCase(penggunaAktif.getPeran())) {
                    tabs.setSelectedIndex(5);
                } else if ("admin_gudang".equalsIgnoreCase(penggunaAktif.getPeran())) {
                    tabs.setSelectedIndex(1);
                } else {
                    tabs.setSelectedIndex(0);
                }
            } else {
                muatSemuaData();
            }
        });

        if ("pemasok".equalsIgnoreCase(penggunaAktif.getPeran())) {
            tabs.setSelectedIndex(5);
        } else if ("admin_gudang".equalsIgnoreCase(penggunaAktif.getPeran())) {
            tabs.setSelectedIndex(1);
        }

        add(topBar, BorderLayout.NORTH);
        add(tabs, BorderLayout.CENTER);
        muatSemuaData();
    }

    private void rapikanTabel(JTable tbl) {
        tbl.setRowHeight(24);
        tbl.getTableHeader().setReorderingAllowed(false);
    }

    // ==================== TAB 1: POS & HISTORY TRANSAKSI DARI TABEL TRANSAKSI ====================
    private JPanel buatPanelKasirPos() {
        JPanel p = new JPanel(new BorderLayout(10, 10));
        p.setBorder(BorderFactory.createEmptyBorder(12, 14, 12, 14));

        JPanel topCard = new JPanel(new BorderLayout(10, 8));
        topCard.setBorder(BorderFactory.createTitledBorder("Layar Utama Kasir POS"));
        JLabel info = new JLabel("<html><b>Modul Kasir POS, Shift & Sinkronisasi Offline-to-Online:</b> " +
                "Buka Shift, Scan Barang, Diskon 5% (> Rp100.000), Pembayaran Tunai/QRIS/Transfer, Cetak Struk (.txt), Antrean Offline & Tutup Shift.</html>");
        JButton btnBukaPos = new JButton("Buka Layar Utama Kasir POS (MainFrame)");
        btnBukaPos.setFont(new Font("SansSerif", Font.BOLD, 13));
        btnBukaPos.setBackground(new Color(25, 135, 84));
        btnBukaPos.setForeground(Color.WHITE);
        btnBukaPos.addActionListener(e -> {
            try {
                penggunaAktif.pastikanBerwenang("POS");
                new MainFrame().setVisible(true);
            } catch (Exception ex) {
                JOptionPane.showMessageDialog(this, ex.getMessage(), "Akses Ditolak", JOptionPane.ERROR_MESSAGE);
            }
        });
        topCard.add(info, BorderLayout.CENTER);
        topCard.add(btnBukaPos, BorderLayout.EAST);
        p.add(topCard, BorderLayout.NORTH);

        modelHistoryTrx = new DefaultTableModel(
                new String[]{"ID", "No Transaksi", "Waktu", "Kasir", "Subtotal", "Diskon", "Total", "Metode", "No Ref", "Status", "Kunci Idempoten"}, 0
        ) {
            @Override
            public boolean isCellEditable(int row, int column) { return false; }
        };
        JTable tblHist = new JTable(modelHistoryTrx);
        rapikanTabel(tblHist);
        tblHist.setSelectionMode(ListSelectionModel.MULTIPLE_INTERVAL_SELECTION);

        JTextArea txtDetailItem = new JTextArea(6, 30);
        txtDetailItem.setEditable(false);
        txtDetailItem.setFont(new Font("Monospaced", Font.PLAIN, 12));

        tblHist.getSelectionModel().addListSelectionListener(e -> {
            int r = tblHist.getSelectedRow();
            if (r >= 0) {
                try {
                    int trxId = (int) modelHistoryTrx.getValueAt(r, 0);
                    String noTrx = modelHistoryTrx.getValueAt(r, 1).toString();
                    txtDetailItem.setText("Rincian Item " + noTrx + ":\n" + repo.getRingkasanDetailTransaksi(trxId));
                } catch (Exception ex) {
                    txtDetailItem.setText("Gagal memuat rincian: " + ex.getMessage());
                }
            }
        });

        JSplitPane splitHist = new JSplitPane(JSplitPane.VERTICAL_SPLIT,
                wrapTitled(new JScrollPane(tblHist), "History Transaksi Sebelumnya (Tabel MySQL: transaksi) — Pilih 1 atau 2 Baris untuk Penandaan"),
                wrapTitled(new JScrollPane(txtDetailItem), "Rincian Barang per Transaksi (Tabel MySQL: detail_transaksi)"));
        splitHist.setDividerLocation(310);
        p.add(splitHist, BorderLayout.CENTER);

        JPanel barAksi = new JPanel(new FlowLayout(FlowLayout.LEFT, 8, 4));
        JButton btnRefreshHist = new JButton("Refresh History");
        JButton btnTandaiDuplikat = new JButton("Tandai 'Diduga Duplikat' (Baris Terpilih)");
        JButton btnBukti2 = new JButton("Uji Bukti Kejadian 2 (TRX-20261205-0007 & TRX-20261205-0008)");
        btnBukti2.setBackground(new Color(142, 68, 173));
        btnBukti2.setForeground(Color.WHITE);

        btnRefreshHist.addActionListener(e -> muatSemuaData());

        btnTandaiDuplikat.addActionListener(e -> {
            int[] rows = tblHist.getSelectedRows();
            if (rows.length == 0) {
                JOptionPane.showMessageDialog(this, "Pilih minimal 1 baris transaksi pada tabel history terlebih dahulu.");
                return;
            }
            String alasan = JOptionPane.showInputDialog(this,
                    "Masukkan alasan penandaan 'diduga_duplikat' (akan masuk ke Jejak Perubahan):",
                    "Rincian sama, selisih ±1 menit, kasir sama, tanpa kunci idempoten");
            if (alasan == null) return;
            try {
                List<Integer> ids = new ArrayList<>();
                for (int r : rows) ids.add((int) modelHistoryTrx.getValueAt(r, 0));
                repo.tandaiTransaksiDidugaDuplikat(penggunaAktif.getId(), ids, alasan);
                JOptionPane.showMessageDialog(this,
                        "Transaksi terpilih berhasil ditandai 'diduga_duplikat' dan dicatat di Jejak Perubahan.\nData transaksi lunas tetap utuh (tidak dihapus/diubah).");
                muatSemuaData();
            } catch (Exception ex) {
                JOptionPane.showMessageDialog(this, ex.getMessage(), "Gagal Penandaan", JOptionPane.ERROR_MESSAGE);
            }
        });

        btnBukti2.addActionListener(e -> {
            try {
                List<Integer> ids = repo.siapkanDanDeteksiBuktiKejadian2();
                String alasan = JOptionPane.showInputDialog(this,
                        "Ditemukan pasangan transaksi Bukti Kejadian 2:\n" +
                        "TRX-20261205-0007 & TRX-20261205-0008 (rincian sama, selisih 1 menit, kasir sama, tanpa kunci idempoten).\n" +
                        "Masukkan alasan penandaan 'diduga_duplikat':",
                        "Bukti Kejadian 2: Rincian item sama, selisih ±1 menit, kasir sama, tanpa kunci idempoten");
                if (alasan == null) return;
                repo.tandaiTransaksiDidugaDuplikat(penggunaAktif.getId(), ids, alasan);
                JOptionPane.showMessageDialog(this,
                        "Kedua transaksi (TRX-20261205-0007 & TRX-20261205-0008) ditandai 'diduga_duplikat'!\n" +
                        "Alasan masuk ke Jejak Perubahan dan transaksi lunas tetap utuh.");
                muatSemuaData();
            } catch (Exception ex) {
                JOptionPane.showMessageDialog(this, ex.getMessage(), "Error Bukti Kejadian 2", JOptionPane.ERROR_MESSAGE);
            }
        });

        barAksi.add(btnRefreshHist);
        barAksi.add(btnTandaiDuplikat);
        barAksi.add(btnBukti2);
        p.add(barAksi, BorderLayout.SOUTH);
        return p;
    }

    // ==================== TAB 2: MASTER BARANG & HARGA ====================
    private JPanel buatPanelBarangHarga() {
        JPanel p = new JPanel(new BorderLayout(8, 8));
        p.setBorder(BorderFactory.createEmptyBorder(10, 10, 10, 10));

        JPanel topFilter = new JPanel(new FlowLayout(FlowLayout.LEFT, 8, 2));
        chkFilterMenipis = new JCheckBox("Tampilkan Hanya Barang di Bawah Stok Minimum (Restock Alert)");
        JButton btnRefreshBarang = new JButton("Refresh Tabel");
        chkFilterMenipis.addActionListener(e -> muatSemuaData());
        btnRefreshBarang.addActionListener(e -> muatSemuaData());
        topFilter.add(chkFilterMenipis);
        topFilter.add(btnRefreshBarang);
        p.add(topFilter, BorderLayout.NORTH);

        modelBarang = new DefaultTableModel(new String[]{"Kode", "Nama", "Kategori", "Satuan", "Harga Beli", "Harga Jual", "Stok", "Stok Min", "Status", "Peringatan"}, 0) {
            @Override
            public boolean isCellEditable(int row, int column) { return false; }
        };
        JTable tbl = new JTable(modelBarang);
        rapikanTabel(tbl);
        p.add(new JScrollPane(tbl), BorderLayout.CENTER);

        JPanel formPanel = new JPanel();
        formPanel.setLayout(new BoxLayout(formPanel, BoxLayout.Y_AXIS));

        JPanel pGudang = new JPanel(new GridLayout(2, 1, 2, 2));
        pGudang.setBorder(BorderFactory.createTitledBorder("Admin Gudang: Tambah Barang Baru"));

        JPanel gBaris1 = new JPanel(new FlowLayout(FlowLayout.LEFT, 6, 3));
        JTextField tKode = new JTextField(8);
        JTextField tNama = new JTextField(15);
        JTextField tKat = new JTextField("Sembako", 10);
        JTextField tSat = new JTextField("Pcs", 6);
        gBaris1.add(new JLabel("Kode:")); gBaris1.add(tKode);
        gBaris1.add(new JLabel("Nama:")); gBaris1.add(tNama);
        gBaris1.add(new JLabel("Kategori:")); gBaris1.add(tKat);
        gBaris1.add(new JLabel("Satuan:")); gBaris1.add(tSat);

        JPanel gBaris2 = new JPanel(new FlowLayout(FlowLayout.LEFT, 6, 3));
        JTextField tBeli = new JTextField(8);
        JTextField tJualBaru = new JTextField(8);
        JTextField tStok = new JTextField(5);
        JTextField tMinBaru = new JTextField("5", 5);
        JButton btnTambah = new JButton("Simpan Barang");
        gBaris2.add(new JLabel("Harga Beli:")); gBaris2.add(tBeli);
        gBaris2.add(new JLabel("Harga Jual:")); gBaris2.add(tJualBaru);
        gBaris2.add(new JLabel("Stok Awal:")); gBaris2.add(tStok);
        gBaris2.add(new JLabel("Min Stok:")); gBaris2.add(tMinBaru);
        gBaris2.add(btnTambah);

        pGudang.add(gBaris1);
        pGudang.add(gBaris2);

        btnTambah.addActionListener(e -> {
            try {
                long hargaBeli = Long.parseLong(tBeli.getText().trim());
                long hargaJual = tJualBaru.getText().trim().isEmpty() ? hargaBeli : Long.parseLong(tJualBaru.getText().trim());
                int stokAwal = Integer.parseInt(tStok.getText().trim());
                int stokMin = tMinBaru.getText().trim().isEmpty() ? 5 : Integer.parseInt(tMinBaru.getText().trim());

                repo.tambahBarangBaru(tKode.getText().trim(), tNama.getText().trim(), tKat.getText().trim(),
                        tSat.getText().trim(), hargaBeli, hargaJual, stokAwal, stokMin);
                JOptionPane.showMessageDialog(this, "Barang baru berhasil disimpan.");
                tKode.setText(""); tNama.setText(""); tBeli.setText(""); tJualBaru.setText(""); tStok.setText(""); tMinBaru.setText("5");
                muatSemuaData();
            } catch (NumberFormatException ex) {
                JOptionPane.showMessageDialog(this, "Harga dan stok harus berupa angka.", "Format Angka Salah", JOptionPane.ERROR_MESSAGE);
            } catch (Exception ex) {
                JOptionPane.showMessageDialog(this, ex.getMessage(), "Validasi Barang", JOptionPane.ERROR_MESSAGE);
            }
        });

        JPanel pPemilik = new JPanel(new FlowLayout(FlowLayout.LEFT, 6, 4));
        pPemilik.setBorder(BorderFactory.createTitledBorder("Pemilik: Kelola Harga Jual, Stok Minimum & Status Aktif"));
        JTextField tKodeHarga = new JTextField(8);
        JTextField tJual = new JTextField(8);
        JTextField tMin = new JTextField(5);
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
        formPanel.add(Box.createVerticalStrut(4));
        formPanel.add(pPemilik);
        p.add(formPanel, BorderLayout.SOUTH);
        return p;
    }

    // ==================== TAB 3: PENGADAAN, PO, PENERIMAAN & UTANG DAGANG ====================
    private JPanel buatPanelPengadaan() {
        JTabbedPane subTabs = new JTabbedPane();
        subTabs.addTab("1. Daftar Stok Menipis & Buat PO (P2b)", buatSubTabPurchaseOrder());
        subTabs.addTab("2. Barang Masuk, Verifikasi & Retur Pemasok (Bukti 3)", buatSubTabPenerimaanVerifikasi());
        subTabs.addTab("3. Pembayaran Pengadaan & Utang Dagang (P2e)", buatSubTabPembayaranUtang());
        return subTabsToPanel(subTabs);
    }

    private JPanel subTabsToPanel(JTabbedPane subTabs) {
        JPanel wrapper = new JPanel(new BorderLayout());
        wrapper.setBorder(BorderFactory.createEmptyBorder(6, 6, 6, 6));
        wrapper.add(subTabs, BorderLayout.CENTER);
        return wrapper;
    }

    private JPanel buatSubTabPurchaseOrder() {
        JPanel p = new JPanel(new BorderLayout(8, 8));
        p.setBorder(BorderFactory.createEmptyBorder(8, 8, 8, 8));

        modelStokMenipisPo = new DefaultTableModel(new String[]{"Kode", "Nama Barang", "Kategori", "Satuan", "Stok Saat Ini", "Stok Minimum", "Status"}, 0) {
            @Override
            public boolean isCellEditable(int row, int column) { return false; }
        };
        JTable tblMenipis = new JTable(modelStokMenipisPo);
        rapikanTabel(tblMenipis);

        modelPo = new DefaultTableModel(new String[]{"ID", "No PO", "Tanggal", "Pemasok", "Kode", "Nama Barang", "Jumlah Pesan", "Status PO", "Respon Pemasok"}, 0) {
            @Override
            public boolean isCellEditable(int row, int column) { return false; }
        };
        JTable tblPo = new JTable(modelPo);
        rapikanTabel(tblPo);

        JSplitPane split = new JSplitPane(JSplitPane.VERTICAL_SPLIT,
                wrapTitled(new JScrollPane(tblMenipis), "Daftar Kebutuhan Pengadaan (Barang di Bawah Stok Minimum)"),
                wrapTitled(new JScrollPane(tblPo), "Log Dokumen Purchase Order (PO) & Respon Pemasok"));
        split.setDividerLocation(180);
        p.add(split, BorderLayout.CENTER);

        JPanel pFormPo = new JPanel(new FlowLayout(FlowLayout.LEFT, 8, 6));
        pFormPo.setBorder(BorderFactory.createTitledBorder("Admin Gudang: Buat Pesanan Pembelian (Purchase Order / PO)"));
        cbBarangPo = new JComboBox<>();
        JComboBox<String> cbPemasokPo = new JComboBox<>();
        try {
            for (String pm : repo.getDaftarPemasok()) cbPemasokPo.addItem(pm);
        } catch (Exception ignored) {}
        JTextField tJmlPesan = new JTextField("24", 5);
        JButton btnBuatPo = new JButton("Terbitkan Dokumen PO");

        pFormPo.add(new JLabel("Barang (Stok <= Min):")); pFormPo.add(cbBarangPo);
        pFormPo.add(new JLabel("Pemasok:")); pFormPo.add(cbPemasokPo);
        pFormPo.add(new JLabel("Jumlah Pesan:")); pFormPo.add(tJmlPesan);
        pFormPo.add(btnBuatPo);

        btnBuatPo.addActionListener(e -> {
            try {
                String selBrg = (String) cbBarangPo.getSelectedItem();
                if (selBrg == null) throw new IllegalArgumentException("Tidak ada barang di daftar stok minimum.");
                String kodeBrg = selBrg.split(" - ")[0];
                String selPm = (String) cbPemasokPo.getSelectedItem();
                int pmId = Integer.parseInt(selPm.split(" - ")[0]);
                int qty = Integer.parseInt(tJmlPesan.getText().trim());

                String noPo = repo.buatPurchaseOrder(penggunaAktif, pmId, kodeBrg, qty);
                JOptionPane.showMessageDialog(this,
                        "Dokumen PO berhasil diterbitkan!\nNomor PO: " + noPo + "\nOrderan sudah masuk ke Menu Pemasok.",
                        "PO Diterbitkan", JOptionPane.INFORMATION_MESSAGE);
                muatSemuaData();
            } catch (NumberFormatException ex) {
                JOptionPane.showMessageDialog(this, "Jumlah pesanan harus berupa angka.", "Format Salah", JOptionPane.ERROR_MESSAGE);
            } catch (Exception ex) {
                JOptionPane.showMessageDialog(this, ex.getMessage(), "Gagal Buat PO", JOptionPane.ERROR_MESSAGE);
            }
        });

        p.add(pFormPo, BorderLayout.SOUTH);
        return p;
    }

    private JPanel buatSubTabPenerimaanVerifikasi() {
        JPanel p = new JPanel(new BorderLayout(8, 8));
        p.setBorder(BorderFactory.createEmptyBorder(8, 8, 8, 8));

        JPanel pInput = new JPanel(new GridLayout(2, 1, 2, 2));
        pInput.setBorder(BorderFactory.createTitledBorder("Admin Gudang: Pencatatan Barang Masuk & Penanganan Fisik Bermasalah"));

        JPanel b1 = new JPanel(new FlowLayout(FlowLayout.LEFT, 6, 3));
        cbPoAktif = new JComboBox<>();
        JTextField tNoFaktur = new JTextField(14);
        JComboBox<String> cbPemasok = new JComboBox<>();
        try {
            for (String pm : repo.getDaftarPemasok()) cbPemasok.addItem(pm);
        } catch (Exception ignored) {}
        JTextField tKode = new JTextField("B004", 6);
        JTextField tJmlFak = new JTextField("24", 4);

        b1.add(new JLabel("Pilih PO:")); b1.add(cbPoAktif);
        b1.add(new JLabel("No PO/Faktur:")); b1.add(tNoFaktur);
        b1.add(new JLabel("Pemasok:")); b1.add(cbPemasok);
        b1.add(new JLabel("Kode:")); b1.add(tKode);
        b1.add(new JLabel("Jml Faktur:")); b1.add(tJmlFak);

        JPanel b2 = new JPanel(new FlowLayout(FlowLayout.LEFT, 6, 3));
        JTextField tJmlBaik = new JTextField("22", 4);
        JTextField tJmlRusak = new JTextField("2", 4);
        JComboBox<String> cbBayar = new JComboBox<>(new String[]{"tunai", "utang"});
        JTextField tTempo = new JTextField(LocalDate.now().plusDays(14).toString(), 9);
        JTextField tCatatan = new JTextField("22 botol baik, 2 botol penyok", 18);
        JButton btnCatatMasuk = new JButton("Catat Barang Masuk");

        b2.add(new JLabel("Kondisi Baik:")); b2.add(tJmlBaik);
        b2.add(new JLabel("Rusak/Penyok:")); b2.add(tJmlRusak);
        b2.add(new JLabel("Pembayaran:")); b2.add(cbBayar);
        b2.add(new JLabel("Jatuh Tempo:")); b2.add(tTempo);
        b2.add(new JLabel("Catatan:")); b2.add(tCatatan);
        b2.add(btnCatatMasuk);

        cbPoAktif.addActionListener(e -> {
            String sel = (String) cbPoAktif.getSelectedItem();
            if (sel != null && sel.startsWith("PO-")) {
                String[] parts = sel.split(" \\| ");
                tNoFaktur.setText(parts[0].trim());
                String pmIdTarget = parts[1].replace("pmId=", "").trim();
                for (int i = 0; i < cbPemasok.getItemCount(); i++) {
                    if (cbPemasok.getItemAt(i).startsWith(pmIdTarget + " - ")) {
                        cbPemasok.setSelectedIndex(i);
                        break;
                    }
                }
                tKode.setText(parts[2].replace("kode=", "").trim());
                tJmlFak.setText(parts[3].replace("qty=", "").trim());
            }
        });

        pInput.add(b1);
        pInput.add(b2);
        p.add(pInput, BorderLayout.NORTH);

        btnCatatMasuk.addActionListener(e -> {
            try {
                String selPm = (String) cbPemasok.getSelectedItem();
                int pmId = Integer.parseInt(selPm.split(" - ")[0]);
                String bayar = (String) cbBayar.getSelectedItem();
                LocalDate tempo = "utang".equalsIgnoreCase(bayar) ? LocalDate.parse(tTempo.getText().trim()) : null;

                repo.catatPenerimaanBarang(penggunaAktif.getId(), tNoFaktur.getText().trim(), pmId, tKode.getText().trim(),
                        Integer.parseInt(tJmlFak.getText().trim()), Integer.parseInt(tJmlBaik.getText().trim()),
                        Integer.parseInt(tJmlRusak.getText().trim()), bayar, tempo, tCatatan.getText().trim());

                JOptionPane.showMessageDialog(this,
                        "Barang masuk dicatat (Status: Menunggu Verifikasi Pemilik; stok jual belum bertambah).");
                muatSemuaData();
            } catch (Exception ex) {
                JOptionPane.showMessageDialog(this, ex.getMessage(), "Validasi Barang Masuk", JOptionPane.ERROR_MESSAGE);
            }
        });

        modelPenerimaan = new DefaultTableModel(new String[]{"ID", "No PO/Faktur", "Pemasok", "Tanggal", "Barang", "Faktur", "Baik", "Rusak", "Verifikasi", "Bayar", "Jatuh Tempo"}, 0) {
            @Override
            public boolean isCellEditable(int row, int column) { return false; }
        };
        JTable tblPen = new JTable(modelPenerimaan);
        rapikanTabel(tblPen);

        modelReturPemasok = new DefaultTableModel(new String[]{"ID", "No Klaim", "No PO/Faktur", "Pemasok", "Barang", "Jml Rusak", "Alasan Kerusakan", "Status Klaim"}, 0) {
            @Override
            public boolean isCellEditable(int row, int column) { return false; }
        };
        JTable tblReturPm = new JTable(modelReturPemasok);
        rapikanTabel(tblReturPm);

        JSplitPane splitTengah = new JSplitPane(JSplitPane.VERTICAL_SPLIT,
                wrapTitled(new JScrollPane(tblPen), "Daftar Penerimaan Barang Masuk (Pilih Baris untuk Verifikasi Pemilik)"),
                wrapTitled(new JScrollPane(tblReturPm), "Daftar Retur Pemasok (Otomatis Terisi Barang Rusak Setelah Verifikasi Pemilik)"));
        splitTengah.setDividerLocation(190);
        p.add(splitTengah, BorderLayout.CENTER);

        JPanel pVerif = new JPanel(new FlowLayout(FlowLayout.LEFT, 8, 4));
        pVerif.setBorder(BorderFactory.createTitledBorder("Pemilik (Owner): Verifikasi & Keputusan Barang Masuk Bermasalah"));
        JButton btnSetujui = new JButton("Setujui Penerimaan (Tambah Stok Baik & Masukkan Barang Rusak ke Retur Pemasok)");
        JButton btnTolak = new JButton("Tolak Penerimaan");
        pVerif.add(btnSetujui);
        pVerif.add(btnTolak);

        btnSetujui.addActionListener(e -> prosesVerifikasiPenerimaan(tblPen, true));
        btnTolak.addActionListener(e -> prosesVerifikasiPenerimaan(tblPen, false));

        p.add(pVerif, BorderLayout.SOUTH);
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
            JOptionPane.showMessageDialog(this, setuju
                    ? "Penerimaan disetujui Pemilik! Stok baik bertambah dan barang rusak masuk ke Daftar Retur Pemasok."
                    : "Penerimaan ditolak oleh Pemilik.");
            muatSemuaData();
        } catch (Exception ex) {
            JOptionPane.showMessageDialog(this, ex.getMessage(), "Verifikasi Ditolak", JOptionPane.ERROR_MESSAGE);
        }
    }

    private JPanel buatSubTabPembayaranUtang() {
        JPanel p = new JPanel(new BorderLayout(8, 8));
        p.setBorder(BorderFactory.createEmptyBorder(8, 8, 8, 8));

        modelPembayaranPengadaan = new DefaultTableModel(new String[]{"ID", "No PO/Faktur", "Pemasok", "Tanggal", "Barang", "Status Verifikasi", "Status Pembayaran", "Tanggal Jatuh Tempo"}, 0) {
            @Override
            public boolean isCellEditable(int row, int column) { return false; }
        };
        JTable tblBayar = new JTable(modelPembayaranPengadaan);
        rapikanTabel(tblBayar);
        p.add(wrapTitled(new JScrollPane(tblBayar), "Daftar Pembayaran Pengadaan (Tunai / Utang Dagang & Jatuh Tempo)"), BorderLayout.CENTER);

        JPanel pAksi = new JPanel(new FlowLayout(FlowLayout.LEFT, 8, 6));
        pAksi.setBorder(BorderFactory.createTitledBorder("Admin Gudang / Pemilik: Pelunasan Utang Dagang"));
        JButton btnLunasi = new JButton("Ubah Status Utang Menjadi Lunas (Catat ke Jejak Perubahan)");
        btnLunasi.addActionListener(e -> {
            int r = tblBayar.getSelectedRow();
            if (r < 0) {
                JOptionPane.showMessageDialog(this, "Pilih baris pengadaan yang berstatus UTANG terlebih dahulu.");
                return;
            }
            try {
                int id = (int) modelPembayaranPengadaan.getValueAt(r, 0);
                String alasan = JOptionPane.showInputDialog(this, "Catatan bukti pelunasan utang dagang:", "Transfer pelunasan faktur pemasok");
                if (alasan == null) return;
                repo.lunasiUtangPenerimaan(penggunaAktif, id, alasan);
                JOptionPane.showMessageDialog(this, "Status utang dagang berhasil diubah menjadi LUNAS dan dicatat pada Jejak Perubahan.");
                muatSemuaData();
            } catch (Exception ex) {
                JOptionPane.showMessageDialog(this, ex.getMessage(), "Gagal Pelunasan", JOptionPane.ERROR_MESSAGE);
            }
        });
        pAksi.add(btnLunasi);
        p.add(pAksi, BorderLayout.SOUTH);
        return p;
    }

    // ==================== TAB 4: RETUR PELANGGAN (ATURAN 7) ====================
    private JPanel buatPanelRetur() {
        JPanel p = new JPanel(new BorderLayout(8, 8));
        p.setBorder(BorderFactory.createEmptyBorder(10, 10, 10, 10));

        modelRetur = new DefaultTableModel(new String[]{"ID", "No Retur", "No Transaksi", "Kode Barang", "Jumlah", "Alasan", "Tindakan", "Kelayakan", "Status"}, 0) {
            @Override
            public boolean isCellEditable(int row, int column) { return false; }
        };
        JTable tbl = new JTable(modelRetur);
        rapikanTabel(tbl);
        p.add(new JScrollPane(tbl), BorderLayout.CENTER);

        JPanel bawah = new JPanel();
        bawah.setLayout(new BoxLayout(bawah, BoxLayout.Y_AXIS));

        JPanel pAjukan = new JPanel(new GridLayout(2, 1, 2, 2));
        pAjukan.setBorder(BorderFactory.createTitledBorder("Kasir: Ajukan Permintaan Retur (Aturan 7: Wajib Struk Sah & Maksimal 2 Hari)"));

        JPanel rBaris1 = new JPanel(new FlowLayout(FlowLayout.LEFT, 6, 3));
        JTextField tNoTrx = new JTextField("", 16);
        JTextField tKode = new JTextField("B003", 7);
        JTextField tJml = new JTextField("1", 4);
        JTextField tAlasan = new JTextField("Kemasan bocor", 18);
        rBaris1.add(new JLabel("No Transaksi (Struk):")); rBaris1.add(tNoTrx);
        rBaris1.add(new JLabel("Kode Barang:")); rBaris1.add(tKode);
        rBaris1.add(new JLabel("Jumlah:")); rBaris1.add(tJml);
        rBaris1.add(new JLabel("Alasan:")); rBaris1.add(tAlasan);

        JPanel rBaris2 = new JPanel(new FlowLayout(FlowLayout.LEFT, 6, 3));
        JComboBox<String> cbTindakan = new JComboBox<>(new String[]{"uang_kembali", "tukar_barang"});
        JCheckBox chkLayak = new JCheckBox("Barang Layak Jual");
        JButton btnAjukan = new JButton("Ajukan Retur");
        rBaris2.add(new JLabel("Tindakan:")); rBaris2.add(cbTindakan);
        rBaris2.add(chkLayak);
        rBaris2.add(btnAjukan);

        pAjukan.add(rBaris1);
        pAjukan.add(rBaris2);

        btnAjukan.addActionListener(e -> {
            try {
                repo.ajukanRetur(tNoTrx.getText().trim(), tKode.getText().trim(), Integer.parseInt(tJml.getText().trim()),
                        tAlasan.getText().trim(), (String) cbTindakan.getSelectedItem(), chkLayak.isSelected());
                JOptionPane.showMessageDialog(this, "Permintaan retur diterima & diajukan ke antrean persetujuan Pemilik.");
                muatSemuaData();
            } catch (Exception ex) {
                JOptionPane.showMessageDialog(this, ex.getMessage(), "Retur Ditolak (Aturan 7)", JOptionPane.ERROR_MESSAGE);
            }
        });

        JPanel pOwner = new JPanel(new FlowLayout(FlowLayout.LEFT, 8, 4));
        pOwner.setBorder(BorderFactory.createTitledBorder("Pemilik: Persetujuan Retur"));
        JButton btnSetujuRetur = new JButton("Setujui Retur");
        JButton btnTolakRetur = new JButton("Tolak Retur");
        pOwner.add(btnSetujuRetur);
        pOwner.add(btnTolakRetur);

        btnSetujuRetur.addActionListener(e -> prosesKeputusanRetur(tbl, true));
        btnTolakRetur.addActionListener(e -> prosesKeputusanRetur(tbl, false));

        bawah.add(pAjukan);
        bawah.add(Box.createVerticalStrut(4));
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

    // ==================== TAB 5: LAPORAN PEMILIK, GRAFIK, LABA KOTOR & EKSPOR/CETAK ====================
    private JPanel buatPanelLaporan() {
        JPanel p = new JPanel(new BorderLayout(8, 8));
        p.setBorder(BorderFactory.createEmptyBorder(10, 10, 10, 10));

        JPanel filter = new JPanel(new FlowLayout(FlowLayout.LEFT, 8, 2));
        JComboBox<String> cbPeriode = new JComboBox<>(new String[]{"Harian", "Mingguan", "Bulanan"});
        JButton btnRefresh = new JButton("Tampilkan Laporan");
        JButton btnCetak = new JButton("Cetak Laporan");
        JButton btnEkspor = new JButton("Ekspor Laporan (.txt / .csv)");

        filter.add(new JLabel("Periode Laporan:"));
        filter.add(cbPeriode);
        filter.add(btnRefresh);
        filter.add(btnCetak);
        filter.add(btnEkspor);

        JTextArea txtRingkasan = new JTextArea(12, 34);
        txtRingkasan.setEditable(false);
        txtRingkasan.setFont(new Font("Monospaced", Font.PLAIN, 12));

        panelGrafik = new PanelGrafikTerlaris();

        JSplitPane splitKiri = new JSplitPane(JSplitPane.VERTICAL_SPLIT,
                wrapTitled(new JScrollPane(txtRingkasan), "Rekap Omzet, Metode Bayar & Utang Dagang"),
                wrapTitled(panelGrafik, "Grafik Produk Terlaris"));
        splitKiri.setDividerLocation(280);

        modelLaba = new DefaultTableModel(
                new String[]{"Kode", "Nama Barang", "Harga Beli", "Harga Jual", "Margin/Unit", "Qty Terjual", "Omzet", "Laba Kotor"}, 0
        ) {
            @Override
            public boolean isCellEditable(int row, int column) { return false; }
        };
        modelStokMenipisLap = new DefaultTableModel(
                new String[]{"Kode", "Nama Barang", "Kategori", "Stok Saat Ini", "Stok Minimum", "Status"}, 0
        ) {
            @Override
            public boolean isCellEditable(int row, int column) { return false; }
        };
        modelJejak = new DefaultTableModel(
                new String[]{"ID", "Waktu", "Pelaku", "Tabel", "Aksi", "Nilai Lama", "Nilai Baru", "Alasan"}, 0
        ) {
            @Override
            public boolean isCellEditable(int row, int column) { return false; }
        };

        JTable tblLaba = new JTable(modelLaba);
        JTable tblMenipisLap = new JTable(modelStokMenipisLap);
        JTable tblJejak = new JTable(modelJejak);
        rapikanTabel(tblLaba);
        rapikanTabel(tblMenipisLap);
        rapikanTabel(tblJejak);

        JTabbedPane tabKanan = new JTabbedPane();
        tabKanan.addTab("Laporan Laba Kotor per Barang (Eksklusif Pemilik)", new JScrollPane(tblLaba));
        tabKanan.addTab("Analisis Daftar Stok Menipis (Restock)", new JScrollPane(tblMenipisLap));
        tabKanan.addTab("Jejak Perubahan (Audit Trail)", new JScrollPane(tblJejak));

        JSplitPane splitUtama = new JSplitPane(JSplitPane.HORIZONTAL_SPLIT, splitKiri, tabKanan);
        splitUtama.setDividerLocation(420);

        Runnable loadLap = () -> {
            try {
                String periode = (String) cbPeriode.getSelectedItem();
                txtRingkasan.setText(repo.getRingkasanLaporan(periode));
                panelGrafik.setData(repo.getDataGrafikTerlaris(periode), periode);
                muatDataLaporanEksklusif(periode);
            } catch (Exception ex) {
                txtRingkasan.setText("Gagal memuat laporan: " + ex.getMessage());
            }
        };
        btnRefresh.addActionListener(e -> loadLap.run());

        btnCetak.addActionListener(e -> {
            try {
                txtRingkasan.print();
            } catch (Exception ex) {
                JOptionPane.showMessageDialog(this, "Gagal mencetak laporan: " + ex.getMessage(), "Cetak Laporan", JOptionPane.ERROR_MESSAGE);
            }
        });

        btnEkspor.addActionListener(e -> {
            JFileChooser chooser = new JFileChooser();
            chooser.setSelectedFile(new File("Laporan_SinarMart_" + cbPeriode.getSelectedItem() + ".txt"));
            if (chooser.showSaveDialog(this) == JFileChooser.APPROVE_OPTION) {
                File f = chooser.getSelectedFile();
                try (FileWriter fw = new FileWriter(f)) {
                    fw.write(txtRingkasan.getText());
                    fw.write("\n=== LAPORAN LABA KOTOR PER BARANG ===\n");
                    fw.write("Kode;Nama Barang;Harga Beli;Harga Jual;Margin/Unit;Qty Terjual;Omzet;Laba Kotor\n");
                    for (int i = 0; i < modelLaba.getRowCount(); i++) {
                        fw.write(String.format("%s;%s;%s;%s;%s;%s;%s;%s\n",
                                modelLaba.getValueAt(i, 0), modelLaba.getValueAt(i, 1),
                                modelLaba.getValueAt(i, 2), modelLaba.getValueAt(i, 3),
                                modelLaba.getValueAt(i, 4), modelLaba.getValueAt(i, 5),
                                modelLaba.getValueAt(i, 6), modelLaba.getValueAt(i, 7)));
                    }
                    JOptionPane.showMessageDialog(this, "Laporan berhasil diekspor ke:\n" + f.getAbsolutePath());
                } catch (Exception ex) {
                    JOptionPane.showMessageDialog(this, "Gagal ekspor file: " + ex.getMessage(), "Ekspor Gagal", JOptionPane.ERROR_MESSAGE);
                }
            }
        });

        loadLap.run();

        p.add(filter, BorderLayout.NORTH);
        p.add(splitUtama, BorderLayout.CENTER);
        return p;
    }

    // ==================== TAB 6: PORTAL PEMASOK (TERIMA ORDER GUDANG & KLAIM RETUR) ====================
    private JPanel buatPanelPortalPemasok() {
        JPanel p = new JPanel(new BorderLayout(8, 8));
        p.setBorder(BorderFactory.createEmptyBorder(10, 10, 10, 10));

        // Filter & KPI Header Pemasok
        JPanel topPanel = new JPanel(new BorderLayout(8, 6));
        JPanel filterBar = new JPanel(new FlowLayout(FlowLayout.LEFT, 8, 4));
        filterBar.setBorder(BorderFactory.createTitledBorder("Identitas & Filter Orderan Pemasok"));

        cbPilihPemasokPortal = new JComboBox<>();
        cbPilihPemasokPortal.addItem("0 - Semua Pemasok");
        try {
            for (String pm : repo.getDaftarPemasok()) cbPilihPemasokPortal.addItem(pm);
        } catch (Exception ignored) {}

        // Jika login menggunakan akun pemasok1 / pemasok2, kunci pilihan ke pemasok terkait
        if ("pemasok1".equalsIgnoreCase(penggunaAktif.getUsername())) {
            for (int i = 0; i < cbPilihPemasokPortal.getItemCount(); i++) {
                if (cbPilihPemasokPortal.getItemAt(i).startsWith("1 - ")) {
                    cbPilihPemasokPortal.setSelectedIndex(i);
                    break;
                }
            }
            cbPilihPemasokPortal.setEnabled(false);
        } else if ("pemasok2".equalsIgnoreCase(penggunaAktif.getUsername())) {
            for (int i = 0; i < cbPilihPemasokPortal.getItemCount(); i++) {
                if (cbPilihPemasokPortal.getItemAt(i).startsWith("2 - ")) {
                    cbPilihPemasokPortal.setSelectedIndex(i);
                    break;
                }
            }
            cbPilihPemasokPortal.setEnabled(false);
        }

        cbFilterStatusOrderPemasok = new JComboBox<>(new String[]{
                "Semua Orderan",
                "Orderan Baru (Menunggu Respon)",
                "Diterima Pemasok (Siap Kirim)",
                "Dikirim Pemasok",
                "Selesai Diterima",
                "Ditolak Pemasok"
        });
        JButton btnMuatOrder = new JButton("Muat Orderan");

        lblKpiPemasok = new JLabel("Total Orderan: 0 | Menunggu Respon: 0 | Nilai Orderan: Rp0");
        lblKpiPemasok.setFont(new Font("SansSerif", Font.BOLD, 12));
        lblKpiPemasok.setForeground(new Color(25, 111, 61));

        filterBar.add(new JLabel("Pemasok:"));
        filterBar.add(cbPilihPemasokPortal);
        filterBar.add(new JLabel("Status PO:"));
        filterBar.add(cbFilterStatusOrderPemasok);
        filterBar.add(btnMuatOrder);
        filterBar.add(Box.createHorizontalStrut(12));
        filterBar.add(lblKpiPemasok);

        cbPilihPemasokPortal.addActionListener(e -> muatDataPortalPemasok());
        cbFilterStatusOrderPemasok.addActionListener(e -> muatDataPortalPemasok());
        btnMuatOrder.addActionListener(e -> muatDataPortalPemasok());

        topPanel.add(filterBar, BorderLayout.CENTER);
        p.add(topPanel, BorderLayout.NORTH);

        // Split Tengah: Atas = Daftar Orderan (PO) dari Admin Gudang, Bawah = Klaim Retur Barang Rusak
        modelOrderPemasok = new DefaultTableModel(
                new String[]{"ID", "No PO", "Tanggal Pesan", "Pemasok", "Kode Barang", "Nama Barang", "Jumlah Pesan", "Harga Beli", "Estimasi Total", "Status PO", "Catatan / Surat Jalan"}, 0
        ) {
            @Override
            public boolean isCellEditable(int row, int column) { return false; }
        };
        JTable tblOrderPemasok = new JTable(modelOrderPemasok);
        rapikanTabel(tblOrderPemasok);

        modelKlaimReturPemasok = new DefaultTableModel(
                new String[]{"ID", "No Klaim Retur", "No PO/Faktur", "Pemasok", "Barang", "Jml Rusak", "Alasan Kerusakan", "Status Klaim"}, 0
        ) {
            @Override
            public boolean isCellEditable(int row, int column) { return false; }
        };
        JTable tblKlaimRetur = new JTable(modelKlaimReturPemasok);
        rapikanTabel(tblKlaimRetur);

        JSplitPane splitTengah = new JSplitPane(JSplitPane.VERTICAL_SPLIT,
                wrapTitled(new JScrollPane(tblOrderPemasok), "Daftar Orderan Purchase Order (PO) dari Admin Gudang Toko Sinar Mart"),
                wrapTitled(new JScrollPane(tblKlaimRetur), "Daftar Klaim Retur Barang Rusak dari Gudang"));
        splitTengah.setDividerLocation(310);
        p.add(splitTengah, BorderLayout.CENTER);

        // Panel Aksi Pemasok
        JPanel pAksiPemasok = new JPanel(new GridLayout(2, 1, 4, 4));
        pAksiPemasok.setBorder(BorderFactory.createTitledBorder("Tindakan Pemasok (Terima Orderan, Kirim Surat Jalan & Proses Klaim Retur)"));

        JPanel barisPo = new JPanel(new FlowLayout(FlowLayout.LEFT, 8, 3));
        JTextField txtCatatanPemasok = new JTextField("Siap kirim sesuai jadwal & kuantitas PO", 24);
        JButton btnTerimaOrder = new JButton("1. Terima Pesanan (Konfirmasi PO)");
        btnTerimaOrder.setBackground(new Color(39, 174, 96));
        btnTerimaOrder.setForeground(Color.WHITE);

        JButton btnKirimOrder = new JButton("2. Kirim Barang & Terbitkan Surat Jalan");
        btnKirimOrder.setBackground(new Color(41, 128, 185));
        btnKirimOrder.setForeground(Color.WHITE);

        JButton btnTolakOrder = new JButton("3. Tolak Pesanan");
        btnTolakOrder.setBackground(new Color(192, 57, 43));
        btnTolakOrder.setForeground(Color.WHITE);

        barisPo.add(new JLabel("Catatan / No. Surat Jalan:"));
        barisPo.add(txtCatatanPemasok);
        barisPo.add(btnTerimaOrder);
        barisPo.add(btnKirimOrder);
        barisPo.add(btnTolakOrder);

        btnTerimaOrder.addActionListener(e -> {
            int r = tblOrderPemasok.getSelectedRow();
            if (r < 0) {
                JOptionPane.showMessageDialog(this, "Pilih baris orderan (PO) dari tabel terlebih dahulu.");
                return;
            }
            try {
                int poId = (int) modelOrderPemasok.getValueAt(r, 0);
                String noPo = modelOrderPemasok.getValueAt(r, 1).toString();
                String cat = txtCatatanPemasok.getText().trim();
                repo.responOrderanPemasok(penggunaAktif.getId(), poId, "Diterima Pemasok (Siap Kirim)", cat);
                JOptionPane.showMessageDialog(this, "Orderan " + noPo + " berhasil DITERIMA oleh Pemasok!");
                muatSemuaData();
            } catch (Exception ex) {
                JOptionPane.showMessageDialog(this, ex.getMessage(), "Gagal Terima Order", JOptionPane.ERROR_MESSAGE);
            }
        });

        btnKirimOrder.addActionListener(e -> {
            int r = tblOrderPemasok.getSelectedRow();
            if (r < 0) {
                JOptionPane.showMessageDialog(this, "Pilih baris orderan (PO) yang akan dikirim.");
                return;
            }
            try {
                int poId = (int) modelOrderPemasok.getValueAt(r, 0);
                String noPo = modelOrderPemasok.getValueAt(r, 1).toString();
                String noSj = JOptionPane.showInputDialog(this,
                        "Masukkan Nomor Surat Jalan Pengiriman untuk " + noPo + ":",
                        "SJ-" + LocalDate.now().toString().replace("-", "") + "-001");
                if (noSj == null) return;
                repo.responOrderanPemasok(penggunaAktif.getId(), poId, "Dikirim Pemasok", "Surat Jalan: " + noSj.trim() + " (" + txtCatatanPemasok.getText().trim() + ")");
                JOptionPane.showMessageDialog(this, "Status " + noPo + " diperbarui menjadi DIKIRIM PEMASOK (" + noSj + ").\nAdmin Gudang kini dapat mencatat penerimaan barang.");
                muatSemuaData();
            } catch (Exception ex) {
                JOptionPane.showMessageDialog(this, ex.getMessage(), "Gagal Kirim Order", JOptionPane.ERROR_MESSAGE);
            }
        });

        btnTolakOrder.addActionListener(e -> {
            int r = tblOrderPemasok.getSelectedRow();
            if (r < 0) {
                JOptionPane.showMessageDialog(this, "Pilih baris orderan (PO) terlebih dahulu.");
                return;
            }
            try {
                int poId = (int) modelOrderPemasok.getValueAt(r, 0);
                String noPo = modelOrderPemasok.getValueAt(r, 1).toString();
                String alasanTolak = JOptionPane.showInputDialog(this, "Alasan penolakan orderan " + noPo + ":", "Stok gudang pemasok sedang kosong");
                if (alasanTolak == null || alasanTolak.trim().isEmpty()) return;
                repo.responOrderanPemasok(penggunaAktif.getId(), poId, "Ditolak Pemasok", "Ditolak: " + alasanTolak.trim());
                JOptionPane.showMessageDialog(this, "Orderan " + noPo + " ditandai DITOLAK PEMASOK.");
                muatSemuaData();
            } catch (Exception ex) {
                JOptionPane.showMessageDialog(this, ex.getMessage(), "Gagal Tolak Order", JOptionPane.ERROR_MESSAGE);
            }
        });

        JPanel barisReturPm = new JPanel(new FlowLayout(FlowLayout.LEFT, 8, 3));
        JButton btnKirimPengganti = new JButton("Setujui Klaim Retur (Kirim Barang Pengganti)");
        JButton btnPotongTagihan = new JButton("Setujui Klaim Retur (Potong Tagihan / Kredit)");
        barisReturPm.add(new JLabel("Tindak Lanjut Klaim Retur Gudang:"));
        barisReturPm.add(btnKirimPengganti);
        barisReturPm.add(btnPotongTagihan);

        btnKirimPengganti.addActionListener(e -> prosesKlaimReturDiPortal(tblKlaimRetur, "Disetujui Pemasok (Barang Pengganti Dikirim)"));
        btnPotongTagihan.addActionListener(e -> prosesKlaimReturDiPortal(tblKlaimRetur, "Disetujui Pemasok (Potong Tagihan/Kredit)"));

        pAksiPemasok.add(barisPo);
        pAksiPemasok.add(barisReturPm);
        p.add(pAksiPemasok, BorderLayout.SOUTH);

        return p;
    }

    private void prosesKlaimReturDiPortal(JTable tbl, String keputusan) {
        int r = tbl.getSelectedRow();
        if (r < 0) {
            JOptionPane.showMessageDialog(this, "Pilih baris klaim retur pada tabel bawah terlebih dahulu.");
            return;
        }
        try {
            int id = (int) modelKlaimReturPemasok.getValueAt(r, 0);
            repo.selesaikanKlaimReturPemasok(penggunaAktif.getId(), id, keputusan);
            JOptionPane.showMessageDialog(this, "Status klaim retur diperbarui menjadi:\n" + keputusan);
            muatSemuaData();
        } catch (Exception ex) {
            JOptionPane.showMessageDialog(this, ex.getMessage(), "Gagal Proses Klaim", JOptionPane.ERROR_MESSAGE);
        }
    }

    private void muatDataPortalPemasok() {
        if (modelOrderPemasok == null || cbPilihPemasokPortal == null) return;
        try {
            String selPm = (String) cbPilihPemasokPortal.getSelectedItem();
            Integer pmId = null;
            if (selPm != null && !selPm.startsWith("0 - ")) {
                pmId = Integer.parseInt(selPm.split(" - ")[0]);
            }
            String filterStatus = (String) cbFilterStatusOrderPemasok.getSelectedItem();

            modelOrderPemasok.setRowCount(0);
            List<Object[]> listOrder = repo.getDaftarOrderanPemasok(pmId, filterStatus);
            int totalOrder = 0;
            int menungguRespon = 0;
            long totalNilai = 0;

            for (Object[] row : listOrder) {
                modelOrderPemasok.addRow(row);
                totalOrder++;
                if ("Menunggu Penerimaan".equalsIgnoreCase(row[9].toString())) {
                    menungguRespon++;
                }
                totalNilai += (Long) row[8];
            }

            if (lblKpiPemasok != null) {
                lblKpiPemasok.setText(String.format("Total Orderan: %d | Menunggu Respon: %d | Estimasi Nilai: Rp%,d",
                        totalOrder, menungguRespon, totalNilai));
            }

            if (modelKlaimReturPemasok != null) {
                modelKlaimReturPemasok.setRowCount(0);
                for (Object[] row : repo.getDaftarReturPemasokByPemasok(pmId)) {
                    modelKlaimReturPemasok.addRow(row);
                }
            }
        } catch (Exception ignored) {}
    }

    private void muatDataLaporanEksklusif(String periode) {
        try {
            if (modelLaba != null && "pemilik".equalsIgnoreCase(penggunaAktif.getPeran())) {
                modelLaba.setRowCount(0);
                for (Object[] row : repo.getLaporanLabaKotor(penggunaAktif, periode)) {
                    modelLaba.addRow(row);
                }
            }
            if (modelStokMenipisLap != null) {
                modelStokMenipisLap.setRowCount(0);
                for (Object[] row : repo.getDaftarBarang(true)) {
                    modelStokMenipisLap.addRow(new Object[]{row[0], row[1], row[2], row[6], row[7], row[9]});
                }
            }
            if (modelJejak != null) {
                modelJejak.setRowCount(0);
                for (Object[] row : repo.getDaftarJejakPerubahan()) modelJejak.addRow(row);
            }
        } catch (Exception ignored) {}
    }

    private JPanel wrapTitled(JComponent comp, String title) {
        JPanel p = new JPanel(new BorderLayout());
        p.setBorder(BorderFactory.createTitledBorder(title));
        p.add(comp, BorderLayout.CENTER);
        return p;
    }

    private void muatSemuaData() {
        try {
            if (modelHistoryTrx != null) {
                modelHistoryTrx.setRowCount(0);
                for (Object[] row : repo.getDaftarHistoryTransaksi()) modelHistoryTrx.addRow(row);
            }
            if (modelBarang != null) {
                modelBarang.setRowCount(0);
                boolean hanyaMenipis = chkFilterMenipis != null && chkFilterMenipis.isSelected();
                for (Object[] row : repo.getDaftarBarang(hanyaMenipis)) modelBarang.addRow(row);
            }
            if (modelStokMenipisPo != null) {
                modelStokMenipisPo.setRowCount(0);
                if (cbBarangPo != null) cbBarangPo.removeAllItems();
                for (Object[] row : repo.getDaftarBarang(true)) {
                    modelStokMenipisPo.addRow(new Object[]{row[0], row[1], row[2], row[3], row[6], row[7], row[9]});
                    if (cbBarangPo != null) {
                        cbBarangPo.addItem(row[0] + " - " + row[1] + " (Stok: " + row[6] + " / Min: " + row[7] + ")");
                    }
                }
            }
            if (modelPo != null) {
                modelPo.setRowCount(0);
                if (cbPoAktif != null) {
                    cbPoAktif.removeAllItems();
                    cbPoAktif.addItem("- Input Manual Tanpa PO -");
                }
                for (Object[] row : repo.getDaftarPurchaseOrder()) {
                    modelPo.addRow(row);
                    String statusPo = row[7].toString();
                    if (cbPoAktif != null && ("Menunggu Penerimaan".equalsIgnoreCase(statusPo)
                            || "Diterima Pemasok (Siap Kirim)".equalsIgnoreCase(statusPo)
                            || "Dikirim Pemasok".equalsIgnoreCase(statusPo))) {
                        String pmId = row[3].toString().split(" - ")[0];
                        cbPoAktif.addItem(row[1] + " | pmId=" + pmId + " | kode=" + row[4] + " | qty=" + row[6]);
                    }
                }
            }
            if (modelPenerimaan != null) {
                modelPenerimaan.setRowCount(0);
                if (modelPembayaranPengadaan != null) modelPembayaranPengadaan.setRowCount(0);
                for (Object[] row : repo.getDaftarPenerimaan()) {
                    modelPenerimaan.addRow(row);
                    if (modelPembayaranPengadaan != null) {
                        modelPembayaranPengadaan.addRow(new Object[]{
                                row[0], row[1], row[2], row[3], row[4], row[8], row[9], row[10]
                        });
                    }
                }
            }
            if (modelReturPemasok != null) {
                modelReturPemasok.setRowCount(0);
                for (Object[] row : repo.getDaftarReturPemasok()) modelReturPemasok.addRow(row);
            }
            if (modelRetur != null) {
                modelRetur.setRowCount(0);
                for (Object[] row : repo.getDaftarRetur()) modelRetur.addRow(row);
            }
            muatDataPortalPemasok();
            muatDataLaporanEksklusif("Harian");
        } catch (Exception ignored) {}
    }

    private static class PanelGrafikTerlaris extends JPanel {
        private Map<String, Integer> data = new LinkedHashMap<>();
        private String periode = "Harian";

        public void setData(Map<String, Integer> data, String periode) {
            this.data = data;
            this.periode = periode;
            repaint();
        }

        @Override
        protected void paintComponent(Graphics g) {
            super.paintComponent(g);
            Graphics2D g2 = (Graphics2D) g;
            g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);

            if (data == null || data.isEmpty()) {
                g2.setColor(Color.GRAY);
                g2.setFont(new Font("SansSerif", Font.ITALIC, 12));
                g2.drawString("Belum ada data penjualan untuk grafik periode " + periode + ".", 20, 40);
                return;
            }

            int maxVal = 1;
            for (int v : data.values()) if (v > maxVal) maxVal = v;

            int y = 20;
            int barHeight = 22;
            int labelW = 135;
            int maxBarW = Math.max(80, getWidth() - labelW - 65);

            Color[] palette = {
                    new Color(41, 128, 185),
                    new Color(39, 174, 96),
                    new Color(142, 68, 173),
                    new Color(230, 126, 34),
                    new Color(22, 160, 133)
            };

            int idx = 0;
            g2.setFont(new Font("SansSerif", Font.PLAIN, 11));
            for (Map.Entry<String, Integer> entry : data.entrySet()) {
                String nama = entry.getKey();
                if (nama.length() > 18) nama = nama.substring(0, 16) + "..";
                int val = entry.getValue();
                int barW = (int) ((double) val / maxVal * maxBarW);

                g2.setColor(Color.DARK_GRAY);
                g2.drawString(nama, 10, y + 15);

                g2.setColor(palette[idx % palette.length]);
                g2.fillRoundRect(labelW, y, Math.max(6, barW), barHeight, 6, 6);

                g2.setColor(Color.BLACK);
                g2.drawString(val + " pcs", labelW + Math.max(6, barW) + 6, y + 15);

                y += barHeight + 10;
                idx++;
            }
        }
    }
}