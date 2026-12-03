/*
 * Click nbfs://nbhost/SystemFileSystem/Templates/Licenses/license-default.txt to change this license
 * Click nbfs://nbhost/SystemFileSystem/Templates/Classes/Class.java to edit this template
 */
package sinarmart;

import sinarmart.model.*;
import sinarmart.service.*;

import java.time.LocalDateTime;

public class SinarMartUnitTest {

    private static void assertEquals(Object expected, Object actual, String namaUji) {
        if (!expected.equals(actual)) {
            throw new AssertionError("GAGAL [" + namaUji + "] -> Expected: " + expected + ", Actual: " + actual);
        }
        System.out.println("[PASS] " + namaUji);
    }

    private static void assertTrue(boolean condition, String namaUji) {
        if (!condition) {
            throw new AssertionError("GAGAL [" + namaUji + "] -> Kondisi bernilai false");
        }
        System.out.println("[PASS] " + namaUji);
    }

    public static void main(String[] args) throws Exception {
        System.out.println("=== MENJALANKAN 8 UNIT TEST OTOMATIS TOKO SINAR MART ===\n");

        // TEST 1: Batas Diskon Tepat Rp100.000 (Tidak Diskon) vs > Rp100.000 (Diskon 5%)
        Barang gula = new Barang("T01", "Gula", "Sembako", "Kg", 15000, 20000, 50, 5, false);
        Transaksi trx100k = new Transaksi("TRX-20261205-0001", "Rina", "SHF-1", LocalDateTime.now());
        trx100k.tambahBarang(gula, 5); // Tepat 100.000
        assertEquals(100_000L, trx100k.hitungSubtotal(), "Test 1a: Subtotal tepat Rp100.000");
        assertEquals(0L, trx100k.hitungDiskon(), "Test 1b: Tepat Rp100.000 tidak mendapat diskon");

        // TEST 2: Perhitungan Bukti 1 (Subtotal 119.000, Diskon 5% = 5.950, Total = 113.050, Kembalian = 6.950)
        Barang beras = new Barang("BRG001", "Beras 5 kg", "Sembako", "Karung", 60000, 68000, 10, 2, false);
        Barang minyak = new Barang("BRG002", "Minyak 1 L", "Sembako", "Pouch", 15500, 18000, 10, 2, false);
        Barang teh = new Barang("BRG003", "Teh Botol", "Minuman", "Botol", 3800, 5000, 10, 2, false);

        Transaksi trxBukti1 = new Transaksi("TRX-20261205-0007", "Rina", "SHF-1", LocalDateTime.of(2026, 12, 5, 9, 41));
        trxBukti1.tambahBarang(beras, 1);
        trxBukti1.tambahBarang(minyak, 2);
        trxBukti1.tambahBarang(teh, 3);
        Struk struk = trxBukti1.prosesPembayaran(new PembayaranTunai(120_000));

        assertEquals(119_000L, trxBukti1.hitungSubtotal(), "Test 2a: Subtotal Bukti 1 = 119.000");
        assertEquals(5_950L, trxBukti1.hitungDiskon(), "Test 2b: Diskon 5% Bukti 1 = 5.950");
        assertEquals(113_050L, trxBukti1.hitungTotal(), "Test 2c: Total Bukti 1 = 113.050");
        assertEquals(6_950L, trxBukti1.hitungKembalian(), "Test 2d: Kembalian Bukti 1 = 6.950");
        assertEquals(9, beras.getStok(), "Test 2e: Stok Beras berkurang menjadi 9");
        assertTrue(struk.buatTeksStruk(false).contains("TRX-20261205-0007"), "Test 2f: Format struk memuat nomor transaksi");

        // TEST 3: Penolakan Stok Tidak Cukup (Aturan Bisnis 2)
        boolean ditolakStok = false;
        try {
            Transaksi trxStokKurang = new Transaksi("TRX-20261205-0008", "Rina", "SHF-1", LocalDateTime.now());
            trxStokKurang.tambahBarang(beras, 99);
        } catch (IllegalStateException e) {
            ditolakStok = true;
        }
        assertTrue(ditolakStok, "Test 3: Penolakan otomatis saat stok tidak mencukupi (Aturan 2)");

        // TEST 4: Penolakan Pembayaran Tunai Kurang (Aturan Bisnis 4)
        boolean ditolakTunaiKurang = false;
        try {
            Transaksi trxKurangBayar = new Transaksi("TRX-20261205-0009", "Rina", "SHF-1", LocalDateTime.now());
            trxKurangBayar.tambahBarang(teh, 2); // Total 10.000
            trxKurangBayar.prosesPembayaran(new PembayaranTunai(5_000));
        } catch (IllegalArgumentException e) {
            ditolakTunaiKurang = true;
        }
        assertTrue(ditolakTunaiKurang, "Test 4: Penolakan pembayaran tunai kurang dari total (Aturan 4)");

        // TEST 5: Transaksi Lunas Tidak Boleh Diubah/Dihapus (Aturan Bisnis 6)
        boolean ditolakUbahLunas = false;
        try {
            trxBukti1.tambahBarang(teh, 1);
        } catch (IllegalStateException e) {
            ditolakUbahLunas = true;
        }
        assertTrue(ditolakUbahLunas, "Test 5: Transaksi sudah lunas terkunci dari perubahan (Aturan 6)");

        // TEST 6: Penolakan Shift Ganda oleh Kasir Sama (Aturan Bisnis 9)
        PosController pos = new PosController();
        pos.bukaShift("Rina", 200_000);
        boolean ditolakShiftGanda = false;
        try {
            pos.bukaShift("Rina", 150_000);
        } catch (IllegalStateException e) {
            ditolakShiftGanda = true;
        }
        assertTrue(ditolakShiftGanda, "Test 6: Satu kasir ditolak membuka shift kedua saat shift pertama aktif (Aturan 9)");

        // TEST 7: Sinkronisasi Offline-to-Online & Kirim Ulang Aman Anti-Duplikat (Tugas 4 & Bukti 1-2)
        LayananServer server = new LayananServer();
        AntreanKirim antrean = new AntreanKirim(new PenyimpananLokal("data"));

        server.setOnline(false); // Putus koneksi
        antrean.tambahkanDanSinkronkan(trxBukti1, server);
        assertEquals(0, server.getJumlahTransaksiServer(), "Test 7a: Saat offline server menerima 0 transaksi");
        assertEquals(1, antrean.getJumlahAntreanMenunggu(), "Test 7b: Antrean lokal menahan 1 transaksi");

        server.setOnline(true);
        server.aktifkanSimulasiResponsHilangSekali(); // Paket masuk server tapi ACK hilang
        antrean.prosesAntrean(server);
        assertEquals(1, server.getJumlahTransaksiServer(), "Test 7c: Server mencatat 1 transaksi");
        assertEquals(1, antrean.getJumlahAntreanMenunggu(), "Test 7d: Karena ACK hilang, lokal masih mengantre 1");

        // Kirim ulang (retry) dengan kunciUnik yang sama
        antrean.prosesAntrean(server);
        assertEquals(1, server.getJumlahTransaksiServer(), "Test 7e: Kirim ulang TIDAK menciptakan transaksi ganda di server");
        assertEquals(0, antrean.getJumlahAntreanMenunggu(), "Test 7f: Antrean lokal bersih setelah terkirim");

        // TEST 8: Validasi Retur Maksimal 2 Hari (Aturan Bisnis 7 & Bukti 4)
        Retur returSah = new Retur("RTR-01", trxBukti1, teh, 1, false, true, LocalDateTime.of(2026, 12, 6, 10, 0));
        assertEquals(3_800L, returSah.getNilaiKerugian(), "Test 8a: Barang retur bocor tidak menambah stok & dicatat kerugian");

        boolean ditolakReturKadaluarsa = false;
        try {
            new Retur("RTR-02", trxBukti1, teh, 1, false, true, LocalDateTime.of(2026, 12, 10, 10, 0));
        } catch (IllegalArgumentException e) {
            ditolakReturKadaluarsa = true;
        }
        assertTrue(ditolakReturKadaluarsa, "Test 8b: Retur lewat 2 hari ditolak otomatis (Aturan 7)");

        System.out.println("\n=== SEMUA 8 UNIT TEST LULUS 100% ===");
    }
}