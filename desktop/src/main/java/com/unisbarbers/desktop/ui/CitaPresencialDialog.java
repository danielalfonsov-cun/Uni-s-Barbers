package com.unisbarbers.desktop.ui;

import com.unisbarbers.desktop.api.AgendaClient;
import com.unisbarbers.desktop.api.AgendaException;
import com.unisbarbers.desktop.api.Barbero;
import com.unisbarbers.desktop.api.Cita;
import com.unisbarbers.desktop.api.NuevaCita;
import com.unisbarbers.desktop.api.Servicio;
import com.unisbarbers.desktop.api.Session;

import java.awt.BorderLayout;
import java.awt.Color;
import java.awt.FlowLayout;
import java.awt.GridBagConstraints;
import java.awt.GridBagLayout;
import java.awt.Insets;
import java.awt.Window;
import java.time.LocalDate;
import java.time.format.DateTimeParseException;
import java.util.List;
import java.util.concurrent.Callable;
import java.util.concurrent.ExecutionException;
import java.util.function.Consumer;
import javax.swing.BorderFactory;
import javax.swing.DefaultComboBoxModel;
import javax.swing.JButton;
import javax.swing.JComboBox;
import javax.swing.JComponent;
import javax.swing.JDialog;
import javax.swing.JLabel;
import javax.swing.JPanel;
import javax.swing.JTextArea;
import javax.swing.JTextField;
import javax.swing.SwingWorker;
import javax.swing.event.DocumentEvent;
import javax.swing.event.DocumentListener;

final class CitaPresencialDialog extends JDialog {
    private static final Color ACCENT = new Color(0x8E1B1B);
    private static final Color MUTED = new Color(0x5D5554);

    private final AgendaClient client;
    private final Session session;
    private final JTextField nombre = new JTextField(27);
    private final JTextField telefono = new JTextField(27);
    private final JTextField fecha = new JTextField(10);
    private final JComboBox<Barbero> barberos = new JComboBox<>();
    private final JComboBox<Servicio> servicios = new JComboBox<>();
    private final JComboBox<String> horas = new JComboBox<>();
    private final JButton consultar = new JButton("Consultar horarios");
    private final JButton recargar = new JButton("Recargar catálogos");
    private final JButton cerrar = new JButton("Cerrar");
    private final JButton guardar = new JButton("Registrar cita");
    private final JTextArea aviso = new JTextArea(3, 38);
    private Consulta consultaCargada;
    private Cita citaCreada;
    private boolean ocupado;
    private boolean guardando;
    private LocalDate fechaRegistroIncierto;

    CitaPresencialDialog(Window owner, AgendaClient client, Session session, LocalDate fechaAgenda) {
        super(owner, "Cita presencial · Uni's Barbers", ModalityType.APPLICATION_MODAL);
        this.client = client;
        this.session = session;
        fecha.setText(fechaAgenda.toString());
        fecha.setToolTipText("Formato AAAA-MM-DD");
        fecha.getAccessibleContext().setAccessibleName("Fecha de la cita");

        JPanel formulario = new JPanel(new GridBagLayout());
        formulario.setOpaque(false);
        fila(formulario, 0, "Nombre del cliente", nombre, nombre);
        fila(formulario, 1, "Teléfono", telefono, telefono);
        fila(formulario, 2, "Fecha", fecha, fecha);
        fila(formulario, 3, "Barbero", barberos, barberos);
        fila(formulario, 4, "Servicio", servicios, servicios);

        JPanel horario = new JPanel(new BorderLayout(9, 0));
        horario.setOpaque(false);
        horario.add(horas, BorderLayout.CENTER);
        horario.add(consultar, BorderLayout.EAST);
        fila(formulario, 5, "Hora disponible", horario, horas);

        aviso.setEditable(false);
        aviso.setFocusable(false);
        aviso.setLineWrap(true);
        aviso.setWrapStyleWord(true);
        aviso.setOpaque(false);
        aviso.setFont(cerrar.getFont());
        aviso.getAccessibleContext().setAccessibleName("Estado del registro");
        guardar.setBackground(ACCENT);
        guardar.setForeground(Color.WHITE);
        recargar.setVisible(false);

        JPanel botones = new JPanel(new FlowLayout(FlowLayout.RIGHT, 8, 0));
        botones.setOpaque(false);
        botones.add(recargar);
        botones.add(cerrar);
        botones.add(guardar);

        JPanel pie = new JPanel(new BorderLayout(0, 8));
        pie.setOpaque(false);
        pie.add(aviso, BorderLayout.CENTER);
        pie.add(botones, BorderLayout.SOUTH);

        JPanel contenido = new JPanel(new BorderLayout(0, 10));
        contenido.setBackground(Color.WHITE);
        contenido.setBorder(BorderFactory.createEmptyBorder(21, 22, 16, 22));
        contenido.add(formulario, BorderLayout.CENTER);
        contenido.add(pie, BorderLayout.SOUTH);
        setContentPane(contenido);

        fecha.getDocument().addDocumentListener(new DocumentListener() {
            @Override public void insertUpdate(DocumentEvent event) { fechaEditada(); }
            @Override public void removeUpdate(DocumentEvent event) { fechaEditada(); }
            @Override public void changedUpdate(DocumentEvent event) { fechaEditada(); }
        });
        fecha.addActionListener(event -> cargarHoras("", false));
        consultar.addActionListener(event -> cargarHoras("", false));
        barberos.addActionListener(event -> {
            if (!ocupado && barberoSeleccionado() != null) {
                cargarHoras("", false);
            }
        });
        servicios.addActionListener(event -> actualizarControles());
        horas.addActionListener(event -> actualizarControles());
        recargar.addActionListener(event -> cargarCatalogos(""));
        cerrar.addActionListener(event -> dispose());
        guardar.addActionListener(event -> registrar());
        getRootPane().setDefaultButton(guardar);
        pack();
        setMinimumSize(getSize());
        setLocationRelativeTo(owner);
        actualizarControles();
        cargarCatalogos("");
    }

    Cita citaCreada() {
        return citaCreada;
    }

    LocalDate fechaRegistroIncierto() {
        return fechaRegistroIncierto;
    }

    private void cargarCatalogos(String mensaje) {
        invalidarHorarios();
        recargar.setVisible(false);
        ejecutar("Cargando barberos y servicios…", false,
                () -> new Catalogos(client.listarBarberos(), client.listarServicios()), catalogos -> {
                    barberos.setModel(new DefaultComboBoxModel<>(catalogos.barberos().toArray(Barbero[]::new)));
                    servicios.setModel(new DefaultComboBoxModel<>(catalogos.servicios().toArray(Servicio[]::new)));
                    barberos.setSelectedIndex(-1);
                    servicios.setSelectedIndex(-1);
                    boolean incompleto = catalogos.barberos().isEmpty() || catalogos.servicios().isEmpty();
                    recargar.setVisible(incompleto);
                    mostrar(incompleto ? "Se necesitan barberos activos y servicios para registrar una cita."
                            : mensaje + "Elige un barbero para consultar sus horarios.", incompleto || !mensaje.isEmpty());
                }, error -> {
                    barberos.removeAllItems();
                    servicios.removeAllItems();
                    recargar.setVisible(true);
                    mostrar(mensaje + error.getMessage(), true);
                });
    }

    private void fechaEditada() {
        invalidarHorarios();
        if (!ocupado && fechaRegistroIncierto == null && barberoSeleccionado() != null) {
            mostrar("Consulta los horarios de la nueva fecha.", false);
        }
        actualizarControles();
    }

    private void cargarHoras(String mensaje, boolean esError) {
        if (ocupado || fechaRegistroIncierto != null) {
            return;
        }
        invalidarHorarios();
        Consulta consulta;
        try {
            LocalDate dia = FechasAgenda.leer(fecha.getText());
            if (dia.isBefore(FechasAgenda.hoy())) {
                mostrar(mensaje + "Selecciona una fecha a partir de hoy.", true);
                actualizarControles();
                return;
            }
            Barbero barbero = barberoSeleccionado();
            if (barbero == null) {
                mostrar("Elige un barbero para consultar horarios.", true);
                actualizarControles();
                return;
            }
            consulta = new Consulta(dia, barbero.id());
        } catch (DateTimeParseException error) {
            mostrar("Ingresa una fecha válida con el formato AAAA-MM-DD.", true);
            fecha.requestFocusInWindow();
            actualizarControles();
            return;
        }

        ejecutar(mensaje + "Consultando horarios…", false,
                () -> client.consultarDisponibilidad(consulta.barberoId(), consulta.fecha()), disponibles -> {
                    horas.setModel(new DefaultComboBoxModel<>(disponibles.toArray(String[]::new)));
                    horas.setSelectedIndex(-1);
                    consultaCargada = consulta;
                    mostrar(mensaje + (disponibles.isEmpty() ? "No hay horarios disponibles para esa fecha." : "Elige un horario disponible."), esError);
                }, error -> {
                    if (error.statusCode() == 404) {
                        recargar.setVisible(true);
                    }
                    mostrar(mensaje + error.getMessage(), true);
                });
    }

    private void registrar() {
        if (!puedeRegistrar()) {
            return;
        }
        String cliente = nombre.getText().strip();
        String numero = telefono.getText().strip();
        if (cliente.codePointCount(0, cliente.length()) < 2) {
            mostrar("Ingresa el nombre del cliente con al menos 2 caracteres.", true);
            nombre.requestFocusInWindow();
            return;
        }
        if (numero.codePointCount(0, numero.length()) < 7) {
            mostrar("Ingresa un teléfono con al menos 7 caracteres.", true);
            telefono.requestFocusInWindow();
            return;
        }
        Servicio servicio = (Servicio) servicios.getSelectedItem();
        NuevaCita solicitud = new NuevaCita(cliente, numero, consultaCargada.barberoId(), servicio.id(),
                consultaCargada.fecha(), (String) horas.getSelectedItem());
        ejecutar("Registrando la cita…", true, () -> client.crearCita(solicitud, session), cita -> {
            citaCreada = cita;
            dispose();
        }, this::manejarErrorRegistro);
    }

    private void manejarErrorRegistro(AgendaException error) {
        switch (error.statusCode()) {
            case 409 -> cargarHoras("Ese horario ya está ocupado. ", true);
            case 400 -> cargarHoras(error.getMessage() + " ", true);
            case 404 -> cargarCatalogos("El barbero o el servicio dejó de estar disponible. ");
            default -> {
                if (error.statusCode() == 0 || error.statusCode() >= 500) {
                    fechaRegistroIncierto = consultaCargada.fecha();
                    mostrar("No se pudo confirmar el registro. Cierra y revisa la agenda antes de volver a intentarlo.", true);
                } else {
                    mostrar(error.getMessage(), true);
                }
            }
        }
    }

    private <T> void ejecutar(String mensaje, boolean escritura, Callable<T> trabajo,
                              Consumer<T> completado, Consumer<AgendaException> fallo) {
        ocupado = true;
        guardando = escritura;
        mostrar(mensaje, false);
        actualizarControles();
        new SwingWorker<T, Void>() {
            @Override
            protected T doInBackground() throws Exception {
                return trabajo.call();
            }

            @Override
            protected void done() {
                if (!isDisplayable()) {
                    return;
                }
                guardando = false;
                try {
                    // Mantiene silenciados los listeners mientras se reemplazan los modelos de los combos.
                    completado.accept(get());
                    ocupado = false;
                } catch (ExecutionException error) {
                    ocupado = false;
                    fallo.accept(error.getCause() instanceof AgendaException agendaError ? agendaError
                            : new AgendaException(0, "No se pudo completar la operación."));
                } catch (InterruptedException error) {
                    Thread.currentThread().interrupt();
                    ocupado = false;
                    fallo.accept(new AgendaException(0, "La operación se interrumpió."));
                } finally {
                    actualizarControles();
                }
            }
        }.execute();
    }

    private void invalidarHorarios() {
        consultaCargada = null;
        horas.removeAllItems();
    }

    private Barbero barberoSeleccionado() {
        return (Barbero) barberos.getSelectedItem();
    }

    private boolean puedeRegistrar() {
        return !ocupado && fechaRegistroIncierto == null && consultaCargada != null
                && servicios.getSelectedItem() != null && horas.getSelectedItem() != null;
    }

    private void actualizarControles() {
        boolean activo = !ocupado && fechaRegistroIncierto == null;
        nombre.setEnabled(activo);
        telefono.setEnabled(activo);
        fecha.setEnabled(activo);
        barberos.setEnabled(activo && barberos.getItemCount() > 0);
        servicios.setEnabled(activo && servicios.getItemCount() > 0);
        horas.setEnabled(activo && horas.getItemCount() > 0);
        consultar.setEnabled(activo && barberoSeleccionado() != null);
        recargar.setEnabled(activo);
        cerrar.setEnabled(!guardando);
        guardar.setEnabled(puedeRegistrar());
        setDefaultCloseOperation(guardando ? DO_NOTHING_ON_CLOSE : DISPOSE_ON_CLOSE);
    }

    private void mostrar(String texto, boolean error) {
        aviso.setForeground(error ? ACCENT : MUTED);
        aviso.setText(texto);
    }

    private static void fila(JPanel panel, int fila, String etiqueta, JComponent componente, JComponent control) {
        JLabel label = new JLabel(etiqueta);
        label.setLabelFor(control);
        GridBagConstraints ubicacion = new GridBagConstraints();
        ubicacion.gridx = 0;
        ubicacion.gridy = fila;
        ubicacion.anchor = GridBagConstraints.LINE_START;
        ubicacion.insets = new Insets(5, 0, 5, 12);
        panel.add(label, ubicacion);

        ubicacion.gridx = 1;
        ubicacion.weightx = 1;
        ubicacion.fill = GridBagConstraints.HORIZONTAL;
        ubicacion.insets = new Insets(5, 0, 5, 0);
        panel.add(componente, ubicacion);
    }

    private record Catalogos(List<Barbero> barberos, List<Servicio> servicios) { }

    private record Consulta(LocalDate fecha, long barberoId) { }
}
