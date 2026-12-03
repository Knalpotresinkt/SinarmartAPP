/*
 * Click nbfs://nbhost/SystemFileSystem/Templates/Licenses/license-default.txt to change this license
 * Click nbfs://nbhost/SystemFileSystem/Templates/Classes/Class.java to edit this template
 */
package sinarmart.model;

import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.UUID;

public class Transaksi {
    public enum StatusSinkronisasi {
        BELUM_LUNAS,
        MENUNGGU_KIRIM,
        TERKIRIM
    }

    private final String kunciUnik; // Idempotency key dibuat 1x saat objek transaksi dibuat
    private final String nomorTransaksi;
    private final LocalDateTime waktuTransaksi;
    private final String namaKasir;
    private final String idShift;
    private final List<DetailTransaksi> daftarDetail;

    private Pembayaran pembayaran;
    private long diskonManualPemilik;
    private boolean lunas;
    private StatusSinkronisasi statusSinkronisasi;

    public Transaksi(String nomorTransaksi, String namaKasir, String idShift, LocalDateTime waktuTransaksi) {
        this.kunciUnik = UUID.randomUUID().toString();
        this.nomorTransaksi = nomorTransaksi;
        this.namaKasir = namaKasir;
        this.idShift = idShift;
        this.waktuTransaksi = (waktuTransaksi != null) ? waktuTransaksi : LocalDateTime.now();
        this.daftarDetail = new ArrayList<>();
        this.diskonManualPemilik = 0L;
        this.lunas = false;
        this.statusSinkronisasi = StatusSinkronisasi.BELUM_LUNAS;
    }

    public static String buatNomorOtomatis(LocalDateTime waktu, int nomorUrut) {
        // Aturan Bisnis 5: Format TRX-yyyymmdd-nnnn
        String tanggal = waktu.format(DateTimeFormatter.ofPattern("yyyyMMdd"));
        return String.format("TRX-%s-%04d", tanggal, nomorUrut);
    }

    private void pastikanBelumLunas() {
        // Aturan Bisnis 6: Transaksi yang sudah lunas tidak boleh diubah atau dihapus
        if (lunas) {
            throw new IllegalStateException(
                "Aturan 6 Ditolak: Transaksi " + nomorTransaksi +
                " sudah LUNAS dan tidak boleh diubah atau dihapus. Gunakan prosedur Retur."
            );
        }
    }

    public void tambahBarang(Barang barang, int jumlah) {
        pastikanBelumLunas();
        if (barang == null || !barang.isAktif()) {
            throw new IllegalArgumentException("Barang tidak tersedia atau nonaktif.");
        }
        if (jumlah <= 0) {
            throw new IllegalArgumentException("Jumlah barang harus minimal 1.");
        }

        for (DetailTransaksi detail : daftarDetail) {
            if (detail.getBarang().getKode().equals(barang.getKode())) {
                int totalBaru = detail.getJumlah() + jumlah;
                if (!barang.cekStokCukup(totalBaru)) {
                    throw new IllegalStateException(
                        "Aturan 2 Ditolak: Stok '" + barang.getNama() + "' hanya tersisa " + barang.getStok() + "."
                    );
                }
                detail.setJumlah(totalBaru);
                return;
            }
        }

        if (!barang.cekStokCukup(jumlah)) {
            throw new IllegalStateException(
                "Aturan 2 Ditolak: Stok '" + barang.getNama() + "' hanya tersisa " + barang.getStok() + "."
            );
        }
        daftarDetail.add(new DetailTransaksi(barang, jumlah));
    }

    public void ubahJumlahBarang(String kodeBarang, int jumlahBaru) {
        pastikanBelumLunas();
        if (jumlahBaru <= 0) {
            hapusBarang(kodeBarang);
            return;
        }
        for (DetailTransaksi detail : daftarDetail) {
            if (detail.getBarang().getKode().equalsIgnoreCase(kodeBarang)) {
                if (!detail.getBarang().cekStokCukup(jumlahBaru)) {
                    throw new IllegalStateException(
                        "Aturan 2 Ditolak: Stok '" + detail.getBarang().getNama() +
                        "' tidak cukup (tersedia: " + detail.getBarang().getStok() + ")."
                    );
                }
                detail.setJumlah(jumlahBaru);
                return;
            }
        }
        throw new IllegalArgumentException("Barang tidak ditemukan di keranjang.");
    }

    public void hapusBarang(String kodeBarang) {
        pastikanBelumLunas();
        boolean removed = daftarDetail.removeIf(d -> d.getBarang().getKode().equalsIgnoreCase(kodeBarang));
        if (!removed) {
            throw new IllegalArgumentException("Barang tidak ditemukan di keranjang.");
        }
    }

    public void setDiskonManualPemilik(long diskonManual, boolean disetujuiPemilik) {
        pastikanBelumLunas();
        if (diskonManual > 0 && !disetujuiPemilik) {
            throw new IllegalArgumentException("Aturan 3 Ditolak: Diskon tambahan hanya boleh diberikan oleh pemilik.");
        }
        this.diskonManualPemilik = diskonManual;
    }

    public long hitungSubtotal() {
        long subtotal = 0L;
        for (DetailTransaksi detail : daftarDetail) {
            subtotal += detail.getSubtotal();
        }
        return subtotal;
    }

    public long hitungDiskon() {
        // Aturan Bisnis 3 & Tugas 2: Diskon 5% HANYA bila subtotal > Rp100.000 (tepat Rp100.000 tidak diskon)
        long subtotal = hitungSubtotal();
        long diskonOtomatis = (subtotal > 100_000L) ? Math.round(subtotal * 0.05) : 0L;
        return diskonOtomatis + diskonManualPemilik;
    }

    public long hitungTotal() {
        long total = hitungSubtotal() - hitungDiskon();
        return Math.max(total, 0L);
    }

    public long hitungKembalian() {
        if (pembayaran == null) return 0L;
        return pembayaran.hitungKembalian(hitungTotal());
    }

    public Struk prosesPembayaran(Pembayaran pembayaran) {
        pastikanBelumLunas();
        if (daftarDetail.isEmpty()) {
            throw new IllegalStateException("Keranjang belanja masih kosong.");
        }
        if (pembayaran == null) {
            throw new IllegalArgumentException("Metode pembayaran belum dipilih.");
        }

        // Validasi ulang seluruh stok sebelum mengurangi
        for (DetailTransaksi detail : daftarDetail) {
            if (!detail.getBarang().cekStokCukup(detail.getJumlah())) {
                throw new IllegalStateException(
                    "Aturan 2 Ditolak: Stok '" + detail.getBarang().getNama() + "' tidak mencukupi."
                );
            }
        }

        long totalTagihan = hitungTotal();
        pembayaran.validasi(totalTagihan);

        // Kurangi stok setiap barang
        for (DetailTransaksi detail : daftarDetail) {
            detail.getBarang().kurangiStok(detail.getJumlah());
        }

        this.pembayaran = pembayaran;
        this.lunas = true;
        this.statusSinkronisasi = StatusSinkronisasi.MENUNGGU_KIRIM;

        return new Struk(this);
    }

    public String getKunciUnik() { return kunciUnik; }
    public String getNomorTransaksi() { return nomorTransaksi; }
    public LocalDateTime getWaktuTransaksi() { return waktuTransaksi; }
    public String getNamaKasir() { return namaKasir; }
    public String getIdShift() { return idShift; }
    public List<DetailTransaksi> getDaftarDetail() { return Collections.unmodifiableList(daftarDetail); }
    public Pembayaran getPembayaran() { return pembayaran; }
    public boolean isLunas() { return lunas; }
    public StatusSinkronisasi getStatusSinkronisasi() { return statusSinkronisasi; }
    public void setStatusSinkronisasi(StatusSinkronisasi statusSinkronisasi) {
        this.statusSinkronisasi = statusSinkronisasi;
    }
}
