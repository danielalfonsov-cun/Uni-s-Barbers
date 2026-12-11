package com.unisbarbers.desktop;

import com.unisbarbers.desktop.api.AgendaClient;
import com.unisbarbers.desktop.api.AuthClient;
import com.unisbarbers.desktop.ui.LoginFrame;

import java.net.URI;
import javax.swing.JOptionPane;
import javax.swing.SwingUtilities;

public final class DesktopApp {
    private static final String DEFAULT_API_BASE = "http://127.0.0.1:8000/api/v1";

    private DesktopApp() {
    }

    public static void main(String[] args) {
        SwingUtilities.invokeLater(() -> {
            try {
                URI base = URI.create(System.getProperty("barberia.apiBase", DEFAULT_API_BASE));
                new LoginFrame(new AuthClient(base), new AgendaClient(base)).setVisible(true);
            } catch (IllegalArgumentException exception) {
                JOptionPane.showMessageDialog(null,
                        "Revisa la URL configurada en barberia.apiBase. Usa HTTP o HTTPS y la ruta /api/v1.",
                        "Uni's Barbers · Configuración", JOptionPane.ERROR_MESSAGE);
            }
        });
    }
}
