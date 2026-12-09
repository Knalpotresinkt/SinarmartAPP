/*
 * Click nbfs://nbhost/SystemFileSystem/Templates/Licenses/license-default.txt to change this license
 * Click nbfs://nbhost/SystemFileSystem/Templates/Classes/Class.java to edit this template
 */
package sinarmart.model;

public class Pemasok {
    private int id;
    private String nama;
    private String kontak;

    public Pemasok(int id, String nama, String kontak) {
        this.id = id;
        this.nama = nama;
        this.kontak = kontak;
    }

    public int getId() { return id; }
    public String getNama() { return nama; }
    public String getKontak() { return kontak; }

    @Override
    public String toString() {
        return nama + " - " + kontak;
    }
}