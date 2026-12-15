package com.uxplima.heads.adapter.outbound;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.NoSuchFileException;
import java.nio.file.Path;
import java.nio.file.StandardCopyOption;
import java.nio.file.attribute.FileTime;
import java.time.Duration;
import java.time.Instant;
import java.util.List;
import java.util.Objects;
import java.util.Optional;
import java.util.stream.Stream;

import com.uxplima.heads.application.port.SkinFiles;

public final class FolderSkinFiles implements SkinFiles {

    private static final String SUFFIX = ".png";

    private final Path folder;

    public FolderSkinFiles(Path folder) {
        this.folder = Objects.requireNonNull(folder, "folder");
    }

    @Override
    public Optional<byte[]> read(String texture) throws IOException {
        Path file = fileOf(texture);
        try {
            byte[] bytes = Files.readAllBytes(file);
            Files.setLastModifiedTime(file, FileTime.from(Instant.now()));
            return Optional.of(bytes);
        } catch (NoSuchFileException absent) {
            return Optional.empty();
        }
    }

    @Override
    public void write(String texture, byte[] file) throws IOException {
        Objects.requireNonNull(file, "file");
        Files.createDirectories(folder);
        Path target = fileOf(texture);
        Path partial = folder.resolve(texture + ".part");
        Files.write(partial, file);
        Files.move(partial, target, StandardCopyOption.REPLACE_EXISTING, StandardCopyOption.ATOMIC_MOVE);
    }

    @Override
    public int forgetUnusedFor(Duration age) throws IOException {
        Objects.requireNonNull(age, "age");
        Instant cutoff = Instant.now().minus(age);
        int forgotten = 0;
        for (Path file : kept()) {
            if (Files.getLastModifiedTime(file).toInstant().isBefore(cutoff) && Files.deleteIfExists(file)) {
                forgotten++;
            }
        }
        return forgotten;
    }

    @Override
    public int count() {
        try {
            return kept().size();
        } catch (IOException unreadable) {
            return 0;
        }
    }

    private List<Path> kept() throws IOException {
        if (!Files.isDirectory(folder)) {
            return List.of();
        }
        try (Stream<Path> files = Files.list(folder)) {
            return files.filter(file -> file.getFileName().toString().endsWith(SUFFIX))
                    .toList();
        }
    }

    private Path fileOf(String texture) {
        Objects.requireNonNull(texture, "texture");
        return folder.resolve(texture + SUFFIX);
    }
}
