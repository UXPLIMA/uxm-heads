package com.uxplima.heads.application;

import java.io.IOException;
import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.Objects;
import java.util.Optional;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.Executor;
import java.util.function.Supplier;

import com.uxplima.heads.application.port.SkinDecoder;
import com.uxplima.heads.application.port.SkinDownloads;
import com.uxplima.heads.application.port.SkinFiles;
import com.uxplima.heads.domain.Face;
import com.uxplima.heads.domain.SkinAddress;
import com.uxplima.heads.domain.SkinImage;
import org.jspecify.annotations.Nullable;

public final class FaceLibrary {

    public record Options(boolean hat, int memory) {

        public Options {
            if (memory < 1) {
                throw new IllegalArgumentException("memory holds at least one face, got " + memory);
            }
        }
    }

    private final SkinDownloads downloads;
    private final SkinDecoder decoder;
    private final SkinFiles files;
    private final Executor lane;
    private final Supplier<Options> options;

    private final Map<String, Face> faces;
    private final ConcurrentHashMap<String, CompletableFuture<Face>> loading = new ConcurrentHashMap<>();
    private volatile @Nullable String lastFailure;

    public FaceLibrary(
            SkinDownloads downloads, SkinDecoder decoder, SkinFiles files, Executor lane, Supplier<Options> options) {
        this.downloads = Objects.requireNonNull(downloads, "downloads");
        this.decoder = Objects.requireNonNull(decoder, "decoder");
        this.files = Objects.requireNonNull(files, "files");
        this.lane = Objects.requireNonNull(lane, "lane");
        this.options = Objects.requireNonNull(options, "options");
        this.faces = Collections.synchronizedMap(new LinkedHashMap<>(16, 0.75f, true) {
            @Override
            protected boolean removeEldestEntry(Map.Entry<String, Face> eldest) {
                return size() > options.get().memory();
            }
        });
    }

    public Optional<Face> known(SkinAddress address) {
        Objects.requireNonNull(address, "address");
        return Optional.ofNullable(faces.get(address.texture()));
    }

    public CompletableFuture<Face> load(SkinAddress address) {
        Objects.requireNonNull(address, "address");
        Optional<Face> known = known(address);
        if (known.isPresent()) {
            return CompletableFuture.completedFuture(known.get());
        }
        CompletableFuture<Face> fresh = new CompletableFuture<>();
        CompletableFuture<Face> running = loading.putIfAbsent(address.texture(), fresh);
        if (running != null) {
            return running;
        }
        lane.execute(() -> settle(address, fresh));
        return fresh;
    }

    public void forgetFaces() {
        faces.clear();
    }

    public int capacity() {
        return options.get().memory();
    }

    public int size() {
        return faces.size();
    }

    public Optional<String> lastFailure() {
        return Optional.ofNullable(lastFailure);
    }

    private void settle(SkinAddress address, CompletableFuture<Face> future) {
        try {
            Face face = Face.of(image(address), options.get().hat());
            faces.put(address.texture(), face);
            loading.remove(address.texture(), future);
            future.complete(face);
        } catch (IOException | RuntimeException unreadable) {
            lastFailure = address.url() + ": " + unreadable.getMessage();
            loading.remove(address.texture(), future);
            future.completeExceptionally(unreadable);
        }
    }

    private SkinImage image(SkinAddress address) throws IOException {
        Optional<byte[]> kept = files.read(address.texture());
        if (kept.isPresent()) {
            try {
                return decoder.decode(kept.get());
            } catch (IOException broken) {
                lastFailure = "the kept copy of " + address.texture() + " is broken, so it is fetched again";
            }
        }
        byte[] file = downloads.fetch(address);
        SkinImage image = decoder.decode(file);
        keep(address, file);
        return image;
    }

    private void keep(SkinAddress address, byte[] file) {
        try {
            files.write(address.texture(), file);
        } catch (IOException unwritable) {
            lastFailure = "cannot keep " + address.texture() + ": " + unwritable.getMessage();
        }
    }
}
