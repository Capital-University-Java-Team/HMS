
package com.hms.ui.admin;

import com.hms.controllers.AdminController;
import com.hms.domain.*;
import com.hms.ui.shell.ListTableModel;
import com.hms.ui.shell.UiUtil;

import javax.swing.*;
import java.awt.*;
import java.util.List;

public class DepartmentsPanel extends JPanel {

    private final AdminController admin;

    private final JTextField txtSearch = new JTextField(18);
    private final JTextField txtId = new JTextField(18);
    private final JTextField txtName = new JTextField(18);
    private final JTextField txtSpeciality = new JTextField(18);

    private final JComboBox<Doctor> cmbDoctor = new JComboBox<>();
    private final JComboBox<Department> cmbDepartment = new JComboBox<>();

    private final JLabel lblStatus = new JLabel(" ");

    private final ListTableModel<Department> model = new ListTableModel<>();
    private final JTable table;

    public DepartmentsPanel(AdminController admin) {
        super(new BorderLayout(10, 10));
        this.admin = admin;

        model.column("ID", Department::getId)
             .column("Name", Department::getName)
             .column("Required Speciality", Department::getRequiredSpeciality);

        table = UiUtil.table(model, 100, 180, 200);

        buildUI();
        refreshDepartments();
        refreshCombos();
    }

    private void buildUI() {
        setBorder(BorderFactory.createEmptyBorder(12, 12, 12, 12));

        // Search
        JButton btnSearch = new JButton("Search");
        JButton btnRefresh = new JButton("Refresh");

        btnSearch.addActionListener(e -> refreshDepartments());
        btnRefresh.addActionListener(e -> {
            txtSearch.setText("");
            refreshDepartments();
        });

        JPanel search = new JPanel(new FlowLayout(FlowLayout.LEFT));
        search.add(new JLabel("Search by ID or name:"));
        search.add(txtSearch);
        search.add(btnSearch);
        search.add(btnRefresh);

        add(search, BorderLayout.NORTH);

        // Table
        table.setSelectionMode(ListSelectionModel.SINGLE_SELECTION);
        table.getSelectionModel().addListSelectionListener(e -> {
            if (!e.getValueIsAdjusting()) loadSelectedDepartment();
        });

        add(new JScrollPane(table), BorderLayout.CENTER);

        // Department form
        JPanel form = new JPanel(new GridBagLayout());
        form.setBorder(BorderFactory.createTitledBorder("Department Details"));

        addRow(form, 0, "Department ID:", txtId);
        addRow(form, 1, "Department Name:", txtName);
        addRow(form, 2, "Required Speciality:", txtSpeciality);

        // Assignment section
        JPanel assignment = new JPanel(new GridBagLayout());
        assignment.setBorder(BorderFactory.createTitledBorder("Assign Doctor"));

        cmbDoctor.setRenderer(UiUtil.<Doctor>renderer(
                d -> d.getName() + " (" + d.getId() + ") - " + d.getSpeciality()));

        cmbDepartment.setRenderer(UiUtil.renderer(
                Department::toString));

        addRow(assignment, 0, "Doctor:", cmbDoctor);
        addRow(assignment, 1, "Department:", cmbDepartment);

        // Buttons
        JButton btnCreate = new JButton("Create");
        JButton btnUpdate = new JButton("Update");
        JButton btnDelete = new JButton("Delete");
        JButton btnClear = new JButton("Clear");
        JButton btnAssign = new JButton("Assign Doctor");

        btnCreate.addActionListener(e -> createDepartment());
        btnUpdate.addActionListener(e -> updateDepartment());
        btnDelete.addActionListener(e -> deleteDepartment());
        btnClear.addActionListener(e -> clearForm());
        btnAssign.addActionListener(e -> assignDoctor());

        JPanel buttons = new JPanel(new FlowLayout(FlowLayout.LEFT));
        buttons.add(btnCreate);
        buttons.add(btnUpdate);
        buttons.add(btnDelete);
        buttons.add(btnClear);
        buttons.add(btnAssign);

        JPanel bottom = new JPanel(new BorderLayout(5, 5));

        JPanel forms = new JPanel(new GridLayout(1, 2, 10, 0));
        forms.add(form);
        forms.add(assignment);

        bottom.add(lblStatus, BorderLayout.NORTH);
        bottom.add(forms, BorderLayout.CENTER);
        bottom.add(buttons, BorderLayout.SOUTH);

        add(bottom, BorderLayout.SOUTH);
    }

    private void addRow(JPanel panel, int row, String label, JComponent field) {
        GridBagConstraints c = new GridBagConstraints();
        c.insets = new Insets(4, 6, 4, 6);
        c.gridy = row;

        c.gridx = 0;
        c.anchor = GridBagConstraints.WEST;
        panel.add(new JLabel(label), c);

        c.gridx = 1;
        c.weightx = 1;
        c.fill = GridBagConstraints.HORIZONTAL;
        panel.add(field, c);
    }

    private void refreshDepartments() {
        try {
            List<Department> departments =
                    admin.searchDepartments(txtSearch.getText().trim());

            model.setRows(departments);
            refreshCombos();
            showStatus();
        } catch (RuntimeException ex) {
            showError(ex.getMessage());
        }
    }

    private void refreshCombos() {
        UiUtil.setItems(cmbDoctor, admin.getAllDoctors());
        UiUtil.setItems(cmbDepartment, admin.searchDepartments(null));

        cmbDoctor.setRenderer(UiUtil.<Doctor>renderer(
                d -> d.getName() + " (" + d.getId() + ") - " + d.getSpeciality()));

        cmbDepartment.setRenderer(UiUtil.renderer(
                Department::toString));
    }

    private void loadSelectedDepartment() {
        Department department = model.selected(table);
        if (department == null) return;

        txtId.setText(department.getId());
        txtName.setText(department.getName());
        txtSpeciality.setText(department.getRequiredSpeciality());
    }

    private void createDepartment() {
        admin.createDepartment(
                txtId.getText(),
                txtName.getText(),
                txtSpeciality.getText()
        );

        afterAction();
    }

    private void updateDepartment() {
        admin.updateDepartment(
                txtId.getText(),
                txtName.getText(),
                txtSpeciality.getText()
        );

        afterAction();
    }

    private void deleteDepartment() {
        String id = txtId.getText().trim();

        if (id.isEmpty()) {
            showError("Please select a department or enter its ID.");
            return;
        }

        if (!UiUtil.confirm(this,
                "Are you sure you want to delete department " + id + "?")) {
            return;
        }

        admin.deleteDepartment(id);
        afterAction();
        clearForm();
    }

    private void assignDoctor() {
        Doctor doctor = UiUtil.selected(cmbDoctor);
        Department department = UiUtil.selected(cmbDepartment);

        admin.assignDoctorToDepartment(
                doctor == null ? null : doctor.getId(),
                department == null ? null : department.getId()
        );

        afterAction();
    }

    private void afterAction() {
        showStatus();
        refreshDepartments();
        refreshCombos();
    }

    private void showStatus() {
        UiUtil.showStatus(lblStatus,
                admin.getStatusMessage(),
                admin.isError());
    }

    private void showError(String message) {
        UiUtil.showStatus(lblStatus, message, true);
    }

    private void clearForm() {
        table.clearSelection();
        txtId.setText("");
        txtName.setText("");
        txtSpeciality.setText("");
        cmbDoctor.setSelectedIndex(-1);
        cmbDepartment.setSelectedIndex(-1);
    }
}

