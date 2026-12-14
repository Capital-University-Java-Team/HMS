package com.hms.controllers;

import com.hms.domain.*;
import com.hms.storage.*;

import java.time.LocalDate;
import java.util.List;
import java.util.Objects;

public class MedicalRecordController {
    private final User currentUser;
    private final MedicalRecordRepository recordRepo;
    private final AppointmentRepository apptRepo;

    private String statusMessage = "";
    private boolean isError = false;

    public MedicalRecordController(User currentUser, MedicalRecordRepository recordRepo, AppointmentRepository apptRepo) {
        this.currentUser = Objects.requireNonNull(currentUser, "Current user is required.");
        this.recordRepo = Objects.requireNonNull(recordRepo, "Record repository is required.");
        this.apptRepo = Objects.requireNonNull(apptRepo, "Appointment repository is required.");
    }

    public void saveConsultationRecord(Appointment appointment, LocalDate visitDate, String symptoms, String diagnosis) {
        if (currentUser.getRole() != Role.DOCTOR) {
            fail("Access Denied: Only doctors can create medical records.");
            return;
        }
        if (appointment == null) {
            fail("Appointment is required.");
            return;
        }
        if (!Objects.equals(appointment.getDoctorId(), currentUser.getId())) {
            fail("Access Denied: You can only record consultations for your own appointments.");
            return;
        }
        if (appointment.getStatus() == AppointmentStatus.CANCELED) {
            fail("Cannot record consultation notes for a canceled appointment.");
            return;
        }
        if (recordRepo.findByAppointmentId(appointment.getId()).isPresent()) {
            fail("A medical record already exists for this appointment.");
            return;
        }

        try {
            MedicalRecord newRecord = new MedicalRecord(
                    appointment.getId(),
                    appointment.getPatientId(),
                    currentUser.getId(),
                    visitDate,
                    symptoms,
                    diagnosis
            );
            recordRepo.save(newRecord);

            if (appointment.getStatus() == AppointmentStatus.SCHEDULED) {
                appointment.complete();
                apptRepo.save(appointment);
            }

            succeed("Created medical record [" + newRecord.getId() + "] and marked appointment as completed.");
        } catch (DomainException e) {
            fail(e.getMessage());
        } catch (RuntimeException e) {
            fail("Failed to save medical record: " + e.getMessage());
        }
    }

    public List<MedicalRecord> searchRecords(String query) {
        List<MedicalRecord> scoped = switch (currentUser.getRole()) {
            case ADMIN, EMPLOYEE -> recordRepo.findAll();
            case DOCTOR          -> recordRepo.findByDoctorId(currentUser.getId());
            case PATIENT         -> recordRepo.findByPatientId(currentUser.getId());
        };

        if (query == null || query.isBlank()) {
            return scoped;
        }

        String q = query.toLowerCase().trim();
        return scoped.stream()
                .filter(r -> containsIgnoreCase(r.getId(), q)
                        || containsIgnoreCase(r.getAppointmentId(), q)
                        || containsIgnoreCase(r.getPatientId(), q)
                        || containsIgnoreCase(r.getDoctorId(), q)
                        || containsIgnoreCase(r.getDiagnosis(), q)
                        || containsIgnoreCase(r.getSymptoms(), q))
                .toList();
    }

    public boolean canEditRecord(MedicalRecord record) {
        return currentUser.getRole() == Role.DOCTOR
                && record != null
                && Objects.equals(record.getDoctorId(), currentUser.getId());
    }

    private boolean containsIgnoreCase(String value, String queryLower) {
        return value != null && value.toLowerCase().contains(queryLower);
    }

    private void fail(String msg) { this.statusMessage = msg; this.isError = true; }
    private void succeed(String msg) { this.statusMessage = msg; this.isError = false; }

    public String getStatusMessage() { return statusMessage; }
    public boolean isError() { return isError; }
}
