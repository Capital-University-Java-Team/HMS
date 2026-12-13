package com.hms.ui.login;

import com.hms.controllers.AuthController;
import com.hms.ui.shell.UiUtil;

import javax.swing.*;
import java.awt.*;
import java.awt.event.ActionListener;

public class LoginView extends JPanel {

    public LoginView(AuthController auth, Runnable onSuccess) {
        super(new GridBagLayout());   // centers the card

        JLabel title = new JLabel("Hospital Management System");
        title.setFont(title.getFont().deriveFont(Font.BOLD, 20f));
        title.setForeground(UiUtil.PRIMARY_DARK);

        JTextField id = new JTextField(20);
        id.putClientProperty("JTextField.placeholderText", "User ID");
        JPasswordField pw = new JPasswordField(20);
        pw.putClientProperty("JTextField.placeholderText", "Password");

        JButton login = UiUtil.primary(new JButton("Login"));
        JLabel status = new JLabel(" ");

        ActionListener doLogin = e -> {
            if (auth.login(id.getText(), new String(pw.getPassword()))) {
                pw.setText("");
                onSuccess.run();
            } else {
                UiUtil.showStatus(status, auth.getStatusMessage(), true);
            }
        };
        login.addActionListener(doLogin);
        id.addActionListener(doLogin);
        pw.addActionListener(doLogin);

        JPanel card = new JPanel(new GridBagLayout());
        card.setBackground(Color.WHITE);
        card.setBorder(BorderFactory.createCompoundBorder(
                BorderFactory.createLineBorder(UiUtil.BORDER, 1, true),
                BorderFactory.createEmptyBorder(30, 36, 30, 36)));

        GridBagConstraints c = new GridBagConstraints();
        c.gridx = 0;
        c.fill = GridBagConstraints.HORIZONTAL;
        c.insets = new Insets(6, 0, 6, 0);
        c.weightx = 1;
        JComponent[] rows = {title, id, pw, login, status};
        for (int i = 0; i < rows.length; i++) {
            c.gridy = i;
            card.add(rows[i], c);
        }

        add(card);
    }
}
