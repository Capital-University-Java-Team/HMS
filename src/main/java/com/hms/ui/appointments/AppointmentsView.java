package com.hms.ui.appointments;

import com.hms.controllers.AppointmentController;
import com.hms.domain.*;
import com.hms.storage.AppointmentRepository;
import com.hms.storage.UserRepository;
import com.hms.ui.shell.DateField;
import com.hms.ui.shell.ListTableModel;
import com.hms.ui.shell.UiUtil;

import javax.swing.*;
import java.awt.*;
import java.text.ParseException;
import java.util.Comparator;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;

public class AppointmentsView extends JPanel {

    private final User user;
    private final AppointmentController ctrl;
    private final AppointmentRepository apptRepo;
    private final UserRepository userRepo;

    private final ListTableModel<Appointment> model = new ListTableModel<>();
    private JTable table;
    private final JComboBox<Doctor> doctorBox = new JComboBox<>();
    private final JComboBox<Patient> patientBox = new JComboBox<>();
    private final DateField date = new DateField();
    private final JSpinner hour = new JSpinner(new SpinnerNumberModel(9, 0, 23, 1));
    private final JLabel status = new JLabel(" ");

    private JButton reschedule, cancel, complete;
    private Map<String, String> names = new HashMap<>();

    public AppointmentsView(User user, AppointmentController ctrl,
                            AppointmentRepository apptRepo, UserRepository userRepo) {
        super(new BorderLayout());
        this.user = user;
        this.ctrl = ctrl;
        this.apptRepo = apptRepo;
        this.userRepo = userRepo;

        model.column("ID", Appointment::getId)
                .column("Patient", a -> label(a.getPatientId()))
                .column("Doctor", a -> label(a.getDoctorId()))
                .column("Date & Time", a -> a.getDateTime().toString().replace('T', ' '))
                .column("Status", a -> a.getStatus().name());
        table = UiUtil.table(model, 90, 200, 200, 160, 110);
        table.getColumnModel().getColumn(4).setCellRenderer(UiUtil.statusRenderer());
        add(UiUtil.tableWrap(table, 10), BorderLayout.CENTER);

        if (user.getRole() != Role.PATIENT) {
            add(buildForm(), BorderLayout.SOUTH);
        } else {
            JLabel hint = new JLabel("You can view your appointments here. Contact reception to book or change one.");
            hint.setForeground(UiUtil.MUTED);
            hint.setBorder(BorderFactory.createEmptyBorder(0, 10, 10, 10));
            add(hint, BorderLayout.SOUTH);
        }
        refresh();
        UiUtil.onShown(this, this::refresh);   // reload doctors, patients and appointments when the tab is opened
    }

    private String label(String userId) {
        String n = names.get(userId);
        return n == null ? userId : n + " (" + userId + ")";
    }

    private JPanel buildForm() {
        doctorBox.setRenderer(UiUtil.<Doctor>renderer(d -> d.getName() + " (" + d.getId() + ") - " + d.getSpeciality()));
        patientBox.setRenderer(UiUtil.<Patient>renderer(p -> p.getName() + " (" + p.getId() + ")"));
        doctorBox.setPreferredSize(new Dimension(320, doctorBox.getPreferredSize().height));
        patientBox.setPreferredSize(new Dimension(320, patientBox.getPreferredSize().height));

        JButton schedule = UiUtil.primary(new JButton("Schedule New"));
        reschedule = new JButton("Reschedule Selected");
        cancel = UiUtil.danger(new JButton("Cancel Selected"));
        complete = new JButton("Mark Completed");

        schedule.addActionListener(e -> act(() -> ctrl.scheduleNewAppointment(
                UiUtil.selected(doctorBox), UiUtil.selected(patientBox), date.getDate(), hourValue())));
        reschedule.addActionListener(e -> act(() -> ctrl.rescheduleAppointment(
                model.selected(table), date.getDate(), hourValue())));
        cancel.addActionListener(e -> {
            if (model.selected(table) != null
                    && !UiUtil.confirm(this, "Cancel the selected appointment?")) return;
            act(() -> ctrl.cancelAppointment(model.selected(table)));
        });
        complete.addActionListener(e -> act(() -> ctrl.completeAppointment(model.selected(table))));

        // buttons that need a selected row
        table.getSelectionModel().addListSelectionListener(e -> {
            if (!e.getValueIsAdjusting()) updateButtons();
        });
        updateButtons();

        JPanel buttons = UiUtil.hbox(8, schedule, reschedule, cancel);
        if (user.getRole() == Role.DOCTOR) buttons.add(complete, buttons.getComponentCount() - 1);

        JPanel g = UiUtil.form();
        UiUtil.addRow(g, 0, "Doctor", doctorBox);
        UiUtil.addRow(g, 1, "Patient", patientBox);
        UiUtil.addRow(g, 2, "Date", date);
        UiUtil.addRow(g, 3, "Hour (0-23)", hour);

        JPanel box = UiUtil.formPanel();
        box.add(UiUtil.vbox(8, UiUtil.sectionTitle("Schedule / manage appointments"), g, buttons, status));
        return box;
    }

    private void updateButtons() {
        boolean has = model.selected(table) != null;
        reschedule.setEnabled(has);
        cancel.setEnabled(has);
        complete.setEnabled(has);
    }

    private Integer hourValue() {
        try { hour.commitEdit(); } catch (ParseException ignored) { }
        return (Integer) hour.getValue();
    }

    /** Runs a controller call; shows the controller's message, or a form-parsing error. */
    private void act(Runnable action) {
        try {
            action.run();
            UiUtil.showStatus(status, ctrl.getStatusMessage(), ctrl.isError());
        } catch (DomainException ex) {
            UiUtil.showStatus(status, ex.getMessage(), true);
        }
        refresh();
    }

    private void refresh() {
        List<User> users = userRepo.findAll();
        names = users.stream().collect(Collectors.toMap(User::getId, User::getName, (a, b) -> a));

        List<Appointment> list = switch (user.getRole()) {
            case PATIENT -> apptRepo.findAll().stream()
                    .filter(a -> a.getPatientId().equals(user.getId())).toList();
            case DOCTOR -> apptRepo.findByDoctorId(user.getId());
            default -> apptRepo.findAll();
        };
        model.setRows(list.stream().sorted(Comparator.comparing(Appointment::getDateTime)).toList());

        if (user.getRole() != Role.PATIENT) {
            List<Doctor> doctors = users.stream().filter(u -> u instanceof Doctor).map(u -> (Doctor) u).toList();
            UiUtil.setItems(doctorBox, doctors);
            UiUtil.setItems(patientBox,
                    users.stream().filter(u -> u instanceof Patient).map(u -> (Patient) u).toList());
            if (user.getRole() == Role.DOCTOR) {
                doctors.stream().filter(d -> d.getId().equals(user.getId())).findFirst()
                        .ifPresent(doctorBox::setSelectedItem);
                doctorBox.setEnabled(false);
            }
        }
    }
}

