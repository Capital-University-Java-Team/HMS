package app.storage;

import app.domain.Department;

import java.nio.file.Path;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.Locale;
import java.util.Objects;
import java.util.Optional;

public class FileDepartmentRepository implements DepartmentRepository {

    private static final int FIELD_COUNT = 3;
    private static final String SEPARATOR = "|";
    private static final Comparator<Department> BY_ID = Comparator.comparing(Department::getId);

    private final Path file;

    public FileDepartmentRepository(Path file) {
        this.file = FileStoreCodec.ensureFile(Objects.requireNonNull(file, "file"));
    }

    @Override
    public void save(Department d) {
        Objects.requireNonNull(d, "department");
        List<Department> items = findAll();
        items.removeIf(existing -> existing.getId().equals(d.getId()));
        items.add(d);
        writeAll(items);
    }

    @Override
    public Optional<Department> findById(String id) {
        if (id == null) {
            return Optional.empty();
        }
        for (Department d : findAll()) {
            if (d.getId().equals(id)) {
                return Optional.of(d);
            }
        }
        return Optional.empty();
    }

    @Override
    public List<Department> findAll() {
        List<Department> items = new ArrayList<>();
        for (String line : FileStoreCodec.readLines(file)) {
            items.add(deserialize(line));
        }
        items.sort(BY_ID);
        return items;
    }

    @Override
    public List<Department> searchByNameOrId(String query) {
        if (query == null || query.isBlank()) {
            return findAll();
        }
        String q = query.trim().toLowerCase(Locale.ROOT);
        List<Department> results = new ArrayList<>();
        for (Department d : findAll()) { // already sorted by id
            if (d.getId().toLowerCase(Locale.ROOT).contains(q)
                    || d.getName().toLowerCase(Locale.ROOT).contains(q)) {
                results.add(d);
            }
        }
        return results;
    }

    @Override
    public void deleteById(String id) {
        if (id == null) {
            return;
        }
        List<Department> items = findAll();
        items.removeIf(d -> d.getId().equals(id));
        writeAll(items);
    }

    private String serialize(Department d) {
        return String.join(SEPARATOR,
                FileStoreCodec.encode(d.getId()),
                FileStoreCodec.encode(d.getName()),
                FileStoreCodec.encode(d.getRequiredSpeciality()));
    }

    private Department deserialize(String line) {
        // splitFields already decodes each field; do NOT decode again.
        String[] f = FileStoreCodec.splitFields(line, FIELD_COUNT);
        if (f.length != FIELD_COUNT) {
            throw new RuntimeException("Malformed department record in " + file
                    + " (expected " + FIELD_COUNT + " fields, found " + f.length + "): " + line);
        }
        try {
            return new Department(f[0], f[1], f[2]); // domain validation stays untouched
        } catch (RuntimeException e) {
            throw new RuntimeException("Invalid department record in " + file + ": " + line, e);
        }
    }

    private void writeAll(List<Department> items) {
        List<Department> sorted = new ArrayList<>(items);
        sorted.sort(BY_ID);
        List<String> lines = new ArrayList<>(sorted.size());
        for (Department d : sorted) {
            lines.add(serialize(d));
        }
        FileStoreCodec.writeLines(file, lines);
    }
}