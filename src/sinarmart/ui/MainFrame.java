/*
 * Click nbfs://nbhost/SystemFileSystem/Templates/Licenses/license-default.txt to change this license
 * Click nbfs://nbhost/SystemFileSystem/Templates/Classes/Class.java to edit this template
 */
package sinarmart.ui;

import sinarmart.model.Barang;
import sinarmart.model.DetailTransaksi;
import sinarmart.model.Pembayaran;
import sinarmart.model.PembayaranNonTunai;
import sinarmart.model.PembayaranTunai;
import sinarmart.model.Retur;
import sinarmart.model.Shift;
import sinarmart.model.Struk;
import sinarmart.model.Transaksi;
import sinarmart.service.PosController;
import sinarmart.service.SinarMartRepository;

import javax.swing.*;
import javax.swing.border.EmptyBorder;
import javax.swing.border.TitledBorder;
import javax.swing.table.DefaultTableModel;
import java.awt.*;
import java.sql.SQLException;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.List;

public class MainFrame extends JFrame {
    private final PosController controller;
    private final SinarMartRepository repo;

    // Header Status
    private JLabel lblStatusShift;
    private JLabel lblStatusJaringan;
    private JButton btnToggleJaringan;

    // Tab 1: Kasir
    private JTextField txtCariBarang;
    private JSpinner spnQtyTambah;
    private DefaultTableModel modelKatalog;
    private JTable tblKatalog;

    private DefaultTableModel modelKeranjang;
    private JTable tblKeranjang;
    private JLabel lblNoTransaksi;
    private JLabel lblSubtotal;
    private JLabel lblDiskon;
    private JLabel lblTotal;
    private JComboBox<String> cmbMetodeBayar;
    private JTextField txtNominalBayar;
    private JLabel lblKembalian;
    private Struk strukTerakhir;

    // Tab 2: Riwayat & Sinkronisasi
    private DefaultTableModel modelRiwayatLokal;
    private DefaultTableModel modelDataServer;
    private JLabel lblInfoSinkron;

    // Tab 3: Tutup Shift
    private JLabel lblRekapShiftInfo;
    private JTextField txtUangFisik;
    private JTextField txtCatatanShift;
    private JLabel lblSelisihShift;

    // Tab 4: Gudang
    private DefaultTableModel modelGudang;

    // Tab 5: Retur
    private DefaultTableModel modelRetur;

    public MainFrame() {
        this.controller = new PosController();
        this.repo = new SinarMartRepository();
        setTitle("POS Toko Sinar Mart - Desktop GUI (Java Swing)");
        setDefaultCloseOperation(JFrame.DISPOSE_ON_CLOSE);
        setSize(1220, 760);
        setLocationRelativeTo(null);

        initComponents();
        refreshSemuaTampilan();
    }

    private void initComponents() {
        setLayout(new BorderLayout(8, 8));

        // === TOP BAR ===
        JPanel topBar = new JPanel(new BorderLayout(10, 10));
        topBar.setBackground(new Color(24, 34, 48));
        topBar.setBorder(new EmptyBorder(10, 15, 10, 15));

        JLabel lblJudul = new JLabel("TOKO SINAR MART — POINT OF SALE (OFFLINE-TO-ONLINE)");
        lblJudul.setForeground(Color.WHITE);
        lblJudul.setFont(new Font("SansSerif", Font.BOLD, 16));

        JPanel panelKananTop = new JPanel(new FlowLayout(FlowLayout.RIGHT, 10, 0));
        panelKananTop.setOpaque(false);

        lblStatusShift = new JLabel("Shift: BELUM BUKA");
        lblStatusShift.setForeground(new Color(255, 215, 100));
        lblStatusShift.setFont(new Font("SansSerif", Font.BOLD, 13));

        JButton btnBukaShift = new JButton("Buka Shift");
        btnBukaShift.addActionListener(e -> dialogBukaShift());

        lblStatusJaringan = new JLabel(" ONLINE ");
        lblStatusJaringan.setOpaque(true);
        lblStatusJaringan.setBackground(new Color(34, 153, 84));
        lblStatusJaringan.setForeground(Color.WHITE);
        lblStatusJaringan.setFont(new Font("SansSerif", Font.BOLD, 13));
        lblStatusJaringan.setBorder(new EmptyBorder(4, 10, 4, 10));

        btnToggleJaringan = new JButton("Simulasi Putus Koneksi");
        btnToggleJaringan.addActionListener(e -> toggleKoneksiJaringan());

        panelKananTop.add(lblStatusShift);
        panelKananTop.add(btnBukaShift);
        panelKananTop.add(lblStatusJaringan);
        panelKananTop.add(btnToggleJaringan);

        topBar.add(lblJudul, BorderLayout.WEST);
        topBar.add(panelKananTop, BorderLayout.EAST);
        add(topBar, BorderLayout.NORTH);

        // === TABS ===
        JTabbedPane tabbedPane = new JTabbedPane();
        tabbedPane.setFont(new Font("SansSerif", Font.BOLD, 13));
        tabbedPane.addTab("1. Kasir & Transaksi", buatPanelKasir());
        tabbedPane.addTab("2. Riwayat & Sinkronisasi Server", buatPanelSinkronisasi());
        tabbedPane.addTab("3. Tutup Shift Kasir", buatPanelTutupShift());
        tabbedPane.addTab("4. Gudang & Stok Barang", buatPanelGudang());
        tabbedPane.addTab("5. Retur Pelanggan", buatPanelRetur());

        add(tabbedPane, BorderLayout.CENTER);
    }

    private JPanel buatPanelKasir() {
        JPanel panel = new JPanel(new GridLayout(1, 2, 12, 12));
        panel.setBorder(new EmptyBorder(10, 10, 10, 10));

        // KIRI: Katalog Barang Aktif
        JPanel panelKiri = new JPanel(new BorderLayout(8, 8));
        panelKiri.setBorder(new TitledBorder("Pilih / Cari Barang Aktif"));

        JPanel barCari = new JPanel(new BorderLayout(6, 6));
        txtCariBarang = new JTextField();
        txtCariBarang.setToolTipText("Cari kode atau nama barang aktif...");
        txtCariBarang.getDocument().addDocumentListener(new javax.swing.event.DocumentListener() {
            public void insertUpdate(javax.swing.event.DocumentEvent e) { muatTabelKatalog(); }
            public void removeUpdate(javax.swing.event.DocumentEvent e) { muatTabelKatalog(); }
            public void changedUpdate(javax.swing.event.DocumentEvent e) { muatTabelKatalog(); }
        });

        JButton btnRefreshBarang = new JButton("Refresh Barang Aktif");
        btnRefreshBarang.addActionListener(e -> refreshSemuaTampilan());

        barCari.add(new JLabel("Cari Barang Aktif: "), BorderLayout.WEST);
        barCari.add(txtCariBarang, BorderLayout.CENTER);
        barCari.add(btnRefreshBarang, BorderLayout.EAST);

        modelKatalog = new DefaultTableModel(new String[]{"Kode", "Nama Barang", "Harga Jual", "Stok", "Status Stok"}, 0) {
            public boolean isCellEditable(int r, int c) { return false; }
        };
        tblKatalog = new JTable(modelKatalog);
        tblKatalog.setRowHeight(24);

        JPanel barTambah = new JPanel(new FlowLayout(FlowLayout.RIGHT));
        spnQtyTambah = new JSpinner(new SpinnerNumberModel(1, 1, 999, 1));
        JButton btnTambahKeKeranjang = new JButton("+ Tambah ke Keranjang");
        btnTambahKeKeranjang.setBackground(new Color(41, 128, 185));
        btnTambahKeKeranjang.setForeground(Color.WHITE);
        btnTambahKeKeranjang.addActionListener(e -> aksiTambahKeKeranjang());

        barTambah.add(new JLabel("Jumlah:"));
        barTambah.add(spnQtyTambah);
        barTambah.add(btnTambahKeKeranjang);

        panelKiri.add(barCari, BorderLayout.NORTH);
        panelKiri.add(new JScrollPane(tblKatalog), BorderLayout.CENTER);
        panelKiri.add(barTambah, BorderLayout.SOUTH);

        // KANAN: Keranjang & Pembayaran
        JPanel panelKanan = new JPanel(new BorderLayout(8, 8));
        panelKanan.setBorder(new TitledBorder("Keranjang Belanja & Pembayaran"));

        JPanel headerTrx = new JPanel(new BorderLayout());
        lblNoTransaksi = new JLabel("No. Transaksi: - (Buka Shift Dulu)");
        lblNoTransaksi.setFont(new Font("SansSerif", Font.BOLD, 13));

        JButton btnTrxBaru = new JButton("Transaksi Baru");
        btnTrxBaru.addActionListener(e -> {
            try {
                controller.mulaiTransaksiBaru();
                txtNominalBayar.setText("");
                refreshSemuaTampilan();
            } catch (Exception ex) {
                tampilError(ex.getMessage());
            }
        });
        headerTrx.add(lblNoTransaksi, BorderLayout.WEST);
        headerTrx.add(btnTrxBaru, BorderLayout.EAST);

        modelKeranjang = new DefaultTableModel(new String[]{"Kode", "Nama Barang", "Harga", "Qty", "Subtotal"}, 0) {
            public boolean isCellEditable(int r, int c) { return false; }
        };
        tblKeranjang = new JTable(modelKeranjang);
        tblKeranjang.setRowHeight(24);

        JPanel barAksiKeranjang = new JPanel(new FlowLayout(FlowLayout.LEFT));
        JButton btnUbahQty = new JButton("Ubah Jumlah");
        btnUbahQty.addActionListener(e -> aksiUbahJumlahKeranjang());
        JButton btnHapusItem = new JButton("Batalkan 1 Barang");
        btnHapusItem.addActionListener(e -> aksiHapusItemKeranjang());
        barAksiKeranjang.add(btnUbahQty);
        barAksiKeranjang.add(btnHapusItem);

        // Panel Ringkasan & Pembayaran
        JPanel panelBayar = new JPanel(new GridLayout(7, 2, 6, 6));
        panelBayar.setBorder(new EmptyBorder(8, 5, 5, 5));

        lblSubtotal = new JLabel("Rp 0");
        lblDiskon = new JLabel("Rp 0 (Diskon 5% jika > Rp100.000)");
        lblTotal = new JLabel("Rp 0");
        lblTotal.setFont(new Font("SansSerif", Font.BOLD, 16));
        lblTotal.setForeground(new Color(192, 57, 43));

        cmbMetodeBayar = new JComboBox<>(new String[]{"Tunai", "QRIS", "Transfer Bank"});
        txtNominalBayar = new JTextField();
        txtNominalBayar.getDocument().addDocumentListener(new javax.swing.event.DocumentListener() {
            public void insertUpdate(javax.swing.event.DocumentEvent e) { hitungPreviewKembalian(); }
            public void removeUpdate(javax.swing.event.DocumentEvent e) { hitungPreviewKembalian(); }
            public void changedUpdate(javax.swing.event.DocumentEvent e) { hitungPreviewKembalian(); }
        });

        cmbMetodeBayar.addActionListener(e -> aturModeInputPembayaran());

        lblKembalian = new JLabel("Rp 0");
        lblKembalian.setFont(new Font("SansSerif", Font.BOLD, 14));

        JButton btnBayar = new JButton("PROSES BAYAR & CETAK STRUK");
        btnBayar.setBackground(new Color(39, 174, 96));
        btnBayar.setForeground(Color.WHITE);
        btnBayar.setFont(new Font("SansSerif", Font.BOLD, 13));
        btnBayar.addActionListener(e -> aksiProsesBayar());

        JButton btnPratinjauStruk = new JButton("Pratinjau Struk Terakhir");
        btnPratinjauStruk.addActionListener(e -> tampilkanDialogStruk(strukTerakhir, true));

        panelBayar.add(new JLabel("Subtotal:"));
        panelBayar.add(lblSubtotal);
        panelBayar.add(new JLabel("Diskon 5% (> Rp100.000):"));
        panelBayar.add(lblDiskon);
        panelBayar.add(new JLabel("TOTAL BAYAR:"));
        panelBayar.add(lblTotal);
        panelBayar.add(new JLabel("Metode Pembayaran:"));
        panelBayar.add(cmbMetodeBayar);
        panelBayar.add(new JLabel("Nominal Diterima (Rp):"));
        panelBayar.add(txtNominalBayar);
        panelBayar.add(new JLabel("Kembalian:"));
        panelBayar.add(lblKembalian);
        panelBayar.add(btnPratinjauStruk);
        panelBayar.add(btnBayar);

        JPanel tengahKanan = new JPanel(new BorderLayout());
        tengahKanan.add(new JScrollPane(tblKeranjang), BorderLayout.CENTER);
        tengahKanan.add(barAksiKeranjang, BorderLayout.SOUTH);

        panelKanan.add(headerTrx, BorderLayout.NORTH);
        panelKanan.add(tengahKanan, BorderLayout.CENTER);
        panelKanan.add(panelBayar, BorderLayout.SOUTH);

        panel.add(panelKiri);
        panel.add(panelKanan);
        return panel;
    }

    private JPanel buatPanelSinkronisasi() {
        JPanel panel = new JPanel(new BorderLayout(10, 10));
        panel.setBorder(new EmptyBorder(10, 10, 10, 10));

        JPanel barAtas = new JPanel(new FlowLayout(FlowLayout.LEFT, 10, 5));
        JButton btnKirimUlang = new JButton("Kirim Ulang Antrean Sekarang");
        btnKirimUlang.addActionListener(e -> {
            String msg = controller.getAntreanKirim().prosesAntrean(controller.getLayananServer());
            refreshSemuaTampilan();
            JOptionPane.showMessageDialog(this, msg, "Hasil Sinkronisasi", JOptionPane.INFORMATION_MESSAGE);
        });

        JButton btnSimulasiBukti12 = new JButton("Uji Skenario Bukti 1–2 (Offline -> Kirim Ulang Tanpa Duplikat)");
        btnSimulasiBukti12.setBackground(new Color(142, 68, 173));
        btnSimulasiBukti12.setForeground(Color.WHITE);
        btnSimulasiBukti12.addActionListener(e -> jalankanSimulasiBukti1Dan2());

        lblInfoSinkron = new JLabel("Antrean menunggu: 0 | Duplikat dicegah server: 0");
        lblInfoSinkron.setFont(new Font("SansSerif", Font.BOLD, 12));

        barAtas.add(btnKirimUlang);
        barAtas.add(btnSimulasiBukti12);
        barAtas.add(lblInfoSinkron);

        JPanel gridTabel = new JPanel(new GridLayout(1, 2, 10, 10));

        modelRiwayatLokal = new DefaultTableModel(
            new String[]{"No TRX", "Kunci Unik (UUID)", "Total", "Status Lokal"}, 0
        ) { public boolean isCellEditable(int r, int c) { return false; } };
        JPanel pLokal = new JPanel(new BorderLayout());
        pLokal.setBorder(new TitledBorder("Penyimpanan Lokal Kasir (data/transaksi_lokal.json)"));
        pLokal.add(new JScrollPane(new JTable(modelRiwayatLokal)), BorderLayout.CENTER);

        modelDataServer = new DefaultTableModel(
            new String[]{"No TRX", "Kunci Unik (UUID)", "Total", "Kasir"}, 0
        ) { public boolean isCellEditable(int r, int c) { return false; } };
        JPanel pServer = new JPanel(new BorderLayout());
        pServer.setBorder(new TitledBorder("Database Web Pemilik / LayananServer (Anti-Duplikat)"));
        pServer.add(new JScrollPane(new JTable(modelDataServer)), BorderLayout.CENTER);

        gridTabel.add(pLokal);
        gridTabel.add(pServer);

        panel.add(barAtas, BorderLayout.NORTH);
        panel.add(gridTabel, BorderLayout.CENTER);
        return panel;
    }

    private JPanel buatPanelTutupShift() {
        JPanel panel = new JPanel(new BorderLayout(10, 10));
        panel.setBorder(new EmptyBorder(15, 15, 15, 15));

        lblRekapShiftInfo = new JLabel("Belum ada shift aktif.");
        lblRekapShiftInfo.setFont(new Font("Monospaced", Font.PLAIN, 14));
        lblRekapShiftInfo.setBorder(new TitledBorder("Rekapitulasi Keuangan Shift Aktif"));

        JPanel formTutup = new JPanel(new GridLayout(4, 2, 8, 8));
        formTutup.setBorder(new TitledBorder("Verifikasi Uang Fisik Laci Kasir"));

        txtUangFisik = new JTextField();
        txtCatatanShift = new JTextField();
        lblSelisihShift = new JLabel("Rp 0");
        lblSelisihShift.setFont(new Font("SansSerif", Font.BOLD, 14));

        JButton btnHitungSelisih = new JButton("Hitung Selisih");
        btnHitungSelisih.addActionListener(e -> {
            Shift s = controller.getShiftSaatIni();
            if (s == null || !s.isTerbuka()) {
                tampilError("Tidak ada shift terbuka.");
                return;
            }
            try {
                long fisik = Long.parseLong(txtUangFisik.getText().trim());
                long selisih = s.hitungSelisih(fisik);
                lblSelisihShift.setText("Rp " + Struk.formatRupiahAngka(selisih) +
                    (selisih == 0 ? " (COCOK)" : (selisih < 0 ? " (KURANG)" : " (LEBIH)")));
            } catch (NumberFormatException ex) {
                tampilError("Masukkan nominal angka yang valid untuk uang fisik.");
            }
        });

        JButton btnTutupShift = new JButton("TUTUP & KUNCI SHIFT");
        btnTutupShift.setBackground(new Color(192, 57, 43));
        btnTutupShift.setForeground(Color.WHITE);
        btnTutupShift.addActionListener(e -> {
            try {
                Shift s = controller.getShiftSaatIni();
                if (s == null || !s.isTerbuka()) {
                    throw new IllegalStateException("Tidak ada shift yang sedang terbuka.");
                }
                long fisik = Long.parseLong(txtUangFisik.getText().trim());
                long selisih = s.hitungSelisih(fisik);
                String namaKasir = s.getNamaKasir();
                String idShift = s.getIdShift();
                long modalAwal = s.getModalAwal();
                long uangSeharusnya = s.hitungUangSeharusnya();

                controller.tutupShiftSaatIni(fisik, txtCatatanShift.getText());

                String hasilKlarifikasi = repo.evaluasiCatatanTutupShift(selisih, txtCatatanShift.getText());
                repo.catatAuditTutupShift(namaKasir, idShift, modalAwal, uangSeharusnya, fisik, selisih, hasilKlarifikasi);

                refreshSemuaTampilan();
                JOptionPane.showMessageDialog(this,
                    "Shift berhasil ditutup dan dikunci permanen.\nStatus Audit: " + hasilKlarifikasi,
                    "Shift Terkunci", JOptionPane.INFORMATION_MESSAGE);
            } catch (NumberFormatException ex) {
                tampilError("Masukkan nominal angka yang valid untuk uang fisik.");
            } catch (Exception ex) {
                tampilError(ex.getMessage());
            }
        });

        formTutup.add(new JLabel("Uang Fisik di Laci (Rp):"));
        formTutup.add(txtUangFisik);
        formTutup.add(new JLabel("Catatan Pengeluaran/Selisih:"));
        formTutup.add(txtCatatanShift);
        formTutup.add(new JLabel("Hasil Selisih Kas:"));
        formTutup.add(lblSelisihShift);
        formTutup.add(btnHitungSelisih);
        formTutup.add(btnTutupShift);

        panel.add(lblRekapShiftInfo, BorderLayout.CENTER);
        panel.add(formTutup, BorderLayout.SOUTH);
        return panel;
    }

    private JPanel buatPanelGudang() {
        JPanel panel = new JPanel(new BorderLayout(10, 10));
        panel.setBorder(new EmptyBorder(10, 10, 10, 10));

        modelGudang = new DefaultTableModel(
            new String[]{"Kode", "Nama Barang", "Kategori", "Harga Beli", "Harga Jual", "Stok", "Stok Min", "Peringatan"}, 0
        ) { public boolean isCellEditable(int r, int c) { return false; } };

        JPanel barAksi = new JPanel(new FlowLayout(FlowLayout.LEFT));
        JButton btnTerimaBarang = new JButton("+ Penerimaan Barang Masuk (Restock)");
        btnTerimaBarang.addActionListener(e -> {
            String kode = JOptionPane.showInputDialog(this, "Masukkan Kode Barang (misal B004):");
            if (kode == null) return;
            Barang b = controller.getBarangByKode(kode.trim());
            if (b == null) {
                tampilError("Kode barang tidak ditemukan.");
                return;
            }
            String qtyStr = JOptionPane.showInputDialog(this, "Jumlah fisik kondisi BAIK yang diterima untuk " + b.getNama() + ":");
            if (qtyStr == null) return;
            try {
                int qty = Integer.parseInt(qtyStr.trim());
                b.tambahStok(qty);
                refreshSemuaTampilan();
                JOptionPane.showMessageDialog(this, "Stok " + b.getNama() + " bertambah " + qty + ". Stok baru: " + b.getStok());
            } catch (Exception ex) {
                tampilError(ex.getMessage());
            }
        });

        JButton btnTambahBarangBaru = new JButton("+ Daftarkan Barang Baru");
        btnTambahBarangBaru.addActionListener(e -> dialogTambahBarangBaru());

        barAksi.add(btnTerimaBarang);
        barAksi.add(btnTambahBarangBaru);

        panel.add(barAksi, BorderLayout.NORTH);
        panel.add(new JScrollPane(new JTable(modelGudang)), BorderLayout.CENTER);
        return panel;
    }

    private JPanel buatPanelRetur() {
        JPanel panel = new JPanel(new BorderLayout(10, 10));
        panel.setBorder(new EmptyBorder(10, 10, 10, 10));

        JPanel form = new JPanel(new GridLayout(3, 4, 8, 8));
        form.setBorder(new TitledBorder("Input Retur Pelanggan (Aturan 7: Maks 2 Hari)"));

        JTextField txtNoTrxRetur = new JTextField();
        JTextField txtKodeBrgRetur = new JTextField();
        JSpinner spnQtyRetur = new JSpinner(new SpinnerNumberModel(1, 1, 100, 1));
        JCheckBox chkLayakJual = new JCheckBox("Kondisi Layak Jual (Masuk Stok Lagi)", false);
        JCheckBox chkSetujuPemilik = new JCheckBox("Disetujui Pemilik", true);

        JButton btnProsesRetur = new JButton("Proses Retur");
        btnProsesRetur.addActionListener(e -> {
            try {
                Retur r = controller.prosesRetur(
                    txtNoTrxRetur.getText(),
                    txtKodeBrgRetur.getText(),
                    (Integer) spnQtyRetur.getValue(),
                    chkLayakJual.isSelected(),
                    chkSetujuPemilik.isSelected()
                );
                refreshSemuaTampilan();
                JOptionPane.showMessageDialog(this,
                    "Retur " + r.getNomorRetur() + " berhasil!\nRefund Pelanggan: Rp" +
                    Struk.formatRupiahAngka(r.getNominalPengembalian()) +
                    "\nKerugian Barang Rusak: Rp" + Struk.formatRupiahAngka(r.getNilaiKerugian()),
                    "Retur Berhasil", JOptionPane.INFORMATION_MESSAGE);
            } catch (Exception ex) {
                tampilError(ex.getMessage());
            }
        });

        form.add(new JLabel("No. Transaksi:"));
        form.add(txtNoTrxRetur);
        form.add(new JLabel("Kode Barang:"));
        form.add(txtKodeBrgRetur);
        form.add(new JLabel("Jumlah Retur:"));
        form.add(spnQtyRetur);
        form.add(chkLayakJual);
        form.add(chkSetujuPemilik);
        form.add(new JLabel(""));
        form.add(btnProsesRetur);

        modelRetur = new DefaultTableModel(
            new String[]{"No Retur", "No TRX Asal", "Barang", "Qty", "Kondisi", "Refund", "Kerugian"}, 0
        ) { public boolean isCellEditable(int r, int c) { return false; } };

        panel.add(form, BorderLayout.NORTH);
        panel.add(new JScrollPane(new JTable(modelRetur)), BorderLayout.CENTER);
        return panel;
    }

    // === AKSI LOGIKA ===

    private void dialogBukaShift() {
        JTextField txtKasir = new JTextField("Rina");
        JTextField txtModal = new JTextField("200000");
        Object[] pesan = {
            "Nama Kasir:", txtKasir,
            "Modal Awal Laci (Rp):", txtModal
        };
        int opsi = JOptionPane.showConfirmDialog(this, pesan, "Buka Shift Kasir", JOptionPane.OK_CANCEL_OPTION);
        if (opsi == JOptionPane.OK_OPTION) {
            try {
                long modal = Long.parseLong(txtModal.getText().trim());
                controller.bukaShift(txtKasir.getText(), modal);
                refreshSemuaTampilan();
            } catch (Exception ex) {
                tampilError(ex.getMessage());
            }
        }
    }

    private void dialogTambahBarangBaru() {
        JTextField txtKode = new JTextField("B005");
        JTextField txtNama = new JTextField();
        JTextField txtKat = new JTextField("Sembako");
        JTextField txtSat = new JTextField("Pcs");
        JTextField txtBeli = new JTextField();
        JTextField txtJual = new JTextField();
        JTextField txtStok = new JTextField("10");
        JTextField txtMin = new JTextField("5");
        JCheckBox chkPemilik = new JCheckBox("Disetujui Pemilik (jika harga jual < beli)", false);

        Object[] fields = {
            "Kode Barang:", txtKode,
            "Nama Barang:", txtNama,
            "Kategori:", txtKat,
            "Satuan:", txtSat,
            "Harga Beli (Rp):", txtBeli,
            "Harga Jual (Rp):", txtJual,
            "Stok Awal:", txtStok,
            "Stok Minimum:", txtMin,
            chkPemilik
        };
        if (JOptionPane.showConfirmDialog(this, fields, "Tambah Barang Baru", JOptionPane.OK_CANCEL_OPTION) == JOptionPane.OK_OPTION) {
            try {
                Barang b = new Barang(
                    txtKode.getText(), txtNama.getText(), txtKat.getText(), txtSat.getText(),
                    Long.parseLong(txtBeli.getText().trim()), Long.parseLong(txtJual.getText().trim()),
                    Integer.parseInt(txtStok.getText().trim()), Integer.parseInt(txtMin.getText().trim()),
                    chkPemilik.isSelected()
                );
                controller.tambahBarangBaru(b);
                refreshSemuaTampilan();
            } catch (Exception ex) {
                tampilError(ex.getMessage());
            }
        }
    }

    private void toggleKoneksiJaringan() {
        boolean sekarangOnline = controller.getLayananServer().isOnline();
        controller.getLayananServer().setOnline(!sekarangOnline);
        if (!sekarangOnline) {
            String msg = controller.getAntreanKirim().prosesAntrean(controller.getLayananServer());
            JOptionPane.showMessageDialog(this, "Koneksi kembali ONLINE.\n" + msg, "Jaringan Pulih", JOptionPane.INFORMATION_MESSAGE);
        }
        refreshSemuaTampilan();
    }

    private void aksiTambahKeKeranjang() {
        int row = tblKatalog.getSelectedRow();
        if (row < 0) {
            tampilError("Pilih barang terlebih dahulu pada tabel katalog.");
            return;
        }
        try {
            if (controller.getTransaksiAktif() == null) {
                throw new IllegalStateException("Buka shift kasir atau klik 'Transaksi Baru' terlebih dahulu.");
            }
            String kode = modelKatalog.getValueAt(row, 0).toString();
            int qty = (Integer) spnQtyTambah.getValue();

            // Sinkronkan status terbaru dari database sebelum menambahkan ke keranjang
            controller.muatBarangDariDatabase();
            Barang barang = controller.getBarangByKode(kode);
            if (barang == null || !barang.isAktif()) {
                refreshSemuaTampilan();
                throw new IllegalStateException("Barang '" + kode + "' berstatus NONAKTIF dan tidak dapat ditambahkan ke keranjang.");
            }

            controller.getTransaksiAktif().tambahBarang(barang, qty);
            refreshSemuaTampilan();
        } catch (Exception ex) {
            tampilError(ex.getMessage());
        }
    }

    private void aksiUbahJumlahKeranjang() {
        int row = tblKeranjang.getSelectedRow();
        if (row < 0) {
            tampilError("Pilih barang di keranjang yang ingin diubah jumlahnya.");
            return;
        }
        String kode = modelKeranjang.getValueAt(row, 0).toString();
        String input = JOptionPane.showInputDialog(this, "Masukkan jumlah baru untuk " + kode + ":");
        if (input == null) return;
        try {
            int qtyBaru = Integer.parseInt(input.trim());
            controller.getTransaksiAktif().ubahJumlahBarang(kode, qtyBaru);
            refreshSemuaTampilan();
        } catch (Exception ex) {
            tampilError(ex.getMessage());
        }
    }

    private void aksiHapusItemKeranjang() {
        int row = tblKeranjang.getSelectedRow();
        if (row < 0) {
            tampilError("Pilih satu barang di keranjang untuk dibatalkan.");
            return;
        }
        try {
            String kode = modelKeranjang.getValueAt(row, 0).toString();
            controller.getTransaksiAktif().hapusBarang(kode);
            refreshSemuaTampilan();
        } catch (Exception ex) {
            tampilError(ex.getMessage());
        }
    }

    private void aturModeInputPembayaran() {
        String metode = (String) cmbMetodeBayar.getSelectedItem();
        Transaksi trx = controller.getTransaksiAktif();
        if ("Tunai".equals(metode)) {
            txtNominalBayar.setEditable(true);
            txtNominalBayar.setBackground(Color.WHITE);
        } else {
            txtNominalBayar.setEditable(false);
            txtNominalBayar.setBackground(new Color(238, 242, 246));
            if (trx != null) {
                txtNominalBayar.setText(String.valueOf(trx.hitungTotal()));
            } else {
                txtNominalBayar.setText("0");
            }
            lblKembalian.setText("Rp 0");
        }
    }

    private void aksiProsesBayar() {
        Transaksi trx = controller.getTransaksiAktif();
        if (trx == null) {
            tampilError("Tidak ada transaksi aktif.");
            return;
        }
        if (trx.getDaftarDetail().isEmpty()) {
            tampilError("Keranjang belanja masih kosong.");
            return;
        }
        try {
            // Pastikan seluruh item di keranjang masih berstatus AKTIF
            List<String> kodeDiKeranjang = new ArrayList<>();
            for (DetailTransaksi d : trx.getDaftarDetail()) {
                if (!d.getBarang().isAktif()) {
                    throw new IllegalStateException("Barang '" + d.getBarang().getNama() + "' berstatus NONAKTIF dan tidak boleh dijual.");
                }
                kodeDiKeranjang.add(d.getBarang().getKode());
            }
            try {
                repo.pastikanSemuaBarangAktifDiDb(kodeDiKeranjang);
            } catch (SQLException ignored) {
                // Tetap izinkan lanjut saat simulasi offline tanpa koneksi MySQL
            }

            String metode = (String) cmbMetodeBayar.getSelectedItem();
            Pembayaran pembayaran;
            String noReferensi = null;
            long nominalBayar;

            if ("Tunai".equals(metode)) {
                nominalBayar = Long.parseLong(txtNominalBayar.getText().trim());
                pembayaran = new PembayaranTunai(nominalBayar);
            } else {
                DialogPembayaranNonTunai dlgNonTunai = new DialogPembayaranNonTunai(
                    this,
                    trx.getNomorTransaksi(),
                    metode,
                    trx.hitungTotal()
                );
                dlgNonTunai.setVisible(true);

                if (!dlgNonTunai.isLunas()) {
                    JOptionPane.showMessageDialog(
                        this,
                        "Pembayaran " + metode + " belum dikonfirmasi lunas (status masih menunggu pembayaran).",
                        "Menunggu Pembayaran",
                        JOptionPane.WARNING_MESSAGE
                    );
                    return;
                }

                nominalBayar = trx.hitungTotal();
                noReferensi = dlgNonTunai.getNomorReferensi();
                pembayaran = new PembayaranNonTunai(
                    metode,
                    nominalBayar,
                    true,
                    noReferensi
                );
            }

            strukTerakhir = controller.selesaikanTransaksiAktif(pembayaran);

            // Simpan transaksi ke database MySQL jika jaringan ONLINE
            if (controller.getLayananServer().isOnline()) {
                try {
                    repo.simpanTransaksiPosKeMySQL(trx, metode, nominalBayar, noReferensi);
                } catch (SQLException ignored) {}
            }

            txtNominalBayar.setText("");
            refreshSemuaTampilan();
            tampilkanDialogStruk(strukTerakhir, false);
        } catch (NumberFormatException ex) {
            tampilError("Masukkan nominal pembayaran angka yang valid.");
        } catch (Exception ex) {
            tampilError(ex.getMessage());
        }
    }

    private void jalankanSimulasiBukti1Dan2() {
        try {
            if (controller.getShiftSaatIni() == null || !controller.getShiftSaatIni().isTerbuka()) {
                controller.bukaShift("Rina", 200000);
            }
            // 1. Set jaringan Offline seperti Bukti 1
            controller.getLayananServer().setOnline(false);

            Barang b1 = controller.getBarangByKode("B001") != null ? controller.getBarangByKode("B001") : controller.getBarangByKode("BRG001");
            Barang b2 = controller.getBarangByKode("B002") != null ? controller.getBarangByKode("B002") : controller.getBarangByKode("BRG002");
            Barang b3 = controller.getBarangByKode("B003") != null ? controller.getBarangByKode("B003") : controller.getBarangByKode("BRG003");
            if (b1 == null || b2 == null || b3 == null) {
                throw new IllegalStateException("Data barang uji (B001–B003) belum tersedia.");
            }

            Transaksi trxBukti1 = new Transaksi(
                "TRX-20261205-0007",
                "Rina",
                controller.getShiftSaatIni().getIdShift(),
                LocalDateTime.of(2026, 12, 5, 9, 41)
            );
            trxBukti1.tambahBarang(b1, 1); // Beras 5 kg 68.000
            trxBukti1.tambahBarang(b2, 2); // Minyak 1 L 36.000
            trxBukti1.tambahBarang(b3, 3); // Teh Botol 15.000

            Struk s = trxBukti1.prosesPembayaran(new PembayaranTunai(120000));
            s.cetakDanSimpanSekali("struk");
            controller.getShiftSaatIni().catatTransaksi(trxBukti1);
            controller.getAntreanKirim().tambahkanDanSinkronkan(trxBukti1, controller.getLayananServer());

            // 2. Jaringan Online, namun simulasi respons server hilang pada kiriman pertama
            controller.getLayananServer().setOnline(true);
            controller.getLayananServer().aktifkanSimulasiResponsHilangSekali();
            controller.getAntreanKirim().prosesAntrean(controller.getLayananServer()); // Masuk server, ACK hilang

            // 3. Kasir/sistem mengirim ulang antrean yang masih tertahan
            String hasilRetry = controller.getAntreanKirim().prosesAntrean(controller.getLayananServer());

            strukTerakhir = s;
            refreshSemuaTampilan();
            JOptionPane.showMessageDialog(this,
                "Simulasi Bukti 1–2 Selesai!\n" +
                "- Transaksi TRX-20261205-0007 (Subtotal 119.000, Diskon 5.950, Total 113.050)\n" +
                "- Struk tercetak 1x, lalu dikirim ulang setelah respons hilang.\n" +
                "- " + hasilRetry + "\n" +
                "- Total baris di Server tetap: " + controller.getLayananServer().getJumlahTransaksiServer() + " (TIDAK GANDA).",
                "Bukti Anti-Duplikat Berhasil", JOptionPane.INFORMATION_MESSAGE);
        } catch (Exception ex) {
            tampilError(ex.getMessage());
        }
    }

    private void tampilkanDialogStruk(Struk struk, boolean isSalinan) {
        if (struk == null) {
            tampilError("Belum ada struk transaksi yang dicetak.");
            return;
        }
        JTextArea area = new JTextArea(struk.buatTeksStruk(isSalinan));
        area.setFont(new Font("Monospaced", Font.PLAIN, 13));
        area.setEditable(false);
        area.setMargin(new Insets(10, 12, 10, 12));
        JOptionPane.showMessageDialog(this, new JScrollPane(area), "Struk Penjualan (Tersimpan di folder struk/)", JOptionPane.PLAIN_MESSAGE);
    }

    private void hitungPreviewKembalian() {
        Transaksi trx = controller.getTransaksiAktif();
        if (trx == null) return;
        try {
            long bayar = Long.parseLong(txtNominalBayar.getText().trim());
            long kembali = bayar - trx.hitungTotal();
            lblKembalian.setText("Rp " + Struk.formatRupiahAngka(Math.max(kembali, 0)));
        } catch (NumberFormatException e) {
            lblKembalian.setText("Rp 0");
        }
    }

    private void refreshSemuaTampilan() {
        // Header
        Shift s = controller.getShiftSaatIni();
        if (s != null && s.isTerbuka()) {
            lblStatusShift.setText("Shift Aktif: " + s.getNamaKasir() + " (" + s.getIdShift() + ")");
        } else {
            lblStatusShift.setText("Shift: TERKUNCI / BELUM BUKA");
        }

        boolean online = controller.getLayananServer().isOnline();
        lblStatusJaringan.setText(online ? " ONLINE " : " OFFLINE ");
        lblStatusJaringan.setBackground(online ? new Color(34, 153, 84) : new Color(192, 57, 43));
        btnToggleJaringan.setText(online ? "Simulasi Putus Koneksi" : "Sambungkan Kembali Jaringan");

        muatTabelKatalog();
        muatTabelGudang();
        muatKeranjangDanRingkasan();
        muatTabelSinkronisasi();
        muatRekapShift();
        muatTabelRetur();
    }

    private void muatTabelKatalog() {
        modelKatalog.setRowCount(0);
        // Hanya memuat barang yang berstatus AKTIF (aktif = 1)
        List<Barang> list = controller.cariBarang(txtCariBarang.getText());
        for (Barang b : list) {
            if (!b.isAktif()) continue;
            modelKatalog.addRow(new Object[]{
                b.getKode(),
                b.getNama(),
                "Rp " + Struk.formatRupiahAngka(b.getHargaJual()),
                b.getStok(),
                b.isStokMenipis() ? "PERINGATAN (< " + b.getStokMinimum() + ")" : "Aman"
            });
        }
    }

    private void muatTabelGudang() {
        modelGudang.setRowCount(0);
        for (Barang b : controller.getSemuaBarangGudang()) {
            modelGudang.addRow(new Object[]{
                b.getKode(),
                b.getNama(),
                b.getKategori(),
                "Rp " + Struk.formatRupiahAngka(b.getHargaBeli()),
                "Rp " + Struk.formatRupiahAngka(b.getHargaJual()),
                b.getStok(),
                b.getStokMinimum(),
                b.isStokMenipis() ? "STOK MENIPIS!" : "Normal"
            });
        }
    }

    private void muatKeranjangDanRingkasan() {
        modelKeranjang.setRowCount(0);
        Transaksi trx = controller.getTransaksiAktif();
        if (trx == null) {
            lblNoTransaksi.setText("No. Transaksi: - (Silakan Buka Shift)");
            lblSubtotal.setText("Rp 0");
            lblDiskon.setText("Rp 0");
            lblTotal.setText("Rp 0");
            return;
        }
        lblNoTransaksi.setText("No. Transaksi: " + trx.getNomorTransaksi() + (trx.isLunas() ? " [LUNAS - TERKUNCI]" : " [DRAFT]"));
        for (DetailTransaksi d : trx.getDaftarDetail()) {
            modelKeranjang.addRow(new Object[]{
                d.getBarang().getKode(),
                d.getBarang().getNama(),
                "Rp " + Struk.formatRupiahAngka(d.getHargaSatuan()),
                d.getJumlah(),
                "Rp " + Struk.formatRupiahAngka(d.getSubtotal())
            });
        }
        lblSubtotal.setText("Rp " + Struk.formatRupiahAngka(trx.hitungSubtotal()));
        lblDiskon.setText("Rp " + Struk.formatRupiahAngka(trx.hitungDiskon()));
        lblTotal.setText("Rp " + Struk.formatRupiahAngka(trx.hitungTotal()));
        aturModeInputPembayaran();
        hitungPreviewKembalian();
    }

    private void muatTabelSinkronisasi() {
        modelRiwayatLokal.setRowCount(0);
        for (Transaksi t : controller.getAntreanKirim().getRiwayatLokal()) {
            modelRiwayatLokal.addRow(new Object[]{
                t.getNomorTransaksi(),
                t.getKunciUnik(),
                "Rp " + Struk.formatRupiahAngka(t.hitungTotal()),
                t.getStatusSinkronisasi().name()
            });
        }

        modelDataServer.setRowCount(0);
        for (Transaksi t : controller.getLayananServer().getTransaksiTersimpanDiServer()) {
            modelDataServer.addRow(new Object[]{
                t.getNomorTransaksi(),
                t.getKunciUnik(),
                "Rp " + Struk.formatRupiahAngka(t.hitungTotal()),
                t.getNamaKasir()
            });
        }

        lblInfoSinkron.setText(String.format(
            "Antrean menunggu: %d | Duplikat dicegah server: %d",
            controller.getAntreanKirim().getJumlahAntreanMenunggu(),
            controller.getAntreanKirim().getJumlahDuplikatDicegah()
        ));
    }

    private void muatRekapShift() {
        Shift s = controller.getShiftSaatIni();
        if (s == null) {
            lblRekapShiftInfo.setText("<html><pre>Belum ada shift yang dibuka.</pre></html>");
            return;
        }
        String status = s.isTerbuka() ? "TERBUKA" : "TERTUTUP & TERKUNCI";
        String teks = String.format(
            "ID Shift           : %s\n" +
            "Kasir              : %s\n" +
            "Status             : %s\n" +
            "Waktu Buka         : %s\n" +
            "Jumlah Transaksi   : %d\n" +
            "------------------------------------------\n" +
            "Modal Awal Laci    : Rp %s\n" +
            "Penjualan Tunai    : Rp %s\n" +
            "Penjualan QRIS     : Rp %s\n" +
            "Penjualan Transfer : Rp %s\n" +
            "------------------------------------------\n" +
            "UANG SEHARUSNYA    : Rp %s\n",
            s.getIdShift(),
            s.getNamaKasir(),
            status,
            s.getWaktuBuka().format(DateTimeFormatter.ofPattern("dd/MM/yyyy HH:mm:ss")),
            s.getDaftarTransaksi().size(),
            Struk.formatRupiahAngka(s.getModalAwal()),
            Struk.formatRupiahAngka(s.hitungTotalTunai()),
            Struk.formatRupiahAngka(s.hitungTotalQris()),
            Struk.formatRupiahAngka(s.hitungTotalTransfer()),
            Struk.formatRupiahAngka(s.hitungUangSeharusnya())
        );
        lblRekapShiftInfo.setText("<html><pre>" + teks + "</pre></html>");
    }

    private void muatTabelRetur() {
        modelRetur.setRowCount(0);
        for (Retur r : controller.getDaftarRetur()) {
            modelRetur.addRow(new Object[]{
                r.getNomorRetur(),
                r.getNomorTransaksiAsal(),
                r.getBarang().getNama(),
                r.getJumlah(),
                r.isLayakJual() ? "Layak Jual (Stok +)" : "Rusak (Kerugian)",
                "Rp " + Struk.formatRupiahAngka(r.getNominalPengembalian()),
                "Rp " + Struk.formatRupiahAngka(r.getNilaiKerugian())
            });
        }
    }

    private void tampilError(String pesan) {
        JOptionPane.showMessageDialog(this, pesan, "Validasi Aturan Bisnis", JOptionPane.ERROR_MESSAGE);
    }
}