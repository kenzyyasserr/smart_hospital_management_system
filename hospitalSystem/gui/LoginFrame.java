package gui;

import facade.HospitalFacade;

import javax.swing.*;
import javax.swing.border.EmptyBorder;
import java.awt.*;

// The first screen: asks for the username and password. The facade does the real checking.
public class LoginFrame extends JFrame {
    private final JTextField username = UiUtils.textField(20);
    private final JPasswordField password = UiUtils.passwordField(20);
    private final JLabel message = UiUtils.label(" ", Theme.BODY, Theme.RED);

    public LoginFrame() {
        super("CareFlow - Sign in");
        setDefaultCloseOperation(EXIT_ON_CLOSE);

        JPanel background = new JPanel(new GridBagLayout());
        background.setBackground(Theme.SIDEBAR);

        UiUtils.Card card = new UiUtils.Card(new BorderLayout(0, 14));
        card.setBorder(new EmptyBorder(30, 36, 30, 36));
        JPanel head = new JPanel(new GridLayout(2, 1));
        head.setOpaque(false);
        head.add(UiUtils.label("CareFlow", new Font("SansSerif", Font.BOLD, 28), Theme.TEAL));
        head.add(UiUtils.muted("Smart Hospital Management System - please sign in"));
        card.add(head, BorderLayout.NORTH);

        FormPanel form = new FormPanel();
        form.add("Username", username);
        form.add("Password", password);
        form.setOpaque(false);
        JPanel south = new JPanel(new BorderLayout(0, 8));
        south.setOpaque(false);
        JButton signIn = UiUtils.primary("Sign in");
        south.add(message, BorderLayout.NORTH);
        south.add(signIn, BorderLayout.CENTER);
        card.add(form, BorderLayout.CENTER);
        card.add(south, BorderLayout.SOUTH);
        background.add(card);
        setContentPane(background);

        signIn.addActionListener(e -> signIn());
        getRootPane().setDefaultButton(signIn);              // the Enter key signs in
        setSize(520, 440);
        setLocationRelativeTo(null);
    }

    private void signIn() {
        String user = username.getText().trim();
        String pass = new String(password.getPassword());
        if (user.isEmpty() || pass.isEmpty()) {              // ordinary validation first
            message.setText("Enter your username and password");
            return;
        }
        try {
            HospitalFacade facade = HospitalFacade.login(user, pass);
            dispose();
            new MainFrame(facade).setVisible(true);
        } catch (RuntimeException e) {
            message.setText(UiUtils.messageOf(e));
            password.setText("");
        }
    }
}