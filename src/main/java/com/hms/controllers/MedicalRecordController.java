package com.hms.controllers;

import com.hms.domain.*;
import com.hms.storage.*;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.List;

public class MedicalRecordController {
    private final User currentUser;
    private final MedicalRecordRepository recordRepo;

    private String statusMessage = "";
    private boolean isError = false;

    public MedicalRecordController(User currentUser, MedicalRecordRepository recordRepo) {
        this.currentUser = currentUser;
        this.recordRepo = recordRepo;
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
        if (!appointment.getDoctorId().equals(currentUser.getId())) {
            fail("Access Denied: You can only record consultations for your own appointments.");
            return;
        }
        if (appointment.getStatus() == AppointmentStatus.CANCELED) {
            fail("Cannot record consultation notes for a canceled appointment.");
            return;
        }

        try {
            MedicalRecord newRecord = new MedicalRecord(
                    appointment.getId(),
                    currentUser.getId(),
                    appointment.getPatientId(),
                    visitDate,
                    symptoms,
                    diagnosis
            );
            recordRepo.save(newRecord);
            succeed("Created medical record [" + newRecord.getId() + "].");
        } catch (DomainException e) {
            fail(e.getMessage());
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
                .filter(r -> r.getPatientId().toLowerCase().contains(q)
                        || r.getDoctorId().toLowerCase().contains(q)
                        || r.getDiagnosis().toLowerCase().contains(q)
                        || r.getSymptoms().toLowerCase().contains(q))
                .toList();
    }

    public boolean canEditRecords() {
        return currentUser.getRole() == Role.DOCTOR;
    }

    private void fail(String msg) { this.statusMessage = msg; this.isError = true; }
    private void succeed(String msg) { this.statusMessage = msg; this.isError = false; }

    public String getStatusMessage() { return statusMessage; }
    public boolean isError() { return isError; }
}
