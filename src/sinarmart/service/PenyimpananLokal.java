/*
 * Click nbfs://nbhost/SystemFileSystem/Templates/Licenses/license-default.txt to change this license
 * Click nbfs://nbhost/SystemFileSystem/Templates/Classes/Class.java to edit this template
 */
package sinarmart.service;

import sinarmart.model.DetailTransaksi;
import sinarmart.model.Transaksi;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.time.format.DateTimeFormatter;
import java.util.List;

public class PenyimpananLokal {
    private final Path folderData;

    public PenyimpananLokal(String namaFolder) {
        this.folderData = Paths.get(namaFolder);
        try {
            Files.createDirectories(folderData);
        } catch (IOException e) {
            throw new RuntimeException("Gagal membuat direktori penyimpanan lokal: " + e.getMessage(), e);
        }
    }

    public void simpanDaftarTransaksiJson(String namaFile, List<Transaksi> daftar) {
        StringBuilder json = new StringBuilder();
        json.append("[\n");
        DateTimeFormatter fmt = DateTimeFormatter.ISO_LOCAL_DATE_TIME;

        for (int i = 0; i < daftar.size(); i++) {
            Transaksi t = daftar.get(i);
            json.append("  {\n");
            json.append("    \"kunciUnik\": \"").append(escape(t.getKunciUnik())).append("\",\n");
            json.append("    \"nomorTransaksi\": \"").append(escape(t.getNomorTransaksi())).append("\",\n");
            json.append("    \"waktuTransaksi\": \"").append(t.getWaktuTransaksi().format(fmt)).append("\",\n");
            json.append("    \"kasir\": \"").append(escape(t.getNamaKasir())).append("\",\n");
            json.append("    \"subtotal\": ").append(t.hitungSubtotal()).append(",\n");
            json.append("    \"diskon\": ").append(t.hitungDiskon()).append(",\n");
            json.append("    \"total\": ").append(t.hitungTotal()).append(",\n");
            json.append("    \"metodeBayar\": \"").append(t.getPembayaran() != null ? escape(t.getPembayaran().getMetode()) : "-").append("\",\n");
            json.append("    \"statusSinkronisasi\": \"").append(t.getStatusSinkronisasi().name()).append("\",\n");
            json.append("    \"items\": [");

            List<DetailTransaksi> details = t.getDaftarDetail();
            for (int j = 0; j < details.size(); j++) {
                DetailTransaksi d = details.get(j);
                json.append("{\"kode\":\"").append(escape(d.getBarang().getKode()))
                    .append("\",\"nama\":\"").append(escape(d.getBarang().getNama()))
                    .append("\",\"qty\":").append(d.getJumlah())
                    .append(",\"harga\":").append(d.getHargaSatuan()).append("}");
                if (j < details.size() - 1) json.append(",");
            }
            json.append("]\n");
            json.append("  }");
            if (i < daftar.size() - 1) json.append(",");
            json.append("\n");
        }
        json.append("]\n");

        try {
            Files.write(folderData.resolve(namaFile), json.toString().getBytes(StandardCharsets.UTF_8));
        } catch (IOException e) {
            throw new RuntimeException("Gagal menulis berkas JSON lokal: " + e.getMessage(), e);
        }
    }

    private String escape(String text) {
        if (text == null) return "";
        return text.replace("\\", "\\\\").replace("\"", "\\\"");
    }
}
