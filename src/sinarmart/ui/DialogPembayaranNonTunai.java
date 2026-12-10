/*
 * Click nbfs://nbhost/SystemFileSystem/Templates/Licenses/license-default.txt to change this license
 * Click nbfs://nbhost/SystemFileSystem/Templates/Classes/Class.java to edit this template
 */
package sinarmart.ui;

import javax.swing.*;
import java.awt.*;
import java.text.DecimalFormat;
import java.text.DecimalFormatSymbols;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.Locale;
import java.util.Random;

public class DialogPembayaranNonTunai extends JDialog {
    private final String nomorTransaksi;
    private final long nominalTagihan;
    private final String metodeDipilih;

    private boolean lunas = false;
    private String nomorReferensi = "";

    private final JLabel lblStatus;
    private final JTextField txtNoReferensi;

    public DialogPembayaranNonTunai(Frame parent, String nomorTransaksi, String metode, long nominalTagihan) {
        super(parent, "Pembayaran Non-Tunai (" + metode.toUpperCase() + ")", true);
        this.nomorTransaksi = nomorTransaksi;
        this.nominalTagihan = nominalTagihan;
        this.metodeDipilih = metode.toUpperCase().contains("TRANSFER") ? "Transfer" : "QRIS";

        setSize(430, 540);
        setLocationRelativeTo(parent);
        setResizable(false);

        JPanel root = new JPanel(new BorderLayout(10, 10));
        root.setBorder(BorderFactory.createEmptyBorder(16, 18, 16, 18));

        // Header Nominal & Status
        JPanel header = new JPanel(new GridLayout(3, 1, 2, 4));
        JLabel lblJudul = new JLabel("TAGIHAN " + metodeDipilih.toUpperCase() + " - TOKO SINAR MART", SwingConstants.CENTER);
        lblJudul.setFont(new Font("SansSerif", Font.BOLD, 14));

        JLabel lblNominal = new JLabel("Rp " + formatRupiah(nominalTagihan), SwingConstants.CENTER);
        lblNominal.setFont(new Font("SansSerif", Font.BOLD, 24));
        lblNominal.setForeground(new Color(0, 102, 204));

        lblStatus = new JLabel("STATUS: MENUNGGU PEMBAYARAN PELANGGAN", SwingConstants.CENTER);
        lblStatus.setOpaque(true);
        lblStatus.setBackground(new Color(255, 243, 205));
        lblStatus.setForeground(new Color(133, 100, 4));
        lblStatus.setFont(new Font("SansSerif", Font.BOLD, 12));
        lblStatus.setBorder(BorderFactory.createEmptyBorder(5, 8, 5, 8));

        header.add(lblJudul);
        header.add(lblNominal);
        header.add(lblStatus);
        root.add(header, BorderLayout.NORTH);

        // Tengah: Visual QRIS atau Info Transfer Bank + Input Nomor Referensi
        JPanel center = new JPanel(new BorderLayout(8, 8));
        if ("QRIS".equals(metodeDipilih)) {
            center.add(new PanelQrVisual(nomorTransaksi, nominalTagihan), BorderLayout.CENTER);
        } else {
            JTextArea infoTf = new JTextArea(
                    "\n  INSTRUKSI TRANSFER BANK\n" +
                    "  -----------------------------------------\n" +
                    "  Bank Tujuan   : BCA / Mandiri\n" +
                    "  No. Rekening  : 8820-1192-4401\n" +
                    "  Atas Nama     : TOKO SINAR MART\n" +
                    "  Nominal Exact : Rp " + formatRupiah(nominalTagihan) + "\n" +
                    "  Berita Trx    : " + nomorTransaksi + "\n" +
                    "  -----------------------------------------\n" +
                    "  Minta pelanggan menunjukkan bukti transfer\n" +
                    "  sebelum menekan tombol Konfirmasi Lunas."
            );
            infoTf.setEditable(false);
            infoTf.setFont(new Font("Monospaced", Font.PLAIN, 12));
            infoTf.setBorder(BorderFactory.createLineBorder(Color.LIGHT_GRAY));
            center.add(infoTf, BorderLayout.CENTER);
        }

        // Input Nomor Referensi Bukti Bayar
        JPanel panelRef = new JPanel(new BorderLayout(6, 4));
        panelRef.setBorder(BorderFactory.createTitledBorder("Nomor Referensi Bukti Bayar Non-Tunai"));
        String prefix = "QRIS".equals(metodeDipilih) ? "QRIS-" : "TRF-";
        String autoRef = prefix + LocalDateTime.now().format(DateTimeFormatter.ofPattern("yyyyMMddHHmmss"));
        txtNoReferensi = new JTextField(autoRef);
        txtNoReferensi.setFont(new Font("Monospaced", Font.BOLD, 13));
        panelRef.add(new JLabel("No. Ref / Approval Code:"), BorderLayout.WEST);
        panelRef.add(txtNoReferensi, BorderLayout.CENTER);
        center.add(panelRef, BorderLayout.SOUTH);

        root.add(center, BorderLayout.CENTER);

        // Tombol Konfirmasi Lunas & Batal
        JPanel footer = new JPanel(new GridLayout(1, 2, 10, 0));
        JButton btnBatal = new JButton("Batal");
        JButton btnLunas = new JButton("Konfirmasi Lunas & Cetak Struk");
        btnLunas.setBackground(new Color(25, 135, 84));
        btnLunas.setForeground(Color.WHITE);
        btnLunas.setFont(new Font("SansSerif", Font.BOLD, 12));

        btnBatal.addActionListener(e -> {
            this.lunas = false;
            dispose();
        });

        btnLunas.addActionListener(e -> {
            String ref = txtNoReferensi.getText().trim();
            if (ref.isEmpty()) {
                JOptionPane.showMessageDialog(this, "Nomor referensi bukti bayar wajib diisi!", "Validasi", JOptionPane.WARNING_MESSAGE);
                return;
            }
            this.nomorReferensi = ref;
            this.lunas = true;
            lblStatus.setText("STATUS: LUNAS (" + ref + ")");
            lblStatus.setBackground(new Color(209, 231, 221));
            lblStatus.setForeground(new Color(15, 81, 50));
            dispose();
        });

        footer.add(btnBatal);
        footer.add(btnLunas);
        root.add(footer, BorderLayout.SOUTH);

        setContentPane(root);
    }

    public boolean isLunas() { return lunas; }
    public String getNomorReferensi() { return nomorReferensi; }
    public String getMetodeDipilih() { return metodeDipilih; }

    private static String formatRupiah(long nilai) {
        DecimalFormatSymbols sym = new DecimalFormatSymbols(new Locale("id", "ID"));
        sym.setGroupingSeparator('.');
        return new DecimalFormat("#,###", sym).format(nilai);
    }

    // Komponen gambar matriks QR Code otomatis berdasarkan No Transaksi + Nominal
    private static class PanelQrVisual extends JPanel {
        private final boolean[][] matrix = new boolean[25][25];
        private final String caption;

        PanelQrVisual(String noTrx, long nominal) {
            this.caption = "NMID: ID1020260088991 | " + noTrx;
            setBackground(Color.WHITE);
            setBorder(BorderFactory.createLineBorder(Color.LIGHT_GRAY));

            long seed = (noTrx + ":" + nominal).hashCode();
            Random rnd = new Random(seed);
            for (int r = 0; r < 25; r++) {
                for (int c = 0; c < 25; c++) {
                    matrix[r][c] = rnd.nextBoolean();
                }
            }
            // Pola finder 3 sudut khas QR Code
            isiFinder(0, 0);
            isiFinder(0, 18);
            isiFinder(18, 0);
        }

        private void isiFinder(int startR, int startC) {
            for (int r = 0; r < 7; r++) {
                for (int c = 0; c < 7; c++) {
                    boolean border = (r == 0 || r == 6 || c == 0 || c == 6);
                    boolean core = (r >= 2 && r <= 4 && c >= 2 && c <= 4);
                    matrix[startR + r][startC + c] = border || core;
                }
            }
        }

        @Override
        protected void paintComponent(Graphics g) {
            super.paintComponent(g);
            Graphics2D g2 = (Graphics2D) g;
            int cellSize = 8;
            int qrSize = 25 * cellSize;
            int startX = (getWidth() - qrSize) / 2;
            int startY = 18;

            g2.setColor(Color.BLACK);
            for (int r = 0; r < 25; r++) {
                for (int c = 0; c < 25; c++) {
                    if (matrix[r][c]) {
                        g2.fillRect(startX + c * cellSize, startY + r * cellSize, cellSize, cellSize);
                    }
                }
            }

            // Badge QRIS di tengah QR
            int badgeW = 46, badgeH = 20;
            int bx = startX + (qrSize - badgeW) / 2;
            int by = startY + (qrSize - badgeH) / 2;
            g2.setColor(Color.WHITE);
            g2.fillRect(bx, by, badgeW, badgeH);
            g2.setColor(Color.BLACK);
            g2.drawRect(bx, by, badgeW, badgeH);
            g2.setFont(new Font("SansSerif", Font.BOLD, 11));
            g2.drawString("QRIS", bx + 9, by + 14);

            g2.setFont(new Font("Monospaced", Font.PLAIN, 11));
            FontMetrics fm = g2.getFontMetrics();
            int tx = (getWidth() - fm.stringWidth(caption)) / 2;
            g2.drawString(caption, Math.max(8, tx), startY + qrSize + 22);
        }
    }
}
