package com.hms.ui.admin;

import com.hms.controllers.AdminController;

import javax.swing.JTabbedPane;

public class AdminView extends JTabbedPane {

    public AdminView(AdminController admin) {
        addTab("Users", new UsersPanel(admin));
        addTab("Departments", new DepartmentsPanel(admin));
        addTab("Reports", new ReportsPanel(admin));
    }
}