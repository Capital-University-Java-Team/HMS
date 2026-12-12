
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

    // DE USER OP

    public void saveUser(Role role, String id, String name,
                         String phone, String password,
                         String speciality) {

        if (!ensureAdmin()) return;

        try {
            DomainException.requireNonNull(role, "Role is required.");
            String cleanId = DomainException.requireNonBlank(
                    id, "User ID is required.");
            User existing = userRepo.findById(cleanId).orElse(null);

            if (existing != null && existing.getRole() != role) {
                throw new DomainException(
                        "Existing user role cannot be changed.");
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
                    String departmentId = null;

                    if (existing instanceof Doctor) {
                        departmentId =
                                ((Doctor) existing).getDepartmentId();
                    }

                    user = new Doctor(
                            cleanId, name, phone, password,
                            speciality, departmentId);
                    break;

                case PATIENT:
                    user = new Patient(cleanId, name, phone, password);
                    break;

                default:
                    throw new DomainException("Invalid user role.");
            }

            userRepo.save(user);
            succeed("User saved successfully.");

        } catch (DomainException e) {
            fail(e.getMessage());
        }
    }

    public void deleteUser(String userId) {
        if (!ensureAdmin()) return;

        try {
            String cleanId = DomainException.requireNonBlank(
                    userId, "User ID is required.");

            if (cleanId.equals(currentUser.getId())) {
                throw new DomainException(
                        "You cannot delete your own account.");
            }

            userRepo.deleteById(cleanId);
            succeed("User deleted successfully.");

        } catch (DomainException e) {
            fail(e.getMessage());
        }
    }

    public List<User> searchUsers(String query) {
        if (query == null || query.isBlank()) {
            return userRepo.findAll();
        }

        return userRepo.searchByNameOrId(query.trim());
    }

    public List<Doctor> getAllDoctors() {
        return userRepo.findAll().stream()
                .filter(user -> user instanceof Doctor)
                .map(user -> (Doctor) user)
                .collect(Collectors.toList());
    }

    // DEPARTMENT OP

    public void saveDepartment(String id, String name,
                               String requiredSpeciality) {

        if (!ensureAdmin()) return;

        try {
            Department department =
                    new Department(id, name, requiredSpeciality);

            deptRepo.save(department);
            succeed("Department saved successfully.");

        } catch (DomainException e) {
            fail(e.getMessage());
        }
    }

    public void deleteDepartment(String deptId) {
        if (!ensureAdmin()) return;

        try {
            String cleanId = DomainException.requireNonBlank(
                    deptId, "Department ID is required.");

            deptRepo.deleteById(cleanId);
            succeed("Department deleted successfully.");

        } catch (DomainException e) {
            fail(e.getMessage());
        }
    }

    public List<Department> searchDepartments(String query) {
        if (query == null || query.isBlank()) {
            return deptRepo.findAll();
        }

        return deptRepo.searchByNameOrId(query.trim());
    }

    public void assignDoctorToDepartment(String doctorId,
                                         String deptId) {

        if (!ensureAdmin()) return;

        try {
            String cleanDoctorId = DomainException.requireNonBlank(
                    doctorId, "Doctor ID is required.");

            String cleanDeptId = DomainException.requireNonBlank(
                    deptId, "Department ID is required.");

            User user = userRepo.findById(cleanDoctorId)
                    .orElseThrow(() ->
                            new DomainException("Doctor not found."));

            if (!(user instanceof Doctor)) {
                throw new DomainException(
                        "The selected user is not a doctor.");
            }

            Department department = deptRepo.findById(cleanDeptId)
                    .orElseThrow(() ->
                            new DomainException("Department not found."));

            Doctor doctor = (Doctor) user;

            doctor.assignToDepartment(department);
            userRepo.save(doctor);

            succeed("Doctor assigned to department successfully.");

        } catch (DomainException e) {
            fail(e.getMessage());
        }
    }

    // REPORT OP

    public Report generateAppointmentReport(
            String doctorId,
            AppointmentStatus status,
            LocalDate fromDate,
            LocalDate toDate) {

        if (!ensureAdmin()) return null;

        try {
            if (fromDate != null && toDate != null
                    && fromDate.isAfter(toDate)) {
                throw new DomainException(
                        "From date cannot be after to date.");
            }

            List<Appointment> appointments =
                    appointmentRepo.findAll();

            List<Appointment> filtered = appointments.stream()
                    .filter(a -> doctorId == null || doctorId.isBlank()
                            || a.getDoctorId().equalsIgnoreCase(
                            doctorId.trim()))
                    .filter(a -> status == null || a.getStatus() == status)
                    .filter(a -> fromDate == null
                            || !a.getDateTime().toLocalDate()
                            .isBefore(fromDate))
                    .filter(a -> toDate == null
                            || !a.getDateTime().toLocalDate()
                            .isAfter(toDate))
                    .collect(Collectors.toList());

            List<String> lines = filtered.stream()
                    .map(a -> "Appointment " + a.getId()
                            + " | Doctor: " + a.getDoctorId()
                            + " | Patient: " + a.getPatientId()
                            + " | Date: " + a.getDateTime()
                            + " | Status: " + a.getStatus())
                    .collect(Collectors.toList());

            Report report = new Report(
                    Report.Type.APPOINTMENTS,
                    currentUser.getId(),
                    LocalDateTime.now(clock),
                    "Total appointments: " + filtered.size(),
                    lines);

            succeed("Appointment report generated successfully.");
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

            succeed("Doctor workload report generated successfully.");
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
                    .map(r -> "Record: " + r.getId()
                            + " | Patient: " + r.getPatientId()
                            + " | Doctor: " + r.getDoctorId()
                            + " | Diagnosis: " + r.getDiagnosis()
                            + " | Visit date: " + r.getVisitDate())
                    .collect(Collectors.toList());

            Report report = new Report(
                    Report.Type.PATIENT_RECORDS,
                    currentUser.getId(),
                    LocalDateTime.now(clock),
                    "Total patient records: " + filtered.size(),
                    lines);

            succeed("Patient records report generated successfully.");
            return report;

        } catch (DomainException e) {
            fail(e.getMessage());
            return null;
        }
    }
}

