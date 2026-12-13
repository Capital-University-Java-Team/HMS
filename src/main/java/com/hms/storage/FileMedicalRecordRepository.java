package com.hms.storage;

import com.hms.domain.MedicalRecord;

import java.nio.file.Path;
import java.util.Collections;
import java.util.List;
import java.util.Optional;

public class FileMedicalRecordRepository implements MedicalRecordRepository {

    public FileMedicalRecordRepository(Path file) {
        // Stub constructor for compilation
    }

    @Override
    public void save(MedicalRecord record) {
        // TODO: Implement file persistence
    }

    @Override
    public Optional<MedicalRecord> findByAppointmentId(String appointmentId) {
        return Optional.empty();
    }

    @Override
    public List<MedicalRecord> findAll() {
        return Collections.emptyList();
    }

    @Override
    public List<MedicalRecord> findByDoctorId(String doctorId) {
        return Collections.emptyList();
    }

    @Override
    public List<MedicalRecord> findByPatientId(String patientId) {
        return Collections.emptyList();
    }
}
