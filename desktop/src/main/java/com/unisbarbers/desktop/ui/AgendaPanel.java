package com.unisbarbers.desktop.ui;

import com.unisbarbers.desktop.api.AgendaClient;
import com.unisbarbers.desktop.api.AgendaException;
import com.unisbarbers.desktop.api.Cita;
import com.unisbarbers.desktop.api.EstadoCita;
import com.unisbarbers.desktop.api.Session;

import java.awt.BorderLayout;
import java.awt.Color;
import java.awt.Dimension;
import java.awt.FlowLayout;
import java.awt.Font;
import java.time.LocalDate;
import java.time.format.DateTimeParseException;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.concurrent.Callable;
import java.util.concurrent.ExecutionException;
import java.util.function.Consumer;
import javax.swing.BorderFactory;
import javax.swing.JButton;
import javax.swing.JLabel;
import javax.swing.JOptionPane;
import javax.swing.JPanel;
import javax.swing.JScrollPane;
import javax.swing.JTable;
import javax.swing.JTextArea;
import javax.swing.JTextField;
import javax.swing.ListSelectionModel;
import javax.swing.SwingWorker;
import javax.swing.SwingUtilities;
import javax.swing.event.DocumentEvent;
import javax.swing.event.DocumentListener;
import javax.swing.table.AbstractTableModel;
import javax.swing.table.TableRowSorter;

final class AgendaPanel extends JPanel {
    private static final Color INK = new Color(0x221F20);
    private static final Color MUTED = new Color(0x5D5554);
    private static final Color ACCENT = new Color(0x8E1B1B);
    private static final Color OUTLINE = new Color(0xD1C7BF);
    private static final Color HEADER = new Color(0xF8F4EC);

    private final AgendaClient client;
    private final Session session;
    private final JTextField dateField = new JTextField(FechasAgenda.hoy().toString(), 10);
    private final JButton searchButton = new JButton("Consultar");
    private final JButton todayButton = new JButton("Hoy");
    private final JButton newAppointmentButton = new JButton("Nueva cita presencial");
    private final JButton confirmButton = new JButton("Confirmar");
    private final JButton attendButton = new JButton("Atender");
    private final JButton cancelButton = new JButton("Cancelar cita");
    private final JButton logoutButton = new JButton("Cerrar sesión");
    private final JTextArea feedback = new JTextArea(2, 22);
    private final CitasTableModel model = new CitasTableModel();
    private final JTable table = new JTable(model);
    private LocalDate loadedDate;
    private boolean busy;

    AgendaPanel(AgendaClient client, Session session, Runnable logout) {
        super(new BorderLayout(0, 16));
        this.client = client;
        this.session = session;
        setBackground(Color.WHITE);
        setBorder(BorderFactory.createCompoundBorder(
                BorderFactory.createLineBorder(OUTLINE),
                BorderFactory.createEmptyBorder(20, 22, 14, 22)));

        add(buildHeader(), BorderLayout.NORTH);
        add(buildTable(), BorderLayout.CENTER);
        add(buildFooter(), BorderLayout.SOUTH);

        logoutButton.addActionListener(event -> logout.run());
        searchButton.addActionListener(event -> loadAppointments());
        dateField.addActionListener(event -> loadAppointments());
        todayButton.addActionListener(event -> {
            dateField.setText(FechasAgenda.hoy().toString());
            loadAppointments();
        });
        newAppointmentButton.addActionListener(event -> newAppointment());
        confirmButton.addActionListener(event -> changeStatus(EstadoCita.CONFIRMADA));
        attendButton.addActionListener(event -> changeStatus(EstadoCita.ATENDIDA));
        cancelButton.addActionListener(event -> changeStatus(EstadoCita.CANCELADA));
        table.getSelectionModel().addListSelectionListener(event -> updateControls());
        dateField.getDocument().addDocumentListener(new DocumentListener() {
            @Override public void insertUpdate(DocumentEvent event) { updateControls(); }
            @Override public void removeUpdate(DocumentEvent event) { updateControls(); }
            @Override public void changedUpdate(DocumentEvent event) { updateControls(); }
        });
        updateControls();
    }

    private JPanel buildHeader() {
        JPanel header = new JPanel(new BorderLayout(10, 12));
        header.setOpaque(false);

        JLabel title = new JLabel("Agenda diaria");
        title.setFont(title.getFont().deriveFont(Font.BOLD, 25f));
        title.setForeground(INK);
        header.add(title, BorderLayout.WEST);

        JPanel account = new JPanel(new FlowLayout(FlowLayout.RIGHT, 10, 3));
        account.setOpaque(false);
        JLabel receptionist = new JLabel("Recepción · " + session.nombre());
        receptionist.setForeground(MUTED);
        account.add(receptionist);
        account.add(logoutButton);
        header.add(account, BorderLayout.EAST);

        JPanel filter = new JPanel(new FlowLayout(FlowLayout.LEFT, 8, 4));
        filter.setOpaque(false);
        JLabel dateLabel = new JLabel("Fecha");
        dateLabel.setLabelFor(dateField);
        dateField.setToolTipText("Formato AAAA-MM-DD");
        filter.add(dateLabel);
        filter.add(dateField);
        filter.add(searchButton);
        filter.add(todayButton);
        newAppointmentButton.setBackground(ACCENT);
        newAppointmentButton.setForeground(Color.WHITE);
        JPanel toolbar = new JPanel(new BorderLayout(12, 0));
        toolbar.setOpaque(false);
        toolbar.add(filter, BorderLayout.WEST);
        toolbar.add(newAppointmentButton, BorderLayout.EAST);
        header.add(toolbar, BorderLayout.SOUTH);
        return header;
    }

    private JScrollPane buildTable() {
        table.setSelectionMode(ListSelectionModel.SINGLE_SELECTION);
        TableRowSorter<CitasTableModel> sorter = new TableRowSorter<>(model);
        sorter.setSortsOnUpdates(true);
        table.setRowSorter(sorter);
        table.setFillsViewportHeight(true);
        table.setRowHeight(29);
        table.setGridColor(HEADER);
        table.getTableHeader().setReorderingAllowed(false);
        table.getTableHeader().setBackground(HEADER);
        table.getAccessibleContext().setAccessibleName("Citas de la fecha consultada");
        int[] widths = {75, 205, 165, 205, 125};
        for (int i = 0; i < widths.length; i++) {
            table.getColumnModel().getColumn(i).setPreferredWidth(widths[i]);
        }
        table.setPreferredScrollableViewportSize(new Dimension(790, 315));
        JScrollPane scroll = new JScrollPane(table);
        scroll.setBorder(BorderFactory.createLineBorder(OUTLINE));
        return scroll;
    }

    private JPanel buildFooter() {
        JPanel footer = new JPanel(new BorderLayout(8, 8));
        footer.setOpaque(false);
        footer.setBorder(BorderFactory.createMatteBorder(1, 0, 0, 0, OUTLINE));
        feedback.setForeground(MUTED);
        feedback.setFont(logoutButton.getFont().deriveFont(Font.PLAIN));
        feedback.setEditable(false);
        feedback.setFocusable(false);
        feedback.setLineWrap(true);
        feedback.setWrapStyleWord(true);
        feedback.setOpaque(false);
        feedback.setBorder(BorderFactory.createEmptyBorder(5, 0, 0, 0));
        feedback.getAccessibleContext().setAccessibleName("Estado de la agenda");
        footer.add(feedback, BorderLayout.CENTER);

        JPanel actions = new JPanel(new FlowLayout(FlowLayout.RIGHT, 8, 5));
        actions.setOpaque(false);
        cancelButton.setForeground(ACCENT);
        actions.add(confirmButton);
        actions.add(attendButton);
        actions.add(cancelButton);
        footer.add(actions, BorderLayout.EAST);
        return footer;
    }

    void loadAppointments() {
        if (!busy) {
            LocalDate date = selectedDate();
            if (date != null) {
                loadAppointments(date, "", null);
            }
        }
    }

    private LocalDate selectedDate() {
        try {
            return FechasAgenda.leer(dateField.getText());
        } catch (DateTimeParseException exception) {
            showFeedback("Ingresa una fecha válida con el formato AAAA-MM-DD.", true);
            dateField.requestFocusInWindow();
            return null;
        }
    }

    private void newAppointment() {
        if (busy) {
            return;
        }
        LocalDate date = selectedDate();
        if (date == null) {
            return;
        }
        CitaPresencialDialog dialog = new CitaPresencialDialog(SwingUtilities.getWindowAncestor(this), client, session, date);
        dialog.setVisible(true);
        Cita created = dialog.citaCreada();
        LocalDate uncertainDate = dialog.fechaRegistroIncierto();
        if (created != null) {
            dateField.setText(created.fecha().toString());
            loadAppointments(created.fecha(), "Cita registrada. ", created.id());
        } else if (uncertainDate != null) {
            dateField.setText(uncertainDate.toString());
            loadAppointments(uncertainDate, "Revisa si la cita quedó registrada. ", null);
        }
    }

    private void loadAppointments(LocalDate date, String message, Long selectedId) {
        loadedDate = null;
        table.clearSelection();
        model.setCitas(List.of());
        runRequest("Consultando citas…", message, () -> client.listar(date, session), citas -> {
            loadedDate = date;
            model.setCitas(citas);
            String count = citas.isEmpty() ? "Sin citas" : citas.size() + (citas.size() == 1 ? " cita" : " citas");
            showFeedback(message + count + " · " + date, false);
            if (selectedId != null) {
                selectAppointment(citas, selectedId);
            }
        });
    }

    private void selectAppointment(List<Cita> citas, long id) {
        for (int row = 0; row < citas.size(); row++) {
            if (citas.get(row).id() == id) {
                int visibleRow = table.convertRowIndexToView(row);
                table.setRowSelectionInterval(visibleRow, visibleRow);
                table.scrollRectToVisible(table.getCellRect(visibleRow, 0, true));
                return;
            }
        }
    }

    private void changeStatus(EstadoCita destination) {
        int row = selectedModelRow();
        if (busy || !matchesLoadedDate() || row < 0) {
            return;
        }
        Cita cita = model.getCita(row);
        if (!cita.estado().permite(destination)) {
            return;
        }
        if (destination == EstadoCita.CANCELADA && JOptionPane.showConfirmDialog(this,
                "¿Cancelar la cita de las " + cita.hora() + " del " + cita.fecha() + "?",
                "Cancelar cita", JOptionPane.YES_NO_OPTION, JOptionPane.WARNING_MESSAGE) != JOptionPane.YES_OPTION) {
            return;
        }

        runRequest("Guardando cambio…", "", () -> client.cambiarEstado(cita.id(), destination, session), actualizada -> {
            model.updateCita(row, actualizada);
            showFeedback("Cita " + actualizada.estado().name().toLowerCase(Locale.ROOT) + " · "
                    + actualizada.hora() + " · " + actualizada.fecha(), false);
        });
    }

    private <T> void runRequest(String pending, String resultPrefix, Callable<T> request, Consumer<T> onSuccess) {
        busy = true;
        showFeedback(resultPrefix + pending, false);
        updateControls();
        new SwingWorker<T, Void>() {
            @Override
            protected T doInBackground() throws Exception {
                return request.call();
            }

            @Override
            protected void done() {
                try {
                    onSuccess.accept(get());
                } catch (ExecutionException exception) {
                    loadedDate = null;
                    Throwable cause = exception.getCause();
                    showFeedback(resultPrefix + (cause instanceof AgendaException
                            ? cause.getMessage() : "No se completó la operación. Vuelve a consultar."), true);
                } catch (InterruptedException exception) {
                    loadedDate = null;
                    Thread.currentThread().interrupt();
                    showFeedback(resultPrefix + "La operación se interrumpió. Vuelve a consultar.", true);
                } finally {
                    busy = false;
                    updateControls();
                }
            }
        }.execute();
    }

    private void updateControls() {
        searchButton.setEnabled(!busy);
        todayButton.setEnabled(!busy);
        newAppointmentButton.setEnabled(!busy);
        dateField.setEnabled(!busy);
        logoutButton.setEnabled(!busy);
        table.setEnabled(!busy);
        int row = selectedModelRow();
        Cita selected = !busy && matchesLoadedDate() && row >= 0 ? model.getCita(row) : null;
        confirmButton.setEnabled(selected != null && selected.estado().permite(EstadoCita.CONFIRMADA));
        attendButton.setEnabled(selected != null && selected.estado().permite(EstadoCita.ATENDIDA));
        cancelButton.setEnabled(selected != null && selected.estado().permite(EstadoCita.CANCELADA));
    }

    private boolean matchesLoadedDate() {
        return loadedDate != null && loadedDate.toString().equals(dateField.getText().strip());
    }

    private int selectedModelRow() {
        int viewRow = table.getSelectedRow();
        return viewRow < 0 || viewRow >= table.getRowCount() ? -1 : table.convertRowIndexToModel(viewRow);
    }

    private void showFeedback(String text, boolean error) {
        feedback.setForeground(error ? ACCENT : MUTED);
        feedback.setText(text);
    }

    private static final class CitasTableModel extends AbstractTableModel {
        private static final String[] COLUMNS = {"Hora", "Cliente", "Barbero", "Servicio", "Estado"};
        private final List<Cita> rows = new ArrayList<>();

        void setCitas(List<Cita> citas) {
            rows.clear();
            rows.addAll(citas);
            fireTableDataChanged();
        }

        void updateCita(int row, Cita cita) {
            rows.set(row, cita);
            fireTableRowsUpdated(row, row);
        }

        Cita getCita(int row) {
            return rows.get(row);
        }

        @Override
        public int getRowCount() {
            return rows.size();
        }

        @Override
        public int getColumnCount() {
            return COLUMNS.length;
        }

        @Override
        public String getColumnName(int column) {
            return COLUMNS[column];
        }

        @Override
        public Object getValueAt(int row, int column) {
            Cita cita = rows.get(row);
            return switch (column) {
                case 0 -> cita.hora();
                case 1 -> cita.clienteNombre();
                case 2 -> cita.barberoNombre();
                case 3 -> cita.servicioNombre();
                case 4 -> cita.estado().name();
                default -> throw new IndexOutOfBoundsException(column);
            };
        }
    }
}
