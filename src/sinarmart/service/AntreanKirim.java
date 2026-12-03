/*
 * Click nbfs://nbhost/SystemFileSystem/Templates/Licenses/license-default.txt to change this license
 * Click nbfs://nbhost/SystemFileSystem/Templates/Classes/Class.java to edit this template
 */
package sinarmart.service;

import sinarmart.model.Transaksi;

import java.util.ArrayList;
import java.util.Collections;
import java.util.Iterator;
import java.util.List;

public class AntreanKirim {
    private final List<Transaksi> antreanMenunggu;
    private final List<Transaksi> riwayatLokal;
    private final PenyimpananLokal penyimpananLokal;
    private int jumlahDuplikatDicegah;

    public AntreanKirim(PenyimpananLokal penyimpananLokal) {
        this.antreanMenunggu = new ArrayList<>();
        this.riwayatLokal = new ArrayList<>();
        this.penyimpananLokal = penyimpananLokal;
        this.jumlahDuplikatDicegah = 0;
    }

    public void tambahkanDanSinkronkan(Transaksi transaksi, LayananServer server) {
        if (transaksi == null || !transaksi.isLunas()) {
            throw new IllegalArgumentException("Transaksi belum lunas tidak dapat diantrekan.");
        }
        transaksi.setStatusSinkronisasi(Transaksi.StatusSinkronisasi.MENUNGGU_KIRIM);
        riwayatLokal.add(transaksi);
        antreanMenunggu.add(transaksi);
        simpanKeBerkasLokal(server);

        if (server != null && server.isOnline()) {
            prosesAntrean(server);
        }
    }

    /**
     * Mengirim semua transaksi berstatus MENUNGGU_KIRIM ke LayananServer.
     * Aman dipanggil berkali-kali karena menggunakan kunciUnik yang sama.
     */
    public String prosesAntrean(LayananServer server) {
        if (server == null || !server.isOnline()) {
            return "Offline: " + antreanMenunggu.size() + " transaksi tersimpan di antrean lokal.";
        }
        if (antreanMenunggu.isEmpty()) {
            return "Online: Semua transaksi lokal sudah tersinkronisasi.";
        }

        int terkirimBaru = 0;
        int duplikatDiabaikan = 0;
        int gagalSementara = 0;

        Iterator<Transaksi> it = antreanMenunggu.iterator();
        while (it.hasNext()) {
            Transaksi trx = it.next();
            try {
                LayananServer.HasilPenerimaan hasil = server.terimaTransaksi(trx);
                trx.setStatusSinkronisasi(Transaksi.StatusSinkronisasi.TERKIRIM);
                it.remove();
                if (hasil == LayananServer.HasilPenerimaan.DUPLIKAT_DIABAIKAN) {
                    duplikatDiabaikan++;
                    jumlahDuplikatDicegah++;
                } else {
                    terkirimBaru++;
                }
            } catch (RuntimeException ex) {
                // Jika koneksi putus di tengah jalan atau respons hilang, biarkan tetap di antrean
                // untuk dikirim ulang dengan kunciUnik yang sama
                gagalSementara++;
            }
        }

        simpanKeBerkasLokal(server);
        return String.format(
            "Sinkronisasi selesai -> Baru masuk server: %d | Duplikat dicegah: %d | Menunggu retry: %d",
            terkirimBaru, duplikatDiabaikan, gagalSementara
        );
    }

    private void simpanKeBerkasLokal(LayananServer server) {
        if (penyimpananLokal != null) {
            penyimpananLokal.simpanDaftarTransaksiJson("transaksi_lokal.json", riwayatLokal);
            penyimpananLokal.simpanDaftarTransaksiJson("antrean_kirim.json", antreanMenunggu);
            if (server != null) {
                penyimpananLokal.simpanDaftarTransaksiJson("server_transaksi.json", server.getTransaksiTersimpanDiServer());
            }
        }
    }

    public List<Transaksi> getRiwayatLokal() {
        return Collections.unmodifiableList(riwayatLokal);
    }

    public int getJumlahAntreanMenunggu() {
        return antreanMenunggu.size();
    }

    public int getJumlahDuplikatDicegah() {
        return jumlahDuplikatDicegah;
    }
}