package com.hms.ui.shell;

import com.hms.controllers.*;
import com.hms.domain.Role;
import com.hms.domain.User;
import com.hms.storage.*;
import com.hms.ui.admin.AdminView;
// import app.ui.admin.AdminView;
// import app.ui.appointments.AppointmentsView;
// import app.ui.records.RecordsView;

import javax.swing.*;
import java.awt.*;
import java.time.Clock;

public class MainShellView extends JPanel {

    private final User user;
    private final AuthController auth;
    private final JLabel who = new JLabel();

    public MainShellView(User user, AuthController auth, UserRepository userRepo,
                         DepartmentRepository deptRepo, AppointmentRepository apptRepo,
                         MedicalRecordRepository recordRepo, Clock clock, Runnable onLogout) {
        super(new BorderLayout());
        this.user = user;
        this.auth = auth;

        // ---- top bar
        who.setForeground(Color.WHITE);
        who.setFont(who.getFont().deriveFont(Font.BOLD));
        updateWho();

        JButton profile = new JButton("My Profile");
        JButton logout = new JButton("Logout");
        profile.addActionListener(e -> showProfileDialog());
        logout.addActionListener(e -> { auth.logout(); onLogout.run(); });

        JPanel right = new JPanel(new FlowLayout(FlowLayout.RIGHT, 8, 0));
        right.setOpaque(false);
        right.add(profile);
        right.add(logout);

        JPanel top = new JPanel(new BorderLayout());
        top.setBackground(UiUtil.PRIMARY);
        top.setBorder(BorderFactory.createEmptyBorder(10, 16, 10, 16));
        top.add(who, BorderLayout.WEST);
        top.add(right, BorderLayout.EAST);
        add(top, BorderLayout.NORTH);

        // ---- tabs by role
        JTabbedPane tabs = new JTabbedPane();

        // AppointmentController apptCtrl = new AppointmentController(user, apptRepo, clock);
        // tabs.addTab("Appointments", new AppointmentsView(user, apptCtrl, apptRepo, userRepo));
        
        // MedicalRecordController recCtrl = new MedicalRecordController(user, recordRepo);
        // tabs.addTab("Medical Records", new RecordsView(user, recCtrl, apptRepo, userRepo));

        if (user.getRole() == Role.ADMIN) {
            AdminController adminCtrl = new AdminController(
                    user, userRepo, deptRepo, apptRepo, recordRepo, clock
            );

            tabs.addTab("Administration", new AdminView(adminCtrl));
            }
        add(tabs, BorderLayout.CENTER);
    }

    private void updateWho() {
        who.setText(user.getName() + "  [" + user.getRole() + "]");
    }

    private void showProfileDialog() {
        JTextField name = new JTextField(user.getName(), 20);
        JTextField phone = new JTextField(user.getPhone() == null ? "" : user.getPhone(), 20);
        JPasswordField pw = new JPasswordField(20);
        pw.setToolTipText("New password (required)");

        JPanel g = new JPanel(new GridLayout(0, 2, 10, 8));
        g.add(new JLabel("ID"));
        g.add(new JLabel(user.getId()));
        g.add(new JLabel("Name"));
        g.add(name);
        g.add(new JLabel("Phone"));
        g.add(phone);
        g.add(new JLabel("New password"));
        g.add(pw);

        int result = JOptionPane.showConfirmDialog(this, g, "My Profile",
                JOptionPane.OK_CANCEL_OPTION, JOptionPane.PLAIN_MESSAGE);
        if (result == JOptionPane.OK_OPTION) {
            boolean ok = auth.updateCurrentUserProfile(name.getText(), phone.getText(),
                    new String(pw.getPassword()));
            UiUtil.alert(this, ok ? JOptionPane.INFORMATION_MESSAGE : JOptionPane.ERROR_MESSAGE,
                    auth.getStatusMessage());
            if (ok) updateWho();
        }
    }
}
