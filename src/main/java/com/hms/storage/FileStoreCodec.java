package com.hms.storage;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;

final class FileStoreCodec {
    private FileStoreCodec() {}

    static Path ensureFile(Path file) {
        try {
            Path parent = file.getParent();
            if (parent != null) {
                Files.createDirectories(parent);
            }
            if (!Files.exists(file)) {
                Files.createFile(file);
            }
            return file;
        } catch (IOException e) {
            throw new RuntimeException("Failed to initialize storage file: " + file, e);
        }
    }

    static List<String> readLines(Path file) {
        ensureFile(file);
        try {
            List<String> raw = Files.readAllLines(file, StandardCharsets.UTF_8);
            List<String> lines = new ArrayList<>();
            for (String line : raw) {
                if (!line.isBlank()) {
                    lines.add(line);
                }
            }
            return lines;
        } catch (IOException e) {
            throw new RuntimeException("Failed to read storage file: " + file, e);
        }
    }

    static void writeLines(Path file, List<String> lines) {
        ensureFile(file);
        try {
            Files.write(file, lines, StandardCharsets.UTF_8);
        } catch (IOException e) {
            throw new RuntimeException("Failed to write storage file: " + file, e);
        }
    }

    static String encode(String value) {
        if (value == null) return "";
        StringBuilder sb = new StringBuilder(value.length());
        for (int i = 0; i < value.length(); i++) {
            char c = value.charAt(i);
            switch (c) {
                case '\\' -> sb.append("\\\\");
                case '|'  -> sb.append("\\p");
                case '\n' -> sb.append("\\n");
                case '\r' -> sb.append("\\r");
                default   -> sb.append(c);
            }
        }
        return sb.toString();
    }

    static String decode(String value) {
        if (value == null || value.isEmpty()) return "";
        StringBuilder sb = new StringBuilder(value.length());
        for (int i = 0; i < value.length(); i++) {
            char c = value.charAt(i);
            if (c == '\\' && i + 1 < value.length()) {
                char next = value.charAt(++i);
                switch (next) {
                    case '\\' -> sb.append('\\');
                    case 'p'  -> sb.append('|');
                    case 'n'  -> sb.append('\n');
                    case 'r'  -> sb.append('\r');
                    default   -> sb.append(next);
                }
            } else {
                sb.append(c);
            }
        }
        return sb.toString();
    }

    static String[] splitFields(String line, int expectedCount) {
        List<String> parts = new ArrayList<>(expectedCount);
        StringBuilder current = new StringBuilder();
        for (int i = 0; i < line.length(); i++) {
            char c = line.charAt(i);
            if (c == '\\' && i + 1 < line.length()) {
                current.append(c).append(line.charAt(++i));
            } else if (c == '|') {
                parts.add(decode(current.toString()));
                current.setLength(0);
            } else {
                current.append(c);
            }
        }
        parts.add(decode(current.toString()));
        return parts.toArray(new String[0]);
    }
}
