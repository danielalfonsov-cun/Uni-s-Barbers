package com.unisbarbers.desktop.ui;

import com.unisbarbers.desktop.api.AgendaClient;
import com.unisbarbers.desktop.api.AuthClient;
import com.unisbarbers.desktop.api.LoginException;
import com.unisbarbers.desktop.api.Session;

import java.awt.BorderLayout;
import java.awt.CardLayout;
import java.awt.Color;
import java.awt.Cursor;
import java.awt.Dimension;
import java.awt.Font;
import java.awt.GridBagConstraints;
import java.awt.GridBagLayout;
import java.awt.Insets;
import java.util.Arrays;
import java.util.concurrent.ExecutionException;
import javax.swing.BorderFactory;
import javax.swing.JButton;
import javax.swing.JComponent;
import javax.swing.JFrame;
import javax.swing.JLabel;
import javax.swing.JPanel;
import javax.swing.JPasswordField;
import javax.swing.JTextArea;
import javax.swing.JTextField;
import javax.swing.SwingWorker;
import javax.swing.border.Border;

public final class LoginFrame extends JFrame {
    private static final Color INK = new Color(0x221F20);
    private static final Color MUTED = new Color(0x5D5554);
    private static final Color ACCENT = new Color(0x8E1B1B);
    private static final Color CANVAS = new Color(0xF8F4EC);
    private static final Color OUTLINE = new Color(0xD1C7BF);
    private static final String LOGIN_CARD = "login";
    private static final String AGENDA_CARD = "agenda";

    private final AuthClient authClient;
    private final AgendaClient agendaClient;
    private final CardLayout cardLayout = new CardLayout();
    private final JPanel cards = new JPanel(cardLayout);
    private final JTextField emailField = new JTextField(29);
    private final JPasswordField passwordField = new JPasswordField(29);
    private final JButton loginButton = button("Iniciar sesión");
    private final JTextArea feedback = new JTextArea(2, 29);
    private final Dimension loginSize;
    private AgendaPanel agendaPanel;
    private boolean signingIn;

    public LoginFrame(AuthClient authClient, AgendaClient agendaClient) {
        super("Uni's Barbers · Recepción");
        this.authClient = authClient;
        this.agendaClient = agendaClient;
        setDefaultCloseOperation(EXIT_ON_CLOSE);

        JPanel root = new JPanel(new BorderLayout());
        root.setBackground(CANVAS);
        root.setBorder(BorderFactory.createEmptyBorder(24, 28, 24, 28));
        cards.add(buildLogin(), LOGIN_CARD);
        root.add(cards);
        setContentPane(root);

        loginButton.addActionListener(event -> login());
        getRootPane().setDefaultButton(loginButton);
        pack();
        loginSize = getSize();
        setMinimumSize(loginSize);
        setLocationRelativeTo(null);
        emailField.requestFocusInWindow();
    }

    private JPanel buildLogin() {
        JPanel panel = card();
        addRow(panel, heading("Uni's Barbers", 28), 0, 5);
        JLabel subtitle = new JLabel("Acceso de recepción");
        subtitle.setForeground(MUTED);
        addRow(panel, subtitle, 1, 22);

        styleField(emailField);
        styleField(passwordField);
        addRow(panel, fieldLabel("Correo electrónico", emailField), 2, 5);
        addRow(panel, emailField, 3, 13);
        addRow(panel, fieldLabel("Contraseña", passwordField), 4, 5);
        addRow(panel, passwordField, 5, 15);
        addRow(panel, loginButton, 6, 8);

        feedback.setEditable(false);
        feedback.setFocusable(false);
        feedback.setLineWrap(true);
        feedback.setWrapStyleWord(true);
        feedback.setOpaque(false);
        feedback.setBorder(null);
        feedback.setFont(subtitle.getFont());
        feedback.getAccessibleContext().setAccessibleName("Estado del inicio de sesión");
        addRow(panel, feedback, 7, 0);
        return panel;
    }

    private void login() {
        if (signingIn) {
            return;
        }
        String email = emailField.getText().strip();
        char[] password = passwordField.getPassword();
        if (email.isEmpty() || password.length == 0) {
            Arrays.fill(password, '\0');
            showFeedback("Ingresa el correo y la contraseña.", true);
            (email.isEmpty() ? emailField : passwordField).requestFocusInWindow();
            return;
        }

        passwordField.setText("");
        setSigningIn(true);
        showFeedback("Conectando con la API…", false);
        new SwingWorker<Session, Void>() {
            @Override
            protected Session doInBackground() throws Exception {
                try {
                    return authClient.login(email, password);
                } finally {
                    Arrays.fill(password, '\0');
                }
            }

            @Override
            protected void done() {
                setSigningIn(false);
                try {
                    showSession(get());
                } catch (ExecutionException exception) {
                    Throwable cause = exception.getCause();
                    showFeedback(cause instanceof LoginException
                            ? cause.getMessage()
                            : "No se pudo conectar con la API. Revisa la conexión e inténtalo de nuevo.", true);
                    passwordField.requestFocusInWindow();
                } catch (InterruptedException exception) {
                    Thread.currentThread().interrupt();
                    showFeedback("El inicio de sesión se interrumpió.", true);
                }
            }
        }.execute();
    }

    private void showSession(Session authenticatedSession) {
        agendaPanel = new AgendaPanel(agendaClient, authenticatedSession, this::logout);
        cards.add(agendaPanel, AGENDA_CARD);
        cardLayout.show(cards, AGENDA_CARD);
        getRootPane().setDefaultButton(null);
        pack();
        setMinimumSize(new Dimension(735, 430));
        setLocationRelativeTo(null);
        agendaPanel.loadAppointments();
    }

    private void logout() {
        showFeedback("", false);
        cardLayout.show(cards, LOGIN_CARD);
        cards.remove(agendaPanel);
        agendaPanel = null;
        getRootPane().setDefaultButton(loginButton);
        setMinimumSize(loginSize);
        pack();
        setLocationRelativeTo(null);
        passwordField.requestFocusInWindow();
    }

    private void setSigningIn(boolean busy) {
        signingIn = busy;
        emailField.setEnabled(!busy);
        passwordField.setEnabled(!busy);
        loginButton.setEnabled(!busy);
    }

    private void showFeedback(String message, boolean error) {
        feedback.setForeground(error ? ACCENT : MUTED);
        feedback.setText(message);
    }

    private static JPanel card() {
        JPanel panel = new JPanel(new GridBagLayout());
        panel.setBackground(Color.WHITE);
        panel.setBorder(BorderFactory.createCompoundBorder(
                BorderFactory.createLineBorder(OUTLINE),
                BorderFactory.createEmptyBorder(26, 34, 22, 34)));
        return panel;
    }

    private static void addRow(JPanel panel, JComponent component, int row, int gapAfter) {
        GridBagConstraints constraints = new GridBagConstraints();
        constraints.gridx = 0;
        constraints.gridy = row;
        constraints.weightx = 1;
        constraints.fill = GridBagConstraints.HORIZONTAL;
        constraints.insets = new Insets(0, 0, gapAfter, 0);
        panel.add(component, constraints);
    }

    private static JLabel heading(String text, float size) {
        JLabel label = new JLabel(text);
        label.setForeground(INK);
        label.setFont(label.getFont().deriveFont(Font.BOLD, size));
        return label;
    }

    private static JLabel fieldLabel(String text, JComponent field) {
        JLabel label = new JLabel(text);
        label.setForeground(INK);
        label.setLabelFor(field);
        return label;
    }

    private static void styleField(JTextField field) {
        Border padding = BorderFactory.createEmptyBorder(9, 10, 9, 10);
        field.setBorder(BorderFactory.createCompoundBorder(field.getBorder(), padding));
        field.setFont(field.getFont().deriveFont(Font.PLAIN, 14f));
    }

    private static JButton button(String text) {
        JButton button = new JButton(text);
        button.setBackground(ACCENT);
        button.setForeground(Color.WHITE);
        button.setMargin(new Insets(8, 14, 8, 14));
        button.setCursor(Cursor.getPredefinedCursor(Cursor.HAND_CURSOR));
        return button;
    }
}
