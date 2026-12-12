package app.storage;

import app.domain.Appointment;
import app.domain.AppointmentStatus;

import java.nio.file.Path;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.Optional;

public class FileAppointmentRepository implements AppointmentRepository {

    private final Path file;

    private static final int FIELD_COUNT = 5;

    private static final Comparator<Appointment> CHRONOLOGICAL_ORDER = Comparator.comparing(Appointment::getDateTime);

    public FileAppointmentRepository(Path file) {
        if (file == null) {
            throw new IllegalArgumentException("Storage file cannot be null.");
        }

        this.file = FileStoreCodec.ensureFile(file);
    }

    @Override
    public void save(Appointment appt) {
        if (appt == null) {
            throw new IllegalArgumentException("Appointment cannot be null.");
        }

        List<Appointment> appointments = readAppointments();

        // Remove existing appointment with the same ID
        appointments.removeIf(existing -> existing.getId().equals(appt.getId()));

        // Insert the new or updated appointment
        appointments.add(appt);

        // Keep appointments chronologically sorted
        appointments.sort(CHRONOLOGICAL_ORDER);

        // Serialize and persist.
        List<String> lines = new ArrayList<>();

        for (Appointment appointment : appointments) {
            lines.add(serialize(appointment));
        }

        FileStoreCodec.writeLines(file, lines);
    }

    @Override
    public Optional<Appointment> findById(String id) {
        if (id == null) {
            return Optional.empty();
        }

        return readAppointments().stream().filter(appt -> appt.getId().equals(id)).findFirst();
    }

    @Override
    public List<Appointment> findByDoctorId(String doctorId) {
        if (doctorId == null) {
            return new ArrayList<>();
        }

        return readAppointments().stream().filter(appt -> appt.getDoctorId().equals(doctorId)).sorted(CHRONOLOGICAL_ORDER).toList();
    }

    @Override
    public List<Appointment> findAll() {
        return readAppointments();
    }

    private List<Appointment> readAppointments() {
        List<String> lines = FileStoreCodec.readLines(file);
        List<Appointment> appointments = new ArrayList<>();

        for (int i = 0; i < lines.size(); i++) {
            String line = lines.get(i);

            try {
                String[] fields = FileStoreCodec.splitFields(line, FIELD_COUNT);

                if (fields.length != FIELD_COUNT) {
                    throw new IllegalArgumentException( "Expected " + FIELD_COUNT + " fields but found " + fields.length);
                }

                Appointment appointment = new Appointment( fields[0] , fields[2] , fields[1] , LocalDateTime.parse(fields[3]) , AppointmentStatus.valueOf(fields[4]));

                appointments.add(appointment);
            } catch (RuntimeException e) {
                throw new RuntimeException("Failed to parse appointment at line "+ (i + 1) + " in file: " + file, e);
            }
        }

        appointments.sort(CHRONOLOGICAL_ORDER);

        return appointments;
    }

    private String serialize(Appointment appt) {
        return String.join("|",
                FileStoreCodec.encode(appt.getId()),
                FileStoreCodec.encode(appt.getDoctorId()),
                FileStoreCodec.encode(appt.getPatientId()),
                FileStoreCodec.encode(appt.getDateTime().toString()),
                FileStoreCodec.encode(appt.getStatus().name())
        );
    }
}
