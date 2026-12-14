package com.hms.storage;

import com.hms.domain.MedicalRecord;

import java.nio.file.Path;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.Optional;

public class FileMedicalRecordRepository implements MedicalRecordRepository {
    private final Path file;

    public FileMedicalRecordRepository(Path file) {
        this.file = FileStoreCodec.ensureFile(file);
    }

    private String serialize(MedicalRecord r) {
        return String.join("|",
                FileStoreCodec.encode(r.getId()),
                FileStoreCodec.encode(r.getAppointmentId()),
                FileStoreCodec.encode(r.getPatientId()),
                FileStoreCodec.encode(r.getDoctorId()),
                FileStoreCodec.encode(r.getVisitDate().toString()),
                FileStoreCodec.encode(r.getSymptoms()),
                FileStoreCodec.encode(r.getDiagnosis())
        );
    }

    private MedicalRecord deserialize(String line) {
        String[] f = FileStoreCodec.splitFields(line, 7);
        return new MedicalRecord(
                f[0],
                f[1],
                f[2],
                f[3],
                LocalDate.parse(f[4]),
                f[5],
                f[6]
        );
    }

    @Override
    public void save(MedicalRecord r) {
        List<MedicalRecord> all = new ArrayList<>(findAll());
        all.removeIf(existing -> existing.getId().equals(r.getId())
                || existing.getAppointmentId().equals(r.getAppointmentId()));
        all.add(r);
        all.sort(Comparator.comparing(MedicalRecord::getVisitDate).reversed());
        writeAll(all);
    }

    @Override
    public Optional<MedicalRecord> findByAppointmentId(String appointmentId) {
        if (appointmentId == null) return Optional.empty();
        return findAll().stream()
                .filter(r -> appointmentId.equals(r.getAppointmentId()))
                .findFirst();
    }

    @Override
    public List<MedicalRecord> findAll() {
        List<MedicalRecord> list = new ArrayList<>();
        for (String line : FileStoreCodec.readLines(file)) {
            list.add(deserialize(line));
        }
        list.sort(Comparator.comparing(MedicalRecord::getVisitDate).reversed());
        return list;
    }

    @Override
    public List<MedicalRecord> findByDoctorId(String doctorId) {
        if (doctorId == null) return List.of();
        return findAll().stream()
                .filter(r -> doctorId.equals(r.getDoctorId()))
                .sorted(Comparator.comparing(MedicalRecord::getVisitDate).reversed())
                .toList();
    }

    @Override
    public List<MedicalRecord> findByPatientId(String patientId) {
        if (patientId == null) return List.of();
        return findAll().stream()
                .filter(r -> patientId.equals(r.getPatientId()))
                .sorted(Comparator.comparing(MedicalRecord::getVisitDate).reversed())
                .toList();
    }

    private void writeAll(List<MedicalRecord> items) {
        List<String> lines = new ArrayList<>(items.size());
        for (MedicalRecord r : items) {
            lines.add(serialize(r));
        }
        FileStoreCodec.writeLines(file, lines);
    }
}
