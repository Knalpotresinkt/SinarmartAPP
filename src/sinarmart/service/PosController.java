/*
 * Click nbfs://nbhost/SystemFileSystem/Templates/Licenses/license-default.txt to change this license
 * Click nbfs://nbhost/SystemFileSystem/Templates/Classes/Class.java to edit this template
 */
package sinarmart.service;

import sinarmart.model.Barang;
import sinarmart.model.Pembayaran;
import sinarmart.model.Retur;
import sinarmart.model.Shift;
import sinarmart.model.Struk;
import sinarmart.model.Transaksi;

import java.io.IOException;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.Collections;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

public class PosController {
    private final Map<String, Barang> katalogBarang;
    private final Map<String, Shift> shiftAktifPerKasir;
    private final List<Shift> riwayatShift;
    private final List<Retur> daftarRetur;
    private final LayananServer layananServer;
    private final AntreanKirim antreanKirim;

    private Shift shiftSaatIni;
    private Transaksi transaksiAktif;
    private int counterTransaksiHarian;
    private int counterRetur;

    public PosController() {
        this.katalogBarang = new LinkedHashMap<>();
        this.shiftAktifPerKasir = new HashMap<>();
        this.riwayatShift = new ArrayList<>();
        this.daftarRetur = new ArrayList<>();
        this.layananServer = new LayananServer();
        this.antreanKirim = new AntreanKirim(new PenyimpananLokal("data"));
        this.counterTransaksiHarian = 0;
        this.counterRetur = 0;

        muatDataAwalSinarMart();
    }

    private void muatDataAwalSinarMart() {
        tambahBarangBaru(new Barang("BRG001", "Beras 5 kg", "Sembako", "Karung", 60000, 68000, 25, 5, false));
        tambahBarangBaru(new Barang("BRG002", "Minyak 1 L", "Sembako", "Pouch", 15500, 18000, 40, 10, false));
        tambahBarangBaru(new Barang("BRG003", "Teh Botol", "Minuman", "Botol", 3800, 5000, 60, 12, false));
        tambahBarangBaru(new Barang("BRG004", "Air Mineral 600ml", "Minuman", "Botol", 2500, 3500, 8, 15, false));
        tambahBarangBaru(new Barang("BRG005", "Gula Pasir 1 kg", "Sembako", "Bungkus", 14500, 17500, 30, 8, false));
        tambahBarangBaru(new Barang("BRG006", "Mie Instan Goreng", "Makanan Ringan", "Bungkus", 2600, 3200, 100, 20, false));
        tambahBarangBaru(new Barang("BRG007", "Sabun Mandi Cair", "Perlengkapan Mandi", "Pouch", 18000, 22500, 4, 6, false));
        tambahBarangBaru(new Barang("BRG008", "Kopi Kapal Api 165g", "Minuman", "Bungkus", 12000, 15000, 20, 5, false));

        layananServer.sinkronkanKatalogAwalKeServer(new ArrayList<>(katalogBarang.values()));
    }

    public void tambahBarangBaru(Barang barang) {
        if (katalogBarang.containsKey(barang.getKode())) {
            throw new IllegalArgumentException("Kode barang " + barang.getKode() + " sudah terdaftar.");
        }
        katalogBarang.put(barang.getKode(), barang);
    }

    public Shift bukaShift(String namaKasir, long modalAwal) {
        String keyKasir = namaKasir == null ? "" : namaKasir.trim().toLowerCase();
        if (keyKasir.isEmpty()) {
            throw new IllegalArgumentException("Nama kasir wajib diisi.");
        }
        if (shiftAktifPerKasir.containsKey(keyKasir) && shiftAktifPerKasir.get(keyKasir).isTerbuka()) {
            throw new IllegalStateException(
                "Aturan 9 Ditolak: Kasir '" + namaKasir.trim() +
                "' masih memiliki shift terbuka (" + shiftAktifPerKasir.get(keyKasir).getIdShift() + ")."
            );
        }
        Shift baru = new Shift(namaKasir.trim(), modalAwal);
        shiftAktifPerKasir.put(keyKasir, baru);
        riwayatShift.add(baru);
        this.shiftSaatIni = baru;
        layananServer.simpanBukaShiftKeServer(baru);
        mulaiTransaksiBaru();
        return baru;
    }

    public Transaksi mulaiTransaksiBaru() {
        if (shiftSaatIni == null || !shiftSaatIni.isTerbuka()) {
            throw new IllegalStateException("Silakan buka shift kasir terlebih dahulu sebelum membuat transaksi.");
        }
        counterTransaksiHarian++;
        String nomor = Transaksi.buatNomorOtomatis(LocalDateTime.now(), counterTransaksiHarian);
        this.transaksiAktif = new Transaksi(nomor, shiftSaatIni.getNamaKasir(), shiftSaatIni.getIdShift(), LocalDateTime.now());
        return this.transaksiAktif;
    }

    public Struk selesaikanTransaksiAktif(Pembayaran pembayaran) throws IOException {
        if (shiftSaatIni == null || !shiftSaatIni.isTerbuka()) {
            throw new IllegalStateException("Tidak ada shift terbuka.");
        }
        if (transaksiAktif == null) {
            throw new IllegalStateException("Tidak ada transaksi aktif.");
        }

        Struk struk = transaksiAktif.prosesPembayaran(pembayaran);
        struk.cetakDanSimpanSekali("struk");
        shiftSaatIni.catatTransaksi(transaksiAktif);
        antreanKirim.tambahkanDanSinkronkan(transaksiAktif, layananServer);

        return struk;
    }

    public void tutupShiftSaatIni(long uangFisikLaci, String catatan) {
        if (shiftSaatIni == null || !shiftSaatIni.isTerbuka()) {
            throw new IllegalStateException("Tidak ada shift aktif yang terbuka.");
        }
        shiftSaatIni.tutupShift(uangFisikLaci, catatan);
        layananServer.simpanTutupShiftKeServer(shiftSaatIni);
        shiftAktifPerKasir.remove(shiftSaatIni.getNamaKasir().toLowerCase());
        this.transaksiAktif = null;
    }

    public Retur prosesRetur(String nomorTransaksi, String kodeBarang, int jumlah,
                             boolean layakJual, boolean disetujuiPemilik) {
        Transaksi target = cariTransaksiByNomor(nomorTransaksi);
        if (target == null) {
            throw new IllegalArgumentException("Nomor transaksi '" + nomorTransaksi + "' tidak ditemukan.");
        }
        Barang barang = katalogBarang.get(kodeBarang.toUpperCase());
        if (barang == null) {
            throw new IllegalArgumentException("Kode barang tidak ditemukan.");
        }
        counterRetur++;
        String noRetur = String.format("RTR-%s-%04d", LocalDate.now().toString().replace("-", ""), counterRetur);
        Retur retur = new Retur(noRetur, target, barang, jumlah, layakJual, disetujuiPemilik, LocalDateTime.now());
        daftarRetur.add(retur);
        layananServer.simpanReturKeServer(retur);
        return retur;
    }

    public Transaksi cariTransaksiByNomor(String nomor) {
        if (nomor == null) return null;
        for (Transaksi t : antreanKirim.getRiwayatLokal()) {
            if (t.getNomorTransaksi().equalsIgnoreCase(nomor.trim())) {
                return t;
            }
        }
        return null;
    }

    public List<Barang> cariBarang(String kataKunci) {
        List<Barang> hasil = new ArrayList<>();
        String q = (kataKunci == null) ? "" : kataKunci.trim().toLowerCase();
        for (Barang b : katalogBarang.values()) {
            if (b.isAktif() && (q.isEmpty()
                    || b.getKode().toLowerCase().contains(q)
                    || b.getNama().toLowerCase().contains(q)
                    || b.getKategori().toLowerCase().contains(q))) {
                hasil.add(b);
            }
        }
        return hasil;
    }

    public Barang getBarangByKode(String kode) {
        return katalogBarang.get(kode.toUpperCase());
    }

    public Shift getShiftSaatIni() { return shiftSaatIni; }
    public Transaksi getTransaksiAktif() { return transaksiAktif; }
    public LayananServer getLayananServer() { return layananServer; }
    public AntreanKirim getAntreanKirim() { return antreanKirim; }
    public List<Retur> getDaftarRetur() { return Collections.unmodifiableList(daftarRetur); }
}
