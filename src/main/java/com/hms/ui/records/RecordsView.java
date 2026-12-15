package com.hms.ui.records;

import com.hms.controllers.MedicalRecordController;
import com.hms.domain.*;
import com.hms.storage.AppointmentRepository;
import com.hms.storage.UserRepository;
import com.hms.ui.shell.DateField;
import com.hms.ui.shell.ListTableModel;
import com.hms.ui.shell.UiUtil;

import javax.swing.*;
import java.awt.*;
import java.time.LocalDate;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.stream.Collectors;

public class RecordsView extends JPanel {

    private final User user;
    private final MedicalRecordController ctrl;
    private final AppointmentRepository apptRepo;
    private final UserRepository userRepo;

    private final ListTableModel<MedicalRecord> model = new ListTableModel<>();
    private final JTextField search = new JTextField();
    private final JComboBox<Appointment> apptBox = new JComboBox<>();
    private final DateField visitDate = new DateField();
    private final JTextArea symptoms = new JTextArea(3, 40);
    private final JTextArea diagnosis = new JTextArea(3, 40);
    private final JLabel status = new JLabel(" ");

    private Map<String, String> names = new HashMap<>();

    public RecordsView(User user, MedicalRecordController ctrl,
                       AppointmentRepository apptRepo, UserRepository userRepo) {
        super(new BorderLayout());
        this.user = user;
        this.ctrl = ctrl;
        this.apptRepo = apptRepo;
        this.userRepo = userRepo;

        add(UiUtil.searchBar(search, "Search by ID, patient, doctor, symptoms, or diagnosis", this::refresh),
                BorderLayout.NORTH);

        model.column("ID", MedicalRecord::getId)
                .column("Appt", MedicalRecord::getAppointmentId)
                .column("Patient", r -> label(r.getPatientId()))
                .column("Doctor", r -> label(r.getDoctorId()))
                .column("Visit Date", r -> r.getVisitDate() != null ? r.getVisitDate().toString() : "")
                .column("Symptoms", MedicalRecord::getSymptoms)
                .column("Diagnosis", MedicalRecord::getDiagnosis);

        JTable table = UiUtil.table(model, 80, 80, 160, 160, 110, 220, 220);
        add(UiUtil.tableWrap(table, 0), BorderLayout.CENTER);

        if (isDoctor()) {
            add(buildForm(), BorderLayout.SOUTH);
        }

        refresh();
        UiUtil.onShown(this, this::refresh);
    }

    private boolean isDoctor() {
        return user.getRole() == Role.DOCTOR;
    }

    private String label(String id) {
        String n = names.get(id);
        return n == null ? id : n + " (" + id + ")";
    }

    private JPanel buildForm() {
        apptBox.setRenderer(UiUtil.<Appointment>renderer(a ->
                a.getId() + " - " + label(a.getPatientId()) + " @ " + a.getDateTime().toString().replace('T', ' ')));
        apptBox.setPreferredSize(new Dimension(460, apptBox.getPreferredSize().height));

        // Automatically sync visitDate with the selected appointment's date
        apptBox.addActionListener(e -> {
            Appointment selected = UiUtil.selected(apptBox);
            if (selected != null && selected.getDateTime() != null) {
                visitDate.setDate(selected.getDateTime().toLocalDate());
            }
        });

        symptoms.setLineWrap(true);
        symptoms.setWrapStyleWord(true);
        diagnosis.setLineWrap(true);
        diagnosis.setWrapStyleWord(true);
        visitDate.setDate(LocalDate.now());

        JButton save = UiUtil.primary(new JButton("Save Consultation Record"));
        save.addActionListener(e -> {
            try {
                ctrl.saveConsultationRecord(
                        UiUtil.selected(apptBox),
                        visitDate.getDate(),
                        symptoms.getText(),
                        diagnosis.getText()
                );
                UiUtil.showStatus(status, ctrl.getStatusMessage(), ctrl.isError());
                if (!ctrl.isError()) {
                    symptoms.setText("");
                    diagnosis.setText("");
                    visitDate.setDate(LocalDate.now());
                    refresh();
                }
            } catch (DomainException ex) {
                UiUtil.showStatus(status, ex.getMessage(), true);
            }
        });

        JPanel g = UiUtil.form();
        UiUtil.addRow(g, 0, "Appointment", apptBox);
        UiUtil.addRow(g, 1, "Visit date", visitDate);
        UiUtil.addRow(g, 2, "Symptoms", new JScrollPane(symptoms));
        UiUtil.addRow(g, 3, "Diagnosis", new JScrollPane(diagnosis));

        JPanel box = UiUtil.formPanel();
        box.add(UiUtil.vbox(8, UiUtil.sectionTitle("New consultation record"), g, save, status));
        return box;
    }

    private void refresh() {
        names = userRepo.findAll().stream()
                .collect(Collectors.toMap(User::getId, User::getName, (a, b) -> a));

        List<MedicalRecord> records = ctrl.searchRecords(search.getText());
        model.setRows(records);

        if (isDoctor()) {
            // Find appointment IDs that already have a medical record
            Set<String> recordedApptIds = ctrl.searchRecords("").stream()
                    .map(MedicalRecord::getAppointmentId)
                    .collect(Collectors.toSet());

            List<Appointment> unrecordedAppts = apptRepo.findByDoctorId(user.getId()).stream()
                    .filter(a -> a.getStatus() != AppointmentStatus.CANCELED)
                    .filter(a -> !recordedApptIds.contains(a.getId()))
                    .toList();

            UiUtil.setItems(apptBox, unrecordedAppts);
        }
    }
}

