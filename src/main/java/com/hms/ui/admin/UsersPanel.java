
package com.hms.ui.admin;

import com.hms.controllers.AdminController;
import com.hms.domain.*;
import com.hms.ui.shell.ListTableModel;
import com.hms.ui.shell.UiUtil;

import javax.swing.*;
import java.awt.*;
import java.util.List;

public class UsersPanel extends JPanel {

    private final AdminController admin;

    private final JTextField txtSearch = new JTextField(18);
    private final JTextField txtId = new JTextField(18);
    private final JTextField txtName = new JTextField(18);
    private final JTextField txtPhone = new JTextField(18);
    private final JPasswordField txtPassword = new JPasswordField(18);
    private final JTextField txtSpeciality = new JTextField(18);

    private final JComboBox<Role> cmbRole = new JComboBox<>(Role.values());
    private final JLabel lblStatus = new JLabel(" ");

    private final ListTableModel<User> model = new ListTableModel<>();
    private final JTable table;

    public UsersPanel(AdminController admin) {
        super(new BorderLayout(10, 10));
        this.admin = admin;

        cmbRole.setSelectedIndex(-1);

        model.column("ID", User::getId)
             .column("Name", User::getName)
             .column("Role", u -> u.getRole().toString())
             .column("Phone", u -> safe(u.getPhone()))
             .column("Speciality", u -> u instanceof Doctor d ? d.getSpeciality() : "")
             .column("Dept", u -> u instanceof Doctor d ? safe(d.getDepartmentId()) : "");

        table = UiUtil.table(model, 90, 150, 90, 110, 120, 90);

        buildUI();
        refreshUsers();
    }

    private void buildUI() {
        setBorder(BorderFactory.createEmptyBorder(12, 12, 12, 12));

        // Search section
        JButton btnSearch = new JButton("Search");
        btnSearch.addActionListener(e -> refreshUsers());

        JButton btnRefresh = new JButton("Refresh");
        btnRefresh.addActionListener(e -> {
            txtSearch.setText("");
            refreshUsers();
        });

        JPanel search = new JPanel(new FlowLayout(FlowLayout.LEFT));
        search.add(new JLabel("Search by ID or name:"));
        search.add(txtSearch);
        search.add(btnSearch);
        search.add(btnRefresh);

        add(search, BorderLayout.NORTH);

        // Table section
        table.setSelectionMode(ListSelectionModel.SINGLE_SELECTION);
        table.getSelectionModel().addListSelectionListener(e -> {
            if (!e.getValueIsAdjusting()) loadSelectedUser();
        });

        JScrollPane scroll = new JScrollPane(table);
        add(scroll, BorderLayout.CENTER);

        // Form section
        JPanel form = new JPanel(new GridBagLayout());
        form.setBorder(BorderFactory.createTitledBorder("User Details"));

        addRow(form, 0, "ID:", txtId);
        addRow(form, 1, "Name:", txtName);
        addRow(form, 2, "Phone:", txtPhone);
        addRow(form, 3, "Password:", txtPassword);
        addRow(form, 4, "Role:", cmbRole);
        addRow(form, 5, "Speciality:", txtSpeciality);

        cmbRole.addActionListener(e ->
                txtSpeciality.setEnabled(cmbRole.getSelectedItem() == Role.DOCTOR));

        txtSpeciality.setEnabled(false);

        JButton btnCreate = new JButton("Create");
        JButton btnUpdate = new JButton("Update");
        JButton btnDelete = new JButton("Delete");
        JButton btnClear = new JButton("Clear");

        btnCreate.addActionListener(e -> createUser());
        btnUpdate.addActionListener(e -> updateUser());
        btnDelete.addActionListener(e -> deleteUser());
        btnClear.addActionListener(e -> clearForm());

        JPanel buttons = new JPanel(new FlowLayout(FlowLayout.LEFT));
        buttons.add(btnCreate);
        buttons.add(btnUpdate);
        buttons.add(btnDelete);
        buttons.add(btnClear);

        JPanel bottom = new JPanel(new BorderLayout(5, 5));
        bottom.add(form, BorderLayout.CENTER);
        bottom.add(buttons, BorderLayout.SOUTH);
        bottom.add(lblStatus, BorderLayout.NORTH);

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

    private void refreshUsers() {
        try {
            List<User> users = admin.searchUsers(txtSearch.getText().trim());
            model.setRows(users);
            showStatus();
        } catch (RuntimeException ex) {
            showError(ex.getMessage());
        }
    }

    private void loadSelectedUser() {
        User user = model.selected(table);
        if (user == null) return;

        txtId.setText(user.getId());
        txtName.setText(user.getName());
        txtPhone.setText(safe(user.getPhone()));
        txtPassword.setText(user.getPassword());
        cmbRole.setSelectedItem(user.getRole());

        txtSpeciality.setText(
                user instanceof Doctor d ? d.getSpeciality() : "");

        txtSpeciality.setEnabled(user.getRole() == Role.DOCTOR);
    }

    private void createUser() {
        Role role = (Role) cmbRole.getSelectedItem();

        if (role == null) {
            showError("Please select a role.");
            return;
        }

        admin.createUser(role, txtId.getText(), txtName.getText(),
                txtPhone.getText(), new String(txtPassword.getPassword()),
                txtSpeciality.getText());

        afterAction();
    }

    private void updateUser() {
        Role role = (Role) cmbRole.getSelectedItem();

        admin.updateUser(role, txtId.getText(), txtName.getText(),
                txtPhone.getText(), new String(txtPassword.getPassword()),
                txtSpeciality.getText());

        afterAction();
    }

    private void deleteUser() {
        String id = txtId.getText().trim();

        if (id.isEmpty()) {
            showError("Please select a user or enter an ID.");
            return;
        }

        if (!UiUtil.confirm(this, "Are you sure you want to delete user " + id + "?")) {
            return;
        }

        admin.deleteUser(id);
        afterAction();
        clearForm();
    }

    private void afterAction() {
        showStatus();
        refreshUsers();
    }

    private void showStatus() {
        UiUtil.showStatus(lblStatus, admin.getStatusMessage(), admin.isError());
    }

    private void showError(String message) {
        UiUtil.showStatus(lblStatus, message, true);
    }

    private void clearForm() {
        table.clearSelection();
        txtId.setText("");
        txtName.setText("");
        txtPhone.setText("");
        txtPassword.setText("");
        txtSpeciality.setText("");
        cmbRole.setSelectedIndex(-1);
        txtSpeciality.setEnabled(false);
    }

    private String safe(String value) {
        return value == null ? "" : value;
    }
}

