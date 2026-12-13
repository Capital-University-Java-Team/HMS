package com.hms;

import com.hms.controllers.AuthController;
import com.hms.domain.Admin;
import com.hms.domain.User;
import com.hms.storage.*;
import com.hms.ui.login.LoginView;
import com.hms.ui.shell.MainShellView;

import javax.swing.*;
import java.time.Clock;
import java.nio.file.Path;

public class MainApp {
    private final JFrame frame = new JFrame("Hospital Management System");
    private AuthController auth;

    private UserRepository userRepo;
    private DepartmentRepository deptRepo;
    private AppointmentRepository apptRepo;
    private MedicalRecordRepository recordRepo;
    private final Clock clock = Clock.systemDefaultZone();

    private void start() {
        Path dataDir = Path.of("data");
        userRepo = new FileUserRepository(dataDir.resolve("users.db"));
        deptRepo = new FileDepartmentRepository(dataDir.resolve("departments.db"));
        apptRepo = new FileAppointmentRepository(dataDir.resolve("appointments.db"));
        recordRepo = new FileMedicalRecordRepository(dataDir.resolve("medical_records.db"));

        // First-run convenience: make sure someone can log in.
        if (userRepo.findAll().isEmpty()) {
            userRepo.save(new Admin("admin", "Administrator", null, "admin123"));
        }


        frame.setDefaultCloseOperation(JFrame.EXIT_ON_CLOSE);
        showLogin();
        frame.setVisible(true);
    }

    private void showLogin() {
        auth = new AuthController(userRepo);
        setContent(new LoginView(auth, this::showShell), 480, 420);
    }

    private void showShell() {
        User u = auth.getCurrentUser();
        setContent(new MainShellView(u, auth, userRepo, deptRepo, apptRepo, recordRepo, clock, this::showLogin),
                1100, 700);
    }

    private void setContent(JComponent content, int w, int h) {
        frame.setContentPane(content);
        frame.setSize(w, h);
        frame.setLocationRelativeTo(null);
        frame.revalidate();
        frame.repaint();
    }

    public static void main(String[] args) {
        SwingUtilities.invokeLater(() -> new MainApp().start());
    }
}
