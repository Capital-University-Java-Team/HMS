
package com.hms.ui.admin;

import com.hms.controllers.AdminController;
import com.hms.domain.*;
import com.hms.ui.shell.DateField;
import com.hms.ui.shell.UiUtil;

import javax.swing.*;
import java.awt.*;

public class ReportsPanel extends JPanel {

    private final AdminController admin;

    private final JComboBox<Report.Type> cmbType =
            new JComboBox<>(Report.Type.values());

    private final JTextField txtDoctorId = new JTextField(12);
    private final JComboBox<String> cmbStatus = new JComboBox<>(
            new String[]{"Any", "SCHEDULED", "COMPLETED", "CANCELED"});

    private final DateField dateFrom = new DateField();
    private final DateField dateTo = new DateField();

    private final JTextField txtPatientQuery = new JTextField(15);

    private final JTextArea txtOutput = new JTextArea();
    private final JLabel lblStatus = new JLabel(" ");

    private final JPanel filters = new JPanel(new GridBagLayout());

    public ReportsPanel(AdminController admin) {
        super(new BorderLayout(10, 10));
        this.admin = admin;

        buildUI();
        updateFilters();
    }

    private void buildUI() {
        setBorder(BorderFactory.createEmptyBorder(12, 12, 12, 12));

        // Report type selector
        JPanel top = new JPanel(new FlowLayout(FlowLayout.LEFT));
        top.add(new JLabel("Report Type:"));
        top.add(cmbType);

        cmbType.addActionListener(e -> updateFilters());

        add(top, BorderLayout.NORTH);

        // Filters
        filters.setBorder(BorderFactory.createTitledBorder("Report Filters"));
        add(filters, BorderLayout.CENTER);

        // Output area
        txtOutput.setEditable(false);
        txtOutput.setFont(new Font(Font.MONOSPACED, Font.PLAIN, 13));
        txtOutput.setLineWrap(false);
        txtOutput.setMargin(new Insets(10, 10, 10, 10));

        JScrollPane outputScroll = new JScrollPane(txtOutput);
        outputScroll.setBorder(BorderFactory.createTitledBorder("Generated Report"));

        // Buttons and status
        JButton btnGenerate = new JButton("Generate Report");
        JButton btnClear = new JButton("Clear");

        btnGenerate.addActionListener(e -> generateReport());
        btnClear.addActionListener(e -> {
            txtOutput.setText("");
            lblStatus.setText(" ");
        });

        JPanel buttons = new JPanel(new FlowLayout(FlowLayout.LEFT));
        buttons.add(btnGenerate);
        buttons.add(btnClear);

        JPanel bottom = new JPanel(new BorderLayout(5, 5));
        bottom.add(outputScroll, BorderLayout.CENTER);
        bottom.add(buttons, BorderLayout.SOUTH);

        JPanel main = new JPanel(new BorderLayout(5, 5));
        main.add(filters, BorderLayout.NORTH);
        main.add(bottom, BorderLayout.CENTER);
        main.add(lblStatus, BorderLayout.SOUTH);

        remove(filters);
        add(main, BorderLayout.CENTER);
    }

    private void updateFilters() {
        filters.removeAll();

        Report.Type type = (Report.Type) cmbType.getSelectedItem();

        if (type == Report.Type.APPOINTMENTS) {
            addRow(0, "Doctor ID:", txtDoctorId);
            addRow(1, "Status:", cmbStatus);
            addRow(2, "From Date:", dateFrom);
            addRow(3, "To Date:", dateTo);

        } else if (type == Report.Type.PATIENT_RECORDS) {
            addRow(0, "Patient ID / Diagnosis:", txtPatientQuery);
        }

        filters.revalidate();
        filters.repaint();
    }

    private void addRow(int row, String label, JComponent field) {
        GridBagConstraints c = new GridBagConstraints();
        c.insets = new Insets(5, 8, 5, 8);
        c.gridy = row;

        c.gridx = 0;
        c.anchor = GridBagConstraints.WEST;
        filters.add(new JLabel(label), c);

        c.gridx = 1;
        c.weightx = 1;
        c.fill = GridBagConstraints.HORIZONTAL;
        filters.add(field, c);
    }

    private void generateReport() {
        try {
            Report.Type type = (Report.Type) cmbType.getSelectedItem();
            Report report = null;

            if (type == Report.Type.APPOINTMENTS) {
                String doctorId = txtDoctorId.getText().trim();

                String selectedStatus = (String) cmbStatus.getSelectedItem();
                AppointmentStatus status = selectedStatus == null
                        || selectedStatus.equals("Any")
                        ? null : AppointmentStatus.valueOf(selectedStatus);

                report = admin.generateAppointmentReport(
                        doctorId.isEmpty() ? null : doctorId,
                        status,
                        dateFrom.getDate(),
                        dateTo.getDate()
                );

            } else if (type == Report.Type.DOCTOR_WORKLOAD) {
                report = admin.generateDoctorWorkloadReport();

            } else if (type == Report.Type.PATIENT_RECORDS) {
                report = admin.generatePatientRecordsReport(
                        txtPatientQuery.getText().trim()
                );
            }

            txtOutput.setText(report == null ? "" : report.formatText());
            txtOutput.setCaretPosition(0);

            showStatus();

        } catch (DomainException ex) {
            showError(ex.getMessage());
        }
    }

    private void showStatus() {
        UiUtil.showStatus(
                lblStatus,
                admin.getStatusMessage(),
                admin.isError()
        );
    }

    private void showError(String message) {
        UiUtil.showStatus(lblStatus, message, true);
    }
}
