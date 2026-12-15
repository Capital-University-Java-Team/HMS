package com.hms.controllers;

import com.hms.domain.*;
import com.hms.storage.*;

import java.time.Clock;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;
import java.util.function.Function;

public class AdminController {
    private final User currentUser;
    private final UserRepository userRepo;
    private final DepartmentRepository deptRepo;
    private final AppointmentRepository appointmentRepo;
    private final MedicalRecordRepository recordRepo;
    private final Clock clock;

    private String statusMessage = "";
    private boolean isError = false;

    public AdminController(User currentUser, UserRepository userRepo, DepartmentRepository deptRepo,
                           AppointmentRepository appointmentRepo, MedicalRecordRepository recordRepo,
                           Clock clock) {
        this.currentUser = DomainException.requireNonNull(currentUser, "Current user is required.");
        this.userRepo = DomainException.requireNonNull(userRepo, "User repository is required.");
        this.deptRepo = DomainException.requireNonNull(deptRepo, "Department repository is required.");
        this.appointmentRepo = DomainException.requireNonNull(appointmentRepo, "Appointment repository is required.");
        this.recordRepo = DomainException.requireNonNull(recordRepo, "Medical record repository is required.");
        this.clock = DomainException.requireNonNull(clock, "Clock is required.");
    }

    public void createUser(Role role, String id, String name, String phone, String password, String speciality) {
        if (!ensureAdmin()) return;

        String cleanId = normalizeId(id, "User");
        if (cleanId == null) return;

        if (findUserIgnoreCase(cleanId).isPresent()) {
            fail("Cannot create user: ID '" + cleanId + "' already exists. Choose a unique ID.");
            return;
        }

        try {
            User user = instantiateUser(role, cleanId, name, phone, password, speciality, null);
            userRepo.save(user);
            succeed("Created " + role + ": " + user.getName() + " (" + user.getId() + ")");
        } catch (DomainException e) {
            fail(e.getMessage());
        }
    }

    public void updateUser(Role role, String id, String name, String phone, String password, String speciality) {
        if (!ensureAdmin()) return;

        String cleanId = normalizeId(id, "User");
        if (cleanId == null) return;

        Optional<User> existingOpt = findUserIgnoreCase(cleanId);
        if (existingOpt.isEmpty()) {
            fail("Cannot update: User with ID '" + cleanId + "' does not exist.");
            return;
        }

        User existing = existingOpt.get();
        if (role != null && existing.getRole() != role) {
            fail("User [" + existing.getId() + "] already has role " + existing.getRole() + "; role cannot be changed.");
            return;
        }

        String existingDeptId = (existing instanceof Doctor doc) ? doc.getDepartmentId() : null;

        try {
            User updated = instantiateUser(existing.getRole(), existing.getId(), name, phone, password, speciality, existingDeptId);
            userRepo.save(updated);
            succeed("Updated " + existing.getRole() + ": " + updated.getName() + " (" + updated.getId() + ")");
        } catch (DomainException e) {
            fail(e.getMessage());
        }
    }

    public void deleteUser(String userId) {
        if (!ensureAdmin()) return;
        if (userId == null || userId.isBlank()) {
            fail("Select a user to delete.");
            return;
        }
        String trimmed = userId.trim();
        if (trimmed.equals(currentUser.getId())) {
            fail("Cannot delete your own logged-in Admin account.");
            return;
        }

        userRepo.deleteById(trimmed);
        succeed("Deleted user " + trimmed);
    }

    public List<User> searchUsers(String query) {
        if (query == null || query.isBlank()) return userRepo.findAll();
        return userRepo.searchByNameOrId(query);
    }

    public void createDepartment(String id, String name, String requiredSpeciality) {
        if (!ensureAdmin()) return;

        String cleanId = normalizeId(id, "Department");
        if (cleanId == null) return;

        if (findDepartmentIgnoreCase(cleanId).isPresent()) {
            fail("Department ID '" + cleanId + "' already exists. Choose a unique ID.");
            return;
        }

        try {
            Department dept = new Department(cleanId, name, requiredSpeciality);
            deptRepo.save(dept);
            succeed("Created Department: " + dept.getName() + " (" + dept.getId() + ")");
        } catch (DomainException e) {
            fail(e.getMessage());
        }
    }

    public void updateDepartment(String id, String name, String requiredSpeciality) {
        if (!ensureAdmin()) return;

        String cleanId = normalizeId(id, "Department");
        if (cleanId == null) return;

        Optional<Department> existingOpt = findDepartmentIgnoreCase(cleanId);
        if (existingOpt.isEmpty()) {
            fail("Cannot update: Department with ID '" + cleanId + "' does not exist.");
            return;
        }

        try {
            Department updated = new Department(existingOpt.get().getId(), name, requiredSpeciality);
            deptRepo.save(updated);
            succeed("Updated Department: " + updated.getName() + " (" + updated.getId() + ")");
        } catch (DomainException e) {
            fail(e.getMessage());
        }
    }

    public void deleteDepartment(String deptId) {
        if (!ensureAdmin()) return;
        if (deptId == null || deptId.isBlank()) {
            fail("Select a department to delete.");
            return;
        }
        String trimmed = deptId.trim();
        deptRepo.deleteById(trimmed);
        succeed("Deleted department " + trimmed);
    }

    public List<Department> searchDepartments(String query) {
        if (query == null || query.isBlank()) return deptRepo.findAll();
        return deptRepo.searchByNameOrId(query);
    }

    public void assignDoctorToDepartment(String doctorId, String deptId) {
        if (!ensureAdmin()) return;
        if (doctorId == null || doctorId.isBlank() || deptId == null || deptId.isBlank()) {
            fail("Please select both a Doctor and a Department.");
            return;
        }

        Optional<User> userOpt = userRepo.findById(doctorId.trim());
        if (userOpt.isEmpty() || !(userOpt.get() instanceof Doctor doctor)) {
            fail("Doctor not found: " + doctorId);
            return;
        }

        Optional<Department> deptOpt = deptRepo.findById(deptId.trim());
        if (deptOpt.isEmpty()) {
            fail("Department not found: " + deptId);
            return;
        }

        Department dept = deptOpt.get();
        try {
            doctor.assignToDepartment(dept);
            userRepo.save(doctor);
            succeed("Assigned " + doctor.getName() + " to " + dept.getName() + ".");
        } catch (DomainException e) {
            fail(e.getMessage());
        }
    }

    public Report generateAppointmentReport(String doctorId, AppointmentStatus status,
                                          LocalDate fromDate, LocalDate toDate) {
        if (!ensureAdmin()) return null;

        List<String> lines = appointmentRepo.findAll().stream()
                .filter(a -> doctorId == null || doctorId.isBlank() || a.getDoctorId().equals(doctorId.trim()))
                .filter(a -> status == null || a.getStatus() == status)
                .filter(a -> fromDate == null || !a.getDateTime().toLocalDate().isBefore(fromDate))
                .filter(a -> toDate == null || !a.getDateTime().toLocalDate().isAfter(toDate))
                .map(Appointment::toString)
                .toList();

        try {
            Report report = new Report(
                    Report.Type.APPOINTMENTS,
                    currentUser.getId(),
                    LocalDateTime.now(clock),
                    "Matching appointments: " + lines.size(),
                    lines
            );
            succeed("Generated appointments report [" + report.getId() + "].");
            return report;
        } catch (DomainException e) {
            fail(e.getMessage());
            return null;
        }
    }

    public Report generateDoctorWorkloadReport() {
        if (!ensureAdmin()) return null;

        List<Appointment> allAppts = appointmentRepo.findAll();
        List<String> lines = userRepo.findAll().stream()
                .filter(u -> u instanceof Doctor)
                .map(u -> {
                    long total = allAppts.stream().filter(a -> a.getDoctorId().equals(u.getId())).count();
                    long completed = allAppts.stream()
                            .filter(a -> a.getDoctorId().equals(u.getId()) && a.getStatus() == AppointmentStatus.COMPLETED)
                            .count();
                    return u.getName() + " (" + u.getId() + ") -> Total Appointments: " + total + " | Completed: " + completed;
                })
                .toList();

        try {
            Report report = new Report(
                    Report.Type.DOCTOR_WORKLOAD,
                    currentUser.getId(),
                    LocalDateTime.now(clock),
                    "Doctors evaluated: " + lines.size(),
                    lines
            );
            succeed("Generated doctor workload report [" + report.getId() + "].");
            return report;
        } catch (DomainException e) {
            fail(e.getMessage());
            return null;
        }
    }

    public Report generatePatientRecordsReport(String patientQuery) {
        if (!ensureAdmin()) return null;

        String q = patientQuery == null ? "" : patientQuery.toLowerCase().trim();
        List<String> lines = recordRepo.findAll().stream()
                .filter(r -> q.isBlank()
                        || r.getPatientId().toLowerCase().contains(q)
                        || r.getDiagnosis().toLowerCase().contains(q))
                .map(MedicalRecord::toString)
                .toList();

        try {
            Report report = new Report(
                    Report.Type.PATIENT_RECORDS,
                    currentUser.getId(),
                    LocalDateTime.now(clock),
                    q.isBlank() ? "All medical records: " + lines.size()
                            : "Matching records for \"" + q + "\": " + lines.size(),
                    lines
            );
            succeed("Generated patient records report [" + report.getId() + "].");
            return report;
        } catch (DomainException e) {
            fail(e.getMessage());
            return null;
        }
    }

    public List<Doctor> getAllDoctors() {
        return userRepo.findAll().stream()
                .filter(u -> u instanceof Doctor)
                .map(u -> (Doctor) u)
                .toList();
    }

    private String normalizeId(String id, String entityName) {
        if (id == null || id.isBlank()) {
            fail(entityName + " ID is required.");
            return null;
        }
        return id.trim();
    }

    private Optional<User> findUserIgnoreCase(String id) {
        return findIgnoreCase(userRepo.findById(id), userRepo.findAll(), User::getId, id);
    }

    private Optional<Department> findDepartmentIgnoreCase(String id) {
        return findIgnoreCase(deptRepo.findById(id), deptRepo.findAll(), Department::getId, id);
    }

    private <T> Optional<T> findIgnoreCase(Optional<T> direct, List<T> all,
                                           Function<T, String> idGetter, String id) {
        if (direct.isPresent()) return direct;
        return all.stream()
                .filter(item -> idGetter.apply(item) != null
                        && idGetter.apply(item).trim().equalsIgnoreCase(id.trim()))
                .findFirst();
    }

    private User instantiateUser(Role role, String id, String name, String phone,
                                 String password, String speciality, String departmentId) {
        if (role == null) {
            throw new DomainException("Role is required.");
        }
        return switch (role) {
            case ADMIN    -> new Admin(id, name, phone, password);
            case EMPLOYEE -> new Employee(id, name, phone, password);
            case DOCTOR   -> new Doctor(id, name, phone, password, speciality, departmentId);
            case PATIENT  -> new Patient(id, name, phone, password);
        };
    }

    private boolean ensureAdmin() {
        if (currentUser.getRole() != Role.ADMIN) {
            fail("Access Denied: Admin privileges required.");
            return false;
        }
        return true;
    }

    private void succeed(String message) { this.isError = false; this.statusMessage = message; }
    private void fail(String message)    { this.isError = true;  this.statusMessage = message; }
    public boolean isError() { return isError; }
    public String getStatusMessage() { return statusMessage; }
}
