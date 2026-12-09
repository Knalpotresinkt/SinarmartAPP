/*
 * Click nbfs://nbhost/SystemFileSystem/Templates/Licenses/license-default.txt to change this license
 * Click nbfs://nbhost/SystemFileSystem/Templates/Classes/Class.java to edit this template
 */
package sinarmart.ui;

import sinarmart.model.Pengguna;
import sinarmart.service.SinarMartRepository;

import javax.swing.*;
import java.awt.*;

public class LoginFrame extends JFrame {
    private final SinarMartRepository repo = new SinarMartRepository();
    private final JTextField txtUsername = new JTextField(18);
    private final JPasswordField txtPassword = new JPasswordField(18);

    public LoginFrame() {
        repo.siapkanDatabaseDanAkunUji();

        setTitle("Login - Aplikasi Kasir Toko Sinar Mart");
        setDefaultCloseOperation(JFrame.EXIT_ON_CLOSE);
        setSize(430, 310);
        setLocationRelativeTo(null);
        setResizable(false);

        JPanel root = new JPanel(new BorderLayout(12, 12));
        root.setBorder(BorderFactory.createEmptyBorder(18, 22, 18, 22));

        JLabel lblJudul = new JLabel("TOKO SINAR MART - LOGIN", SwingConstants.CENTER);
        lblJudul.setFont(new Font("SansSerif", Font.BOLD, 16));
        root.add(lblJudul, BorderLayout.NORTH);

        JPanel form = new JPanel(new GridBagLayout());
        GridBagConstraints gbc = new GridBagConstraints();
        gbc.insets = new Insets(6, 6, 6, 6);
        gbc.fill = GridBagConstraints.HORIZONTAL;

        gbc.gridx = 0; gbc.gridy = 0;
        form.add(new JLabel("Username:"), gbc);
        gbc.gridx = 1;
        form.add(txtUsername, gbc);

        gbc.gridx = 0; gbc.gridy = 1;
        form.add(new JLabel("Password:"), gbc);
        gbc.gridx = 1;
        form.add(txtPassword, gbc);

        JLabel lblInfo = new JLabel("<html><small>Akun Uji LKPD:<br>• owner / owner123 (Pemilik)<br>• kasir1 / kasir123 (Kasir)<br>• gudang1 / gudang123 (Admin Gudang)</small></html>");
        gbc.gridx = 0; gbc.gridy = 2; gbc.gridwidth = 2;
        form.add(lblInfo, gbc);

        root.add(form, BorderLayout.CENTER);

        JButton btnLogin = new JButton("Masuk ke Aplikasi");
        btnLogin.setFont(new Font("SansSerif", Font.BOLD, 13));
        btnLogin.addActionListener(e -> prosesLogin());
        getRootPane().setDefaultButton(btnLogin);

        root.add(btnLogin, BorderLayout.SOUTH);
        setContentPane(root);
    }

    private void prosesLogin() {
        String user = txtUsername.getText();
        String pass = new String(txtPassword.getPassword());
        try {
            Pengguna pengguna = repo.login(user, pass);
            JOptionPane.showMessageDialog(this,
                    "Selamat datang, " + pengguna.getNama() + " (" + pengguna.getPeran().toUpperCase() + ")",
                    "Login Berhasil", JOptionPane.INFORMATION_MESSAGE);
            new DashboardAppFrame(pengguna).setVisible(true);
            dispose();
        } catch (Exception ex) {
            JOptionPane.showMessageDialog(this, ex.getMessage(), "Login Ditolak", JOptionPane.ERROR_MESSAGE);
        }
    }
}
