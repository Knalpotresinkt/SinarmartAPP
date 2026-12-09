/*
 * Click nbfs://nbhost/SystemFileSystem/Templates/Licenses/license-default.txt to change this license
 * Click nbfs://nbhost/SystemFileSystem/Templates/Classes/Class.java to edit this template
 */
package sinarmart.model;

import java.time.LocalDateTime;

public class JejakPerubahan {
    private int id;
    private LocalDateTime waktu;
    private int penggunaId;
    private String tabel;
    private String aksi;
    private String nilaiLama;
    private String nilaiBaru;
    private String alasan;

    public JejakPerubahan(int penggunaId, String tabel, String aksi, String nilaiLama, String nilaiBaru, String alasan) {
        if (alasan == null || alasan.trim().isEmpty()) {
            throw new IllegalArgumentException("Alasan perubahan wajib diisi untuk pencatatan jejak perubahan.");
        }
        this.waktu = LocalDateTime.now();
        this.penggunaId = penggunaId;
        this.tabel = tabel;
        this.aksi = aksi;
        this.nilaiLama = nilaiLama;
        this.nilaiBaru = nilaiBaru;
        this.alasan = alasan.trim();
    }

    public LocalDateTime getWaktu() { return waktu; }
    public int getPenggunaId() { return penggunaId; }
    public String getTabel() { return tabel; }
    public String getAksi() { return aksi; }
    public String getNilaiLama() { return nilaiLama; }
    public String getNilaiBaru() { return nilaiBaru; }
    public String getAlasan() { return alasan; }
}