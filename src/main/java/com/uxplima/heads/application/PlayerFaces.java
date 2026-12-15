package com.uxplima.heads.application;

import java.io.IOException;
import java.io.UncheckedIOException;
import java.util.List;
import java.util.Locale;
import java.util.Objects;
import java.util.Optional;
import java.util.UUID;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.Executor;
import java.util.concurrent.Future;
import java.util.function.Supplier;

import com.uxplima.heads.application.port.NameLookup;
import com.uxplima.heads.domain.Face;
import com.uxplima.heads.domain.SkinAddress;
import com.uxplima.heads.domain.Textures;
import org.jspecify.annotations.Nullable;

public final class PlayerFaces {

    public record Options(List<String> hosts, Optional<String> fallback, boolean findByName) {

        public Options {
            hosts = List.copyOf(hosts);
            Objects.requireNonNull(fallback, "fallback");
        }
    }

    private record Arrived(String name, @Nullable String textures, CompletableFuture<Face> face) {}

    private final FaceLibrary library;
    private final NameLookup lookup;
    private final Executor lane;
    private final Supplier<Options> options;

    private final ConcurrentHashMap<UUID, Arrived> players = new ConcurrentHashMap<>();
    private final ConcurrentHashMap<String, CompletableFuture<Optional<SkinAddress>>> names = new ConcurrentHashMap<>();

    public PlayerFaces(FaceLibrary library, NameLookup lookup, Executor lane, Supplier<Options> options) {
        this.library = Objects.requireNonNull(library, "library");
        this.lookup = Objects.requireNonNull(lookup, "lookup");
        this.lane = Objects.requireNonNull(lane, "lane");
        this.options = Objects.requireNonNull(options, "options");
    }

    public void arrived(UUID id, String name, @Nullable String textures) {
        Objects.requireNonNull(id, "id");
        Objects.requireNonNull(name, "name");
        players.compute(
                id,
                (key, before) -> before != null && Objects.equals(before.textures(), textures)
                        ? before
                        : new Arrived(name, textures, faceFor(name, textures)));
    }

    public void renew(UUID id, String name, @Nullable String textures) {
        Objects.requireNonNull(id, "id");
        Objects.requireNonNull(name, "name");
        players.compute(id, (key, before) -> new Arrived(name, textures, faceFor(name, textures)));
    }

    public void left(UUID id) {
        players.remove(Objects.requireNonNull(id, "id"));
    }

    public int tracked() {
        return players.size();
    }

    public Optional<Face> faceOf(UUID id) {
        Objects.requireNonNull(id, "id");
        Arrived arrived = players.get(id);
        return arrived == null ? fallbackNow() : settled(arrived.face());
    }

    public CompletableFuture<Face> ready(UUID id) {
        Objects.requireNonNull(id, "id");
        Arrived arrived = players.get(id);
        return arrived == null ? fallback() : arrived.face();
    }

    public Optional<Face> faceOfName(String name) {
        Objects.requireNonNull(name, "name");
        for (Arrived arrived : players.values()) {
            if (arrived.name().equalsIgnoreCase(name)) {
                return settled(arrived.face());
            }
        }
        if (!options.get().findByName()) {
            return fallbackNow();
        }
        String key = name.toLowerCase(Locale.ROOT);
        if (!names.containsKey(key) && names.size() >= library.capacity()) {
            names.clear();
        }
        CompletableFuture<Optional<SkinAddress>> address = names.compute(
                key,
                (absent, before) -> before == null || before.isCompletedExceptionally() ? addressOf(name) : before);
        return address.state() == Future.State.SUCCESS
                ? address.resultNow().map(this::faceAt).orElseGet(this::fallbackNow)
                : fallbackNow();
    }

    private CompletableFuture<Optional<SkinAddress>> addressOf(String name) {
        return CompletableFuture.supplyAsync(() -> texturesOf(name), lane)
                .thenApply(found -> found.flatMap(this::addressIn));
    }

    private Optional<Face> faceAt(SkinAddress address) {
        return settled(library.load(address).exceptionallyCompose(unreadable -> fallback()));
    }

    public void forgetNames() {
        names.clear();
    }

    private CompletableFuture<Face> faceFor(String name, @Nullable String textures) {
        Optional<SkinAddress> address = textures == null ? Optional.empty() : addressIn(textures);
        if (address.isPresent()) {
            return library.load(address.get()).exceptionallyCompose(unreadable -> fallback());
        }
        if (textures == null && options.get().findByName()) {
            return lookUp(name);
        }
        return fallback();
    }

    private CompletableFuture<Face> lookUp(String name) {
        return CompletableFuture.supplyAsync(() -> texturesOf(name), lane)
                .thenCompose(found ->
                        found.flatMap(this::addressIn).map(library::load).orElseGet(this::fallback))
                .exceptionallyCompose(unknown -> fallback());
    }

    private Optional<String> texturesOf(String name) {
        try {
            return lookup.texturesOf(name);
        } catch (IOException unreachable) {
            throw new UncheckedIOException(unreachable);
        }
    }

    private Optional<SkinAddress> addressIn(String textures) {
        return Textures.skinUrl(textures)
                .flatMap(url -> SkinAddress.parse(url, options.get().hosts()));
    }

    private CompletableFuture<Face> fallback() {
        return fallbackAddress()
                .map(library::load)
                .orElseGet(() -> CompletableFuture.failedFuture(new IllegalStateException("no fallback skin")));
    }

    private Optional<Face> fallbackNow() {
        CompletableFuture<Face> fallback = fallback();
        return fallback.state() == Future.State.SUCCESS ? Optional.of(fallback.resultNow()) : Optional.empty();
    }

    private Optional<SkinAddress> fallbackAddress() {
        return options.get()
                .fallback()
                .flatMap(url -> SkinAddress.parse(url, options.get().hosts()));
    }

    private Optional<Face> settled(CompletableFuture<Face> face) {
        return switch (face.state()) {
            case SUCCESS -> Optional.of(face.resultNow());
            case RUNNING -> fallbackNow();
            case FAILED, CANCELLED -> Optional.empty();
        };
    }
}
