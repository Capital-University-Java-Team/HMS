package com.hms.ui.appointments;

import com.hms.controllers.AppointmentController;
import com.hms.domain.Appointment;
import com.hms.domain.Doctor;
import com.hms.domain.DomainException;
import com.hms.domain.Patient;
import com.hms.domain.Role;
import com.hms.domain.User;
import com.hms.storage.AppointmentRepository;
import com.hms.storage.UserRepository;
import com.hms.ui.shell.DateField;
import com.hms.ui.shell.ListTableModel;
import com.hms.ui.shell.UiUtil;

import javax.swing.*;
import javax.swing.event.ListSelectionEvent;
import javax.swing.table.TableColumn;
import javax.swing.RowSorter;
import javax.swing.SortOrder;
import java.awt.*;
import java.text.ParseException;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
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
    private final Map<String, String> idToName = new HashMap<>();
    private final DateTimeFormatter dateTimeFormat = DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm");

    private ListTableModel<Appointment> tableModel;
    private JTable tblAppointments;
    private JPanel pnlForm;
    private JComboBox<Doctor> cmbDoctor;
    private JComboBox<Patient> cmbPatient;
    private DateField txtDate;
    private JSpinner spnHour;
    private JButton btnSchedule;
    private JButton btnReschedule;
    private JButton btnCancel;
    private JButton btnComplete;
    private JLabel lblStatus;
    private JLabel lblPatientHint;

    public AppointmentsView(User user, AppointmentController ctrl,
                            AppointmentRepository apptRepo, UserRepository userRepo) {
        this.user = user;
        this.ctrl = ctrl;
        this.apptRepo = apptRepo;
        this.userRepo = userRepo;
        initComponents();
        setUpTableModel();
        applyRoleRules();
        refresh();
    }

    private void initComponents() {
        setLayout(new BorderLayout(0, 8));
        tableModel = new ListTableModel<Appointment>()
                .column("ID", Appointment::getId)
                .column("Patient", a -> displayName(a.getPatientId()))
                .column("Doctor", a -> displayName(a.getDoctorId()))
                .column("Date & Time", a -> a.getDateTime().format(dateTimeFormat))
                .column("Status", a -> a.getStatus().name());
        tblAppointments = UiUtil.table(tableModel, 100, 190, 190, 170, 110);
        tblAppointments.setSelectionMode(ListSelectionModel.SINGLE_SELECTION);
        tblAppointments.getSelectionModel().addListSelectionListener(this::selectionChanged);
        JScrollPane scrollPane = new JScrollPane(tblAppointments);
        scrollPane.setBorder(BorderFactory.createEmptyBorder(10, 10, 10, 10));
        add(scrollPane, BorderLayout.CENTER);

        pnlForm = new JPanel(new BorderLayout(8, 8));
        pnlForm.setBorder(BorderFactory.createCompoundBorder(
                BorderFactory.createTitledBorder("Schedule / manage appointments"),
                BorderFactory.createEmptyBorder(8, 8, 8, 8)));
        cmbDoctor = new JComboBox<>();
        cmbPatient = new JComboBox<>();
        cmbDoctor.setRenderer(UiUtil.renderer((Doctor d) -> d.getName() + " (" + d.getId() + ") - " + d.getSpeciality()));
        cmbPatient.setRenderer(UiUtil.renderer((Patient p) -> p.getName() + " (" + p.getId() + ")"));
        txtDate = new DateField();
        spnHour = new JSpinner(new SpinnerNumberModel(9, 0, 23, 1));
        btnSchedule = UiUtil.primary(new JButton("Schedule New"));
        btnReschedule = new JButton("Reschedule Selected");
        btnCancel = UiUtil.danger(new JButton("Cancel Selected"));
        btnComplete = new JButton("Mark Completed");
        lblStatus = new JLabel(" ");
        lblPatientHint = new JLabel("You can view your appointments here. Contact reception to book or change one.");
        lblPatientHint.setForeground(UiUtil.MUTED);
        lblPatientHint.setBorder(BorderFactory.createEmptyBorder(0, 16, 10, 10));

        JPanel fields = new JPanel(new GridBagLayout());
        GridBagConstraints c = new GridBagConstraints();
        c.insets = new Insets(4, 6, 4, 12);
        c.anchor = GridBagConstraints.WEST;
        c.gridx = 0; c.gridy = 0; fields.add(new JLabel("Doctor"), c);
        c.gridx = 1; c.fill = GridBagConstraints.HORIZONTAL; c.weightx = 1; fields.add(cmbDoctor, c);
        c.gridx = 2; c.fill = GridBagConstraints.NONE; c.weightx = 0; fields.add(new JLabel("Date"), c);
        c.gridx = 3; c.fill = GridBagConstraints.HORIZONTAL; c.weightx = 0.7; fields.add(txtDate, c);
        c.gridx = 0; c.gridy = 1; c.fill = GridBagConstraints.NONE; c.weightx = 0; fields.add(new JLabel("Patient"), c);
        c.gridx = 1; c.fill = GridBagConstraints.HORIZONTAL; c.weightx = 1; fields.add(cmbPatient, c);
        c.gridx = 2; c.fill = GridBagConstraints.NONE; c.weightx = 0; fields.add(new JLabel("Hour (0-23)"), c);
        c.gridx = 3; c.fill = GridBagConstraints.HORIZONTAL; c.weightx = 0.7; fields.add(spnHour, c);

        JPanel actions = new JPanel(new FlowLayout(FlowLayout.LEFT, 8, 4));
        actions.add(btnSchedule); actions.add(btnReschedule); actions.add(btnCancel); actions.add(btnComplete);
        JPanel bottom = new JPanel(new BorderLayout(0, 5));
        bottom.add(actions, BorderLayout.NORTH); bottom.add(lblStatus, BorderLayout.SOUTH);
        pnlForm.add(fields, BorderLayout.CENTER); pnlForm.add(bottom, BorderLayout.SOUTH);
        add(pnlForm, BorderLayout.SOUTH);

        btnSchedule.addActionListener(e -> scheduleAppointment());
        btnReschedule.addActionListener(e -> rescheduleAppointment());
        btnCancel.addActionListener(e -> cancelAppointment());
        btnComplete.addActionListener(e -> completeAppointment());
        updateSelectionButtons();
    }

    private void setUpTableModel() {
        TableColumn statusColumn = tblAppointments.getColumnModel().getColumn(4);
        statusColumn.setCellRenderer(UiUtil.statusRenderer());
    }

    private void applyRoleRules() {
        if (user.getRole() == Role.PATIENT) {
            pnlForm.setVisible(false);
            add(lblPatientHint, BorderLayout.SOUTH);
        } else if (user.getRole() == Role.DOCTOR) {
            cmbDoctor.setEnabled(false);
            btnComplete.setVisible(true);
        } else {
            btnComplete.setVisible(false);
        }
    }

    public final void refresh() {
        List<User> users = userRepo.findAll();
        idToName.clear();
        for (User u : users) idToName.put(u.getId(), u.getName());

        List<Appointment> appointments;
        if (user.getRole() == Role.PATIENT) {
            appointments = apptRepo.findAll().stream().filter(a -> a.getPatientId().equals(user.getId()))
                    .collect(Collectors.toCollection(ArrayList::new));
        } else if (user.getRole() == Role.DOCTOR) {
            appointments = new ArrayList<>(apptRepo.findByDoctorId(user.getId()));
        } else {
            appointments = new ArrayList<>(apptRepo.findAll());
        }
        appointments.sort(Comparator.comparing(Appointment::getDateTime));
        tableModel.setRows(appointments);

        if (user.getRole() != Role.PATIENT) {
            List<Doctor> doctors = users.stream().filter(Doctor.class::isInstance).map(Doctor.class::cast).collect(Collectors.toList());
            List<Patient> patients = users.stream().filter(Patient.class::isInstance).map(Patient.class::cast).collect(Collectors.toList());
            UiUtil.setItems(cmbDoctor, doctors);
            UiUtil.setItems(cmbPatient, patients);
            if (user.getRole() == Role.DOCTOR) {
                for (Doctor doctor : doctors) if (doctor.getId().equals(user.getId())) { cmbDoctor.setSelectedItem(doctor); break; }
            }
        }
        if (tblAppointments.getRowSorter() != null) {
            tblAppointments.getRowSorter().setSortKeys(List.of(new RowSorter.SortKey(3, SortOrder.ASCENDING)));
        }
        updateSelectionButtons();
    }

    private String displayName(String id) {
        String name = idToName.get(id);
        return name == null ? id : name + " (" + id + ")";
    }

    private void selectionChanged(ListSelectionEvent event) {
        if (!event.getValueIsAdjusting()) updateSelectionButtons();
    }

    private void updateSelectionButtons() {
        boolean selected = tblAppointments != null && tblAppointments.getSelectedRow() >= 0;
        if (btnReschedule != null) btnReschedule.setEnabled(selected);
        if (btnCancel != null) btnCancel.setEnabled(selected);
        if (btnComplete != null) btnComplete.setEnabled(selected);
    }

    private Appointment selectedAppointment() { return tableModel.selected(tblAppointments); }

    private Integer readHour() throws ParseException {
        spnHour.commitEdit();
        return (Integer) spnHour.getValue();
    }

    private void scheduleAppointment() {
        try {
            Integer hour = readHour();
            ctrl.scheduleNewAppointment(UiUtil.selected(cmbDoctor), UiUtil.selected(cmbPatient), txtDate.getDate(), hour);
            showStatus(ctrl.getStatusMessage(), ctrl.isError());
        } catch (ParseException e) { showStatus("Please enter a valid hour.", true); }
        catch (DomainException e) { showStatus(e.getMessage(), true); }
        finally { refresh(); }
    }

    private void rescheduleAppointment() {
        try {
            Integer hour = readHour();
            ctrl.rescheduleAppointment(selectedAppointment(), txtDate.getDate(), hour);
            showStatus(ctrl.getStatusMessage(), ctrl.isError());
        } catch (ParseException e) { showStatus("Please enter a valid hour.", true); }
        catch (DomainException e) { showStatus(e.getMessage(), true); }
        finally { refresh(); }
    }

    private void cancelAppointment() {
        Appointment selected = selectedAppointment();
        if (selected == null || !UiUtil.confirm(this, "Cancel the selected appointment?")) return;
        try {
            ctrl.cancelAppointment(selected);
            showStatus(ctrl.getStatusMessage(), ctrl.isError());
        } catch (DomainException e) { showStatus(e.getMessage(), true); }
        finally { refresh(); }
    }

    private void completeAppointment() {
        try {
            ctrl.completeAppointment(selectedAppointment());
            showStatus(ctrl.getStatusMessage(), ctrl.isError());
        } catch (DomainException e) { showStatus(e.getMessage(), true); }
        finally { refresh(); }
    }

    private void showStatus(String message, boolean error) { UiUtil.showStatus(lblStatus, message, error); }
}
