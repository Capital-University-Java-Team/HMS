package com.hms.storage;

import com.hms.domain.Admin;
import com.hms.domain.Doctor;
import com.hms.domain.Employee;
import com.hms.domain.Patient;
import com.hms.domain.Role;
import com.hms.domain.User;

import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.Optional;

public class FileUserRepository implements UserRepository {
    private final Path file;

    public FileUserRepository(Path file) {
        boolean existed = Files.exists(file);
        this.file = FileStoreCodec.ensureFile(file);
        if (!existed) {
            save(new Admin("admin-1", "System Admin", "918183", "1234"));
            save(new Employee("employee-1", "Omar", "183918", "1234"));
            save(new Patient("patient-1", "Ali", "381392", "1234"));
            save(new Doctor("doctor-1", "Ahmed", "529371", "1234", "Cardiology", "DEPT1"));
        }
    }

    private String serialize(User user) {
        String speciality = (user instanceof Doctor doc) ? doc.getSpeciality() : "";
        String departmentId = (user instanceof Doctor doc) ? doc.getDepartmentId() : "";
        return String.join("|",
                FileStoreCodec.encode(user.getId()),
                FileStoreCodec.encode(user.getRole().name()),
                FileStoreCodec.encode(user.getName()),
                FileStoreCodec.encode(user.getPhone()),
                FileStoreCodec.encode(user.getPassword()),
                FileStoreCodec.encode(speciality),
                FileStoreCodec.encode(departmentId)
        );
    }

    private User deserialize(String line) {
        String[] f = FileStoreCodec.splitFields(line, 7);
        String id = f[0];
        Role role = Role.valueOf(f[1]);
        String name = f[2];
        String phone = f[3].isEmpty() ? null : f[3];
        String password = f[4];
        String speciality = f[5].isEmpty() ? null : f[5];
        String departmentId = f[6].isEmpty() ? null : f[6];

        return switch (role) {
            case ADMIN -> new Admin(id, name, phone, password);
            case EMPLOYEE -> new Employee(id, name, phone, password);
            case DOCTOR -> new Doctor(id, name, phone, password, speciality, departmentId);
            case PATIENT -> new Patient(id, name, phone, password);
        };
    }

    @Override
    public Optional<User> findById(String id) {
        if (id == null) return Optional.empty();
        return findAll().stream()
                .filter(u -> id.equals(u.getId()))
                .findFirst();
    }

    @Override
    public List<User> findAll() {
        List<User> list = new ArrayList<>();
        for (String line : FileStoreCodec.readLines(file)) {
            list.add(deserialize(line));
        }
        list.sort(Comparator.comparing(User::getId));
        return list;
    }

    @Override
    public List<User> searchByNameOrId(String query) {
        String q = query == null ? "" : query.toLowerCase().trim();
        return findAll().stream()
                .filter(u -> u.getId().toLowerCase().contains(q)
                        || u.getName().toLowerCase().contains(q))
                .sorted(Comparator.comparing(User::getId))
                .toList();
    }

    @Override
    public void save(User user) {
        List<User> all = new ArrayList<>(findAll());
        all.removeIf(existing -> existing.getId().equals(user.getId()));
        all.add(user);
        all.sort(Comparator.comparing(User::getId));
        writeAll(all);
    }

    @Override
    public void deleteById(String id) {
        if (id == null) return;
        List<User> remaining = new ArrayList<>(findAll());
        remaining.removeIf(u -> id.equals(u.getId()));
        writeAll(remaining);
    }

    private void writeAll(List<User> items) {
        List<String> lines = new ArrayList<>(items.size());
        for (User u : items) {
            lines.add(serialize(u));
        }
        FileStoreCodec.writeLines(file, lines);
    }
}
