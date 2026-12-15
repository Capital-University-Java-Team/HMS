package com.hms.ui.admin;

import com.hms.controllers.AdminController;
import com.hms.domain.*;
import com.hms.ui.shell.DateField;
import com.hms.ui.shell.ListTableModel;
import com.hms.ui.shell.UiUtil;

import javax.swing.*;
import java.awt.*;
import java.util.Arrays;

public class AdminView extends JTabbedPane {

    public AdminView(AdminController admin) {
        addTab("Users", new UsersPane(admin));
        addTab("Departments", new DepartmentsPane(admin));
        addTab("Reports", new ReportsPane(admin));
    }

    // ===================================================== USERS
    private static class UsersPane extends JPanel {
        private final AdminController admin;
        private final ListTableModel<User> model = new ListTableModel<>();
        private final JTable table;
        private final JTextField search = new JTextField();
        private final JComboBox<Role> role = new JComboBox<>(Role.values());
        private final JTextField id = new JTextField(20), name = new JTextField(20),
                phone = new JTextField(20), speciality = new JTextField(20);
        private final JPasswordField password = new JPasswordField(20);
        private final JLabel status = new JLabel(" ");

        UsersPane(AdminController admin) {
            super(new BorderLayout());
            this.admin = admin;

            add(UiUtil.searchBar(search, "Search by name or ID", this::refresh), BorderLayout.NORTH);

            model.column("ID", User::getId)
                    .column("Name", User::getName)
                    .column("Role", u -> u.getRole().name())
                    .column("Phone", u -> u.getPhone() == null ? "" : u.getPhone())
                    .column("Speciality", u -> u instanceof Doctor d ? d.getSpeciality() : "")
                    .column("Dept", u -> u instanceof Doctor d && d.getDepartmentId() != null
                            ? d.getDepartmentId() : "");
            table = UiUtil.table(model, 100, 200, 100, 130, 150, 90);
            add(UiUtil.tableWrap(table, 0), BorderLayout.CENTER);

            table.getSelectionModel().addListSelectionListener(e -> {
                if (e.getValueIsAdjusting()) return;
                User u = model.selected(table);
                if (u == null) return;
                role.setSelectedItem(u.getRole());
                id.setText(u.getId());
                name.setText(u.getName());
                phone.setText(u.getPhone() == null ? "" : u.getPhone());
                password.setText("");
                speciality.setText(u instanceof Doctor d ? d.getSpeciality() : "");
            });
            role.setSelectedIndex(-1);
            role.addActionListener(e -> speciality.setEnabled(UiUtil.selected(role) == Role.DOCTOR));
            speciality.setEnabled(false);
            password.putClientProperty("JTextField.placeholderText", "Required for create AND update");

            JButton create = UiUtil.primary(new JButton("Create"));
            JButton update = new JButton("Update");
            JButton delete = UiUtil.danger(new JButton("Delete"));
            JButton clear = new JButton("Clear form");

            create.addActionListener(e -> {
                admin.createUser(UiUtil.selected(role), id.getText(), name.getText(), phone.getText(),
                        new String(password.getPassword()), speciality.getText());
                done();
            });
            update.addActionListener(e -> {
                admin.updateUser(UiUtil.selected(role), id.getText(), name.getText(), phone.getText(),
                        new String(password.getPassword()), speciality.getText());
                done();
            });
            delete.addActionListener(e -> {
                User sel = model.selected(table);
                String target = sel != null ? sel.getId() : id.getText();
                if (UiUtil.confirm(this, "Delete user '" + target + "'?")) {
                    admin.deleteUser(target);
                    done();
                }
            });
            clear.addActionListener(e -> {
                table.clearSelection();
                role.setSelectedIndex(-1);
                id.setText(""); name.setText(""); phone.setText("");
                password.setText(""); speciality.setText("");
            });

            JPanel g = UiUtil.form();
            UiUtil.addRow(g, 0, "Role", role);
            UiUtil.addRow(g, 1, "ID", id);
            UiUtil.addRow(g, 2, "Name", name);
            UiUtil.addRow(g, 3, "Phone", phone);
            UiUtil.addRow(g, 4, "Password", password);
            UiUtil.addRow(g, 5, "Speciality", speciality);

            JPanel box = UiUtil.formPanel();
            box.add(UiUtil.vbox(8, UiUtil.sectionTitle("User details"), g,
                    UiUtil.hbox(8, create, update, delete, clear), status));
            add(box, BorderLayout.SOUTH);
            refresh();
            UiUtil.onShown(this, this::refresh);
        }

        private void done() {
            UiUtil.showStatus(status, admin.getStatusMessage(), admin.isError());
            refresh();
        }

        private void refresh() {
            model.setRows(admin.searchUsers(search.getText()));
        }
    }

    // ===================================================== DEPARTMENTS
    private static class DepartmentsPane extends JPanel {
        private final AdminController admin;
        private final ListTableModel<Department> model = new ListTableModel<>();
        private final JTable table;
        private final JTextField search = new JTextField();
        private final JTextField id = new JTextField(20), name = new JTextField(20),
                speciality = new JTextField(20);
        private final JComboBox<Doctor> doctorBox = new JComboBox<>();
        private final JComboBox<Department> deptBox = new JComboBox<>();
        private final JLabel status = new JLabel(" ");

        DepartmentsPane(AdminController admin) {
            super(new BorderLayout());
            this.admin = admin;

            add(UiUtil.searchBar(search, "Search by name or ID", this::refresh), BorderLayout.NORTH);

            model.column("ID", Department::getId)
                    .column("Name", Department::getName)
                    .column("Required speciality", Department::getRequiredSpeciality);
            table = UiUtil.table(model, 100, 220, 220);
            add(UiUtil.tableWrap(table, 0), BorderLayout.CENTER);

            table.getSelectionModel().addListSelectionListener(e -> {
                if (e.getValueIsAdjusting()) return;
                Department d = model.selected(table);
                if (d == null) return;
                id.setText(d.getId());
                name.setText(d.getName());
                speciality.setText(d.getRequiredSpeciality());
            });

            JButton create = UiUtil.primary(new JButton("Create"));
            JButton update = new JButton("Update");
            JButton delete = UiUtil.danger(new JButton("Delete"));
            create.addActionListener(e -> {
                admin.createDepartment(id.getText(), name.getText(), speciality.getText());
                done();
            });
            update.addActionListener(e -> {
                admin.updateDepartment(id.getText(), name.getText(), speciality.getText());
                done();
            });
            delete.addActionListener(e -> {
                if (UiUtil.confirm(this, "Delete department '" + id.getText() + "'?")) {
                    admin.deleteDepartment(id.getText());
                    done();
                }
            });

            JPanel g = UiUtil.form();
            UiUtil.addRow(g, 0, "ID", id);
            UiUtil.addRow(g, 1, "Name", name);
            UiUtil.addRow(g, 2, "Required speciality", speciality);

            // assign doctor
            doctorBox.setRenderer(UiUtil.<Doctor>renderer(d -> d.getName() + " (" + d.getId() + ") - " + d.getSpeciality()));
            deptBox.setRenderer(UiUtil.<Department>renderer(Department::toString));
            doctorBox.setPreferredSize(new Dimension(280, doctorBox.getPreferredSize().height));
            deptBox.setPreferredSize(new Dimension(280, deptBox.getPreferredSize().height));
            JButton assign = new JButton("Assign doctor to department");
            assign.addActionListener(e -> {
                Doctor d = UiUtil.selected(doctorBox);
                Department dept = UiUtil.selected(deptBox);
                admin.assignDoctorToDepartment(d == null ? null : d.getId(), dept == null ? null : dept.getId());
                done();
            });
            JPanel assignRow = UiUtil.hbox(8, new JLabel("Doctor"), doctorBox,
                    new JLabel("Department"), deptBox, assign);

            JPanel box = UiUtil.formPanel();
            box.add(UiUtil.vbox(8, UiUtil.sectionTitle("Department details"), g,
                    UiUtil.hbox(8, create, update, delete),
                    new JSeparator(), UiUtil.sectionTitle("Assign doctor"), assignRow, status));
            add(box, BorderLayout.SOUTH);
            refresh();
            UiUtil.onShown(this, this::refresh);
        }

        private void done() {
            UiUtil.showStatus(status, admin.getStatusMessage(), admin.isError());
            refresh();
        }

        private void refresh() {
            model.setRows(admin.searchDepartments(search.getText()));
            UiUtil.setItems(doctorBox, admin.getAllDoctors());
            UiUtil.setItems(deptBox, admin.searchDepartments(null));
        }
    }

    // ===================================================== REPORTS
    private static class ReportsPane extends JPanel {
        private final AdminController admin;
        private final JComboBox<Report.Type> type = new JComboBox<>(Report.Type.values());
        private final JTextField doctorId = new JTextField(20);
        private final JComboBox<String> statusBox = new JComboBox<>();
        private final DateField from = new DateField(), to = new DateField();
        private final JTextField patientQuery = new JTextField(30);
        private final JTextArea output = new JTextArea();
        private final JLabel status = new JLabel(" ");
        private final JPanel apptFilters = UiUtil.form();
        private final JPanel recFilters = UiUtil.form();

        ReportsPane(AdminController admin) {
            super(new BorderLayout());
            this.admin = admin;

            statusBox.addItem("Any");
            Arrays.stream(AppointmentStatus.values()).forEach(s -> statusBox.addItem(s.name()));
            doctorId.putClientProperty("JTextField.placeholderText", "blank = all doctors");
            patientQuery.putClientProperty("JTextField.placeholderText", "patient ID or diagnosis (blank = all)");
            type.setSelectedItem(Report.Type.APPOINTMENTS);

            UiUtil.addRow(apptFilters, 0, "Doctor ID", doctorId);
            UiUtil.addRow(apptFilters, 1, "Status", statusBox);
            UiUtil.addRow(apptFilters, 2, "From", from);
            UiUtil.addRow(apptFilters, 3, "To", to);
            UiUtil.addRow(recFilters, 0, "Filter", patientQuery);

            type.addActionListener(e -> toggle());
            toggle();

            JButton generate = UiUtil.primary(new JButton("Generate report"));
            generate.addActionListener(e -> generate());

            JPanel top = UiUtil.vbox(8, UiUtil.hbox(8, new JLabel("Report type"), type),
                    apptFilters, recFilters, generate, status);
            top.setBorder(BorderFactory.createEmptyBorder(10, 10, 10, 10));
            add(top, BorderLayout.NORTH);

            output.setEditable(false);
            output.setFont(new Font(Font.MONOSPACED, Font.PLAIN, 12));
            JScrollPane sp = new JScrollPane(output);
            sp.setBorder(BorderFactory.createLineBorder(UiUtil.BORDER));
            JPanel wrap = new JPanel(new BorderLayout());
            wrap.setBorder(BorderFactory.createEmptyBorder(0, 10, 10, 10));
            wrap.add(sp, BorderLayout.CENTER);
            add(wrap, BorderLayout.CENTER);
        }

        private void toggle() {
            Report.Type t = UiUtil.selected(type);
            apptFilters.setVisible(t == Report.Type.APPOINTMENTS);
            recFilters.setVisible(t == Report.Type.PATIENT_RECORDS);
            revalidate();
            repaint();
        }

        private void generate() {
            Report.Type t = UiUtil.selected(type);
            if (t == null) {
                UiUtil.showStatus(status, "Choose a report type.", true);
                return;
            }
            try {
                Report r = switch (t) {
                    case APPOINTMENTS -> {
                        String s = UiUtil.selected(statusBox);
                        yield admin.generateAppointmentReport(doctorId.getText(),
                                "Any".equals(s) ? null : AppointmentStatus.valueOf(s),
                                from.getDate(), to.getDate());
                    }
                    case DOCTOR_WORKLOAD -> admin.generateDoctorWorkloadReport();
                    case PATIENT_RECORDS -> admin.generatePatientRecordsReport(patientQuery.getText());
                };
                UiUtil.showStatus(status, admin.getStatusMessage(), admin.isError());
                output.setText(r == null ? "" : r.formatText());
                output.setCaretPosition(0);
            } catch (DomainException ex) {
                UiUtil.showStatus(status, ex.getMessage(), true);
            }
        }
    }
}

