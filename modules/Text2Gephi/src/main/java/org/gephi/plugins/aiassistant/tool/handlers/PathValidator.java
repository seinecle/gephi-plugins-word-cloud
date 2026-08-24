package org.gephi.plugins.aiassistant.tool.handlers;

import java.nio.file.Files;
import java.nio.file.InvalidPathException;
import java.nio.file.Path;
import java.util.Locale;
import java.util.Set;

public final class PathValidator {
    private PathValidator() { }
    public static Path validateExport(String raw, String format, boolean overwrite) {
        if (raw == null || raw.isBlank()) throw new IllegalArgumentException("Export path is required");
        final Path path; try { path = Path.of(raw).toAbsolutePath().normalize(); } catch (InvalidPathException e) { throw new IllegalArgumentException("Invalid export path", e); }
        if (!path.getFileName().toString().toLowerCase(Locale.ROOT).endsWith("." + format.toLowerCase(Locale.ROOT))) throw new IllegalArgumentException("Path must end with ." + format);
        Path parent = path.getParent(); if (parent == null || !Files.isDirectory(parent)) throw new IllegalArgumentException("Parent directory does not exist: " + parent);
        if (Files.exists(path) && !overwrite) throw new IllegalArgumentException("Refusing to overwrite existing file: " + path);
        if (Files.exists(path) && !Files.isRegularFile(path)) throw new IllegalArgumentException("Export target is not a regular file: " + path);
        return path;
    }
    public static Path validateImport(String raw, Set<String> extensions) {
        final Path path; try { path = Path.of(raw).toAbsolutePath().normalize(); } catch (RuntimeException e) { throw new IllegalArgumentException("Invalid import path", e); }
        if (!Files.isRegularFile(path) || !Files.isReadable(path)) throw new IllegalArgumentException("Import file is not readable: " + path);
        String n = path.getFileName().toString().toLowerCase(Locale.ROOT); if (!extensions.isEmpty() && extensions.stream().noneMatch(ext -> n.endsWith("." + ext))) throw new IllegalArgumentException("Unsupported file extension: " + n);
        return path;
    }
}
