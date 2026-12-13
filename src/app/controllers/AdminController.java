
package app.controllers;

import app.domain.*;
import app.storage.*;

import java.time.Clock;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;
import java.util.stream.Collectors;

public class AdminController {

    private final User currentUser;
    private final UserRepository userRepo;
    private final DepartmentRepository deptRepo;
    private final AppointmentRepository appointmentRepo;
    private final MedicalRecordRepository recordRepo;
    private final Clock clock;

    private String statusMessage = "";
    private boolean isError = false;

    public AdminController(User currentUser,
                           UserRepository userRepo,
                           DepartmentRepository deptRepo,
                           AppointmentRepository appointmentRepo,
                           MedicalRecordRepository recordRepo,
                           Clock clock) {

        this.currentUser = DomainException.requireNonNull(
                currentUser, "Current user is required.");
        this.userRepo = DomainException.requireNonNull(
                userRepo, "User repository is required.");
        this.deptRepo = DomainException.requireNonNull(
                deptRepo, "Department repository is required.");
        this.appointmentRepo = DomainException.requireNonNull(
                appointmentRepo, "Appointment repository is required.");
        this.recordRepo = DomainException.requireNonNull(
                recordRepo, "Medical record repository is required.");
        this.clock = DomainException.requireNonNull(
                clock, "Clock is required.");
    }

    public boolean isError() {
        return isError;
    }

    public String getStatusMessage() {
        return statusMessage;
    }

    private void succeed(String message) {
        statusMessage = message;
        isError = false;
    }

    private void fail(String message) {
        statusMessage = message;
        isError = true;
    }

    private boolean ensureAdmin() {
        if (currentUser.getRole() != Role.ADMIN) {
            fail("Access Denied: Admin privileges required.");
            return false;
        }
        return true;
    }

    // ID LOOKUP HELPERS

    private User findUserById(String id) {
        if (id == null || id.isBlank()) {
            return null;
        }

        String cleanId = id.trim();

        User user = userRepo.findById(cleanId).orElse(null);

        if (user != null) {
            return user;
        }

        return userRepo.findAll().stream()
                .filter(u -> u.getId() != null
                        && u.getId().trim().equalsIgnoreCase(cleanId))
                .findFirst()
                .orElse(null);
    }

    private Department findDepartmentById(String id) {
        if (id == null || id.isBlank()) {
            return null;
        }

        String cleanId = id.trim();

        Department department =
                deptRepo.findById(cleanId).orElse(null);

        if (department != null) {
            return department;
        }

        return deptRepo.findAll().stream()
                .filter(d -> d.getId() != null
                        && d.getId().trim().equalsIgnoreCase(cleanId))
                .findFirst()
                .orElse(null);
    }

    // USER OPERATIONS

    public void createUser(Role role, String id, String name,
                           String phone, String password,
                           String speciality) {

        if (!ensureAdmin()) return;

        try {
            String cleanId = DomainException.requireNonBlank(
                    id, "User ID is required.");

            DomainException.requireNonNull(role, "Role is required.");

            if (findUserById(cleanId) != null) {
                throw new DomainException("User ID already exists.");
            }

            User user;

            switch (role) {
                case ADMIN:
                    user = new Admin(cleanId, name, phone, password);
                    break;

                case EMPLOYEE:
                    user = new Employee(cleanId, name, phone, password);
                    break;

                case DOCTOR:
                    user = new Doctor(
                            cleanId, name, phone, password,
                            speciality, null);
                    break;

                case PATIENT:
                    user = new Patient(cleanId, name, phone, password);
                    break;

                default:
                    throw new DomainException("Invalid user role.");
            }

            userRepo.save(user);
            succeed("Created user " + cleanId + ".");

        } catch (DomainException e) {
            fail(e.getMessage());
        }
    }

    public void updateUser(Role role, String id, String name,
                           String phone, String password,
                           String speciality) {

        if (!ensureAdmin()) return;

        try {
            String cleanId = DomainException.requireNonBlank(
                    id, "User ID is required.");

            User existing = findUserById(cleanId);

            if (existing == null) {
                throw new DomainException("User not found.");
            }

            if (role != null && existing.getRole() != role) {
                throw new DomainException(
                        "Existing user role cannot be changed.");
            }

            Role actualRole = existing.getRole();
            String canonicalId = existing.getId();

            User user;

            switch (actualRole) {
                case ADMIN:
                    user = new Admin(
                            canonicalId, name, phone, password);
                    break;

                case EMPLOYEE:
                    user = new Employee(
                            canonicalId, name, phone, password);
                    break;

                case DOCTOR:
                    Doctor existingDoctor = (Doctor) existing;

                    user = new Doctor(
                            canonicalId,
                            name,
                            phone,
                            password,
                            speciality,
                            existingDoctor.getDepartmentId());
                    break;

                case PATIENT:
                    user = new Patient(
                            canonicalId, name, phone, password);
                    break;

                default:
                    throw new DomainException("Invalid user role.");
            }

            userRepo.save(user);
            succeed("Updated user " + canonicalId + ".");

        } catch (DomainException e) {
            fail(e.getMessage());
        }
    }

    public void deleteUser(String userId) {
        if (!ensureAdmin()) return;

        if (userId == null || userId.isBlank()) {
            fail("User ID is required.");
            return;
        }

        String cleanId = userId.trim();

        if (cleanId.equals(currentUser.getId())) {
            fail("You cannot delete your own account.");
            return;
        }

        try {
            userRepo.deleteById(cleanId);
            succeed("Deleted user " + cleanId + ".");

        } catch (DomainException e) {
            fail(e.getMessage());
        }
    }

    public List<User> searchUsers(String query) {
        if (query == null || query.isBlank()) {
            return userRepo.findAll();
        }

        return userRepo.searchByNameOrId(query);
    }

    public List<Doctor> getAllDoctors() {
        return userRepo.findAll().stream()
                .filter(user -> user instanceof Doctor)
                .map(user -> (Doctor) user)
                .collect(Collectors.toList());
    }

    // DEPARTMENT OPERATIONS

    public void createDepartment(String id, String name,
                                 String requiredSpeciality) {

        if (!ensureAdmin()) return;

        try {
            String cleanId = DomainException.requireNonBlank(
                    id, "Department ID is required.");

            if (findDepartmentById(cleanId) != null) {
                throw new DomainException(
                        "Department ID already exists.");
            }

            Department department = new Department(
                    cleanId, name, requiredSpeciality);

            deptRepo.save(department);
            succeed("Created department " + cleanId + ".");

        } catch (DomainException e) {
            fail(e.getMessage());
        }
    }

    public void updateDepartment(String id, String name,
                                 String requiredSpeciality) {

        if (!ensureAdmin()) return;

        try {
            String cleanId = DomainException.requireNonBlank(
                    id, "Department ID is required.");

            Department existing = findDepartmentById(cleanId);

            if (existing == null) {
                throw new DomainException("Department not found.");
            }

            Department department = new Department(
                    existing.getId(), name, requiredSpeciality);

            deptRepo.save(department);
            succeed("Updated department " + existing.getId() + ".");

        } catch (DomainException e) {
            fail(e.getMessage());
        }
    }

    public void deleteDepartment(String deptId) {
        if (!ensureAdmin()) return;

        if (deptId == null || deptId.isBlank()) {
            fail("Department ID is required.");
            return;
        }

        String cleanId = deptId.trim();

        try {
            deptRepo.deleteById(cleanId);
            succeed("Deleted department " + cleanId + ".");

        } catch (DomainException e) {
            fail(e.getMessage());
        }
    }

    public List<Department> searchDepartments(String query) {
        if (query == null || query.isBlank()) {
            return deptRepo.findAll();
        }

        return deptRepo.searchByNameOrId(query);
    }

    // DOCTOR ASSIGNMENT

    public void assignDoctorToDepartment(String doctorId,
                                         String deptId) {

        if (!ensureAdmin()) return;

        if (doctorId == null || doctorId.isBlank()
                || deptId == null || deptId.isBlank()) {
            fail("Please select both a Doctor and a Department.");
            return;
        }

        User user = findUserById(doctorId.trim());

        if (user == null) {
            fail("Doctor not found.");
            return;
        }

        if (!(user instanceof Doctor)) {
            fail("The selected user is not a doctor.");
            return;
        }

        Department department =
                findDepartmentById(deptId.trim());

        if (department == null) {
            fail("Department not found.");
            return;
        }

        try {
            Doctor doctor = (Doctor) user;

            doctor.assignToDepartment(department);
            userRepo.save(doctor);

            succeed("Assigned " + doctor.getName()
                    + " to " + department.getName() + ".");

        } catch (DomainException e) {
            fail(e.getMessage());
        }
    }

    // REPORT OPERATIONS

    public Report generateAppointmentReport(
            String doctorId,
            AppointmentStatus status,
            LocalDate fromDate,
            LocalDate toDate) {

        if (!ensureAdmin()) return null;

        if (fromDate != null && toDate != null
                && fromDate.isAfter(toDate)) {
            fail("From date cannot be after to date.");
            return null;
        }

        try {
            List<Appointment> appointments =
                    appointmentRepo.findAll();

            List<Appointment> filtered = appointments.stream()
                    .filter(a -> doctorId == null || doctorId.isBlank()
                            || a.getDoctorId().equals(doctorId.trim()))
                    .filter(a -> status == null
                            || a.getStatus() == status)
                    .filter(a -> fromDate == null
                            || !a.getDateTime().toLocalDate()
                            .isBefore(fromDate))
                    .filter(a -> toDate == null
                            || !a.getDateTime().toLocalDate()
                            .isAfter(toDate))
                    .collect(Collectors.toList());

            List<String> lines = filtered.stream()
                    .map(Appointment::toString)
                    .collect(Collectors.toList());

            Report report = new Report(
                    Report.Type.APPOINTMENTS,
                    currentUser.getId(),
                    LocalDateTime.now(clock),
                    "Total appointments: " + filtered.size(),
                    lines);

            succeed("Generated appointment report ["
                    + report.getId() + "].");

            return report;

        } catch (DomainException e) {
            fail(e.getMessage());
            return null;
        }
    }

    public Report generateDoctorWorkloadReport() {
        if (!ensureAdmin()) return null;

        try {
            List<Appointment> appointments =
                    appointmentRepo.findAll();

            List<String> lines = new ArrayList<>();

            for (Doctor doctor : getAllDoctors()) {

                List<Appointment> doctorAppointments =
                        appointments.stream()
                                .filter(a -> a.getDoctorId().equals(
                                        doctor.getId()))
                                .collect(Collectors.toList());

                long completed = doctorAppointments.stream()
                        .filter(a -> a.getStatus()
                                == AppointmentStatus.COMPLETED)
                        .count();

                lines.add("Doctor: " + doctor.getName()
                        + " (" + doctor.getId() + ")"
                        + " | Total appointments: "
                        + doctorAppointments.size()
                        + " | Completed: " + completed);
            }

            Report report = new Report(
                    Report.Type.DOCTOR_WORKLOAD,
                    currentUser.getId(),
                    LocalDateTime.now(clock),
                    "Workload report for "
                            + lines.size() + " doctors.",
                    lines);

            succeed("Generated doctor workload report ["
                    + report.getId() + "].");

            return report;

        } catch (DomainException e) {
            fail(e.getMessage());
            return null;
        }
    }

    public Report generatePatientRecordsReport(String patientQuery) {
        if (!ensureAdmin()) return null;

        try {
            List<MedicalRecord> records = recordRepo.findAll();

            List<MedicalRecord> filtered = records.stream()
                    .filter(r -> patientQuery == null
                            || patientQuery.isBlank()
                            || r.getPatientId().toLowerCase()
                            .contains(patientQuery.trim().toLowerCase())
                            || r.getDiagnosis().toLowerCase()
                            .contains(patientQuery.trim().toLowerCase()))
                    .collect(Collectors.toList());

            List<String> lines = filtered.stream()
                    .map(MedicalRecord::toString)
                    .collect(Collectors.toList());

            Report report = new Report(
                    Report.Type.PATIENT_RECORDS,
                    currentUser.getId(),
                    LocalDateTime.now(clock),
                    "Total patient records: " + filtered.size(),
                    lines);

            succeed("Generated patient records report ["
                    + report.getId() + "].");

            return report;

        } catch (DomainException e) {
            fail(e.getMessage());
            return null;
        }
    }
}
