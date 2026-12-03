/*
 * Click nbfs://nbhost/SystemFileSystem/Templates/Licenses/license-default.txt to change this license
 * Click nbfs://nbhost/SystemFileSystem/Templates/Classes/Class.java to edit this template
 */
package sinarmart.model;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.text.DecimalFormat;
import java.text.DecimalFormatSymbols;
import java.time.format.DateTimeFormatter;
import java.util.Locale;

public class Struk {
    private final Transaksi transaksi;
    private int jumlahCetak;

    public Struk(Transaksi transaksi) {
        if (transaksi == null || !transaksi.isLunas()) {
            throw new IllegalStateException("Struk hanya dapat dibuat dari transaksi yang sudah lunas.");
        }
        this.transaksi = transaksi;
        this.jumlahCetak = 0;
    }

    public static String formatRupiahAngka(long nominal) {
        DecimalFormatSymbols symbols = new DecimalFormatSymbols(Locale.forLanguageTag("id-ID"));
        symbols.setGroupingSeparator('.');
        DecimalFormat df = new DecimalFormat("#,##0", symbols);
        return df.format(nominal);
    }

    public String buatTeksStruk(boolean isSalinan) {
        StringBuilder sb = new StringBuilder();
        DateTimeFormatter fmt = DateTimeFormatter.ofPattern("dd/MM/yyyy HH:mm");

        sb.append("        TOKO SINAR MART\n");
        sb.append("   Jl. Mawar No. 12, Kota Contoh\n");
        if (isSalinan) {
            sb.append("       [SALINAN CETAK ULANG]\n");
        }
        sb.append("----------------------------------\n");
        sb.append(String.format("No   : %s\n", transaksi.getNomorTransaksi()));
        sb.append(String.format("Tgl  : %s\n", transaksi.getWaktuTransaksi().format(fmt)));
        sb.append(String.format("Kasir: %s\n", transaksi.getNamaKasir()));
        sb.append("----------------------------------\n");

        for (DetailTransaksi d : transaksi.getDaftarDetail()) {
            String nama = d.getBarang().getNama();
            if (nama.length() > 14) {
                nama = nama.substring(0, 14);
            }
            String hargaSat = formatRupiahAngka(d.getHargaSatuan());
            String subItem = formatRupiahAngka(d.getSubtotal());
            sb.append(String.format("%-14s %2d x %6s %7s\n", nama, d.getJumlah(), hargaSat, subItem));
        }

        sb.append("----------------------------------\n");
        sb.append(String.format("%-20s %13s\n", "Subtotal", formatRupiahAngka(transaksi.hitungSubtotal())));

        long diskon = transaksi.hitungDiskon();
        if (diskon > 0) {
            sb.append(String.format("%-20s %13s\n", "Diskon 5%", "-" + formatRupiahAngka(diskon)));
        }

        sb.append(String.format("%-20s %13s\n", "TOTAL", formatRupiahAngka(transaksi.hitungTotal())));

        Pembayaran p = transaksi.getPembayaran();
        sb.append(String.format("%-20s %13s\n", p.getMetode(), formatRupiahAngka(p.getNominalBayar())));
        if (p instanceof PembayaranTunai) {
            sb.append(String.format("%-20s %13s\n", "Kembali", formatRupiahAngka(transaksi.hitungKembalian())));
        }
        sb.append("----------------------------------\n");
        sb.append("  Terima kasih, selamat belanja\n");

        return sb.toString();
    }

    /**
     * Mencetak/menyimpan file struk satu kali saat transaksi selesai.
     * Pemanggilan berulang tidak akan menimpa atau mencetak ganda secara otomatis.
     */
    public Path cetakDanSimpanSekali(String folderStruk) throws IOException {
        Path dir = Paths.get(folderStruk);
        Files.createDirectories(dir);
        Path fileStruk = dir.resolve(transaksi.getNomorTransaksi() + ".txt");

        if (jumlahCetak == 0) {
            Files.write(fileStruk, buatTeksStruk(false).getBytes(StandardCharsets.UTF_8));
            jumlahCetak = 1;
        }
        return fileStruk;
    }

    public int getJumlahCetak() { return jumlahCetak; }
}
