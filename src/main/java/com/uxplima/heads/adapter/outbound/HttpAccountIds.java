package com.uxplima.heads.adapter.outbound;

import java.io.IOException;
import java.net.URI;
import java.net.URLEncoder;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.nio.charset.StandardCharsets;
import java.time.Duration;
import java.util.Objects;
import java.util.Optional;
import java.util.UUID;
import java.util.function.Supplier;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

public final class HttpAccountIds implements PaperNameLookup.AccountIds, AutoCloseable {

    public static final String ACCOUNT_SERVICE = "https://api.mojang.com/users/profiles/minecraft/";

    private static final int FOUND = 200;
    private static final int NO_CONTENT = 204;
    private static final int NOT_FOUND = 404;

    private static final Pattern ID = Pattern.compile("\"id\"\\s*:\\s*\"([0-9a-fA-F]{32})\"");

    private final String base;
    private final Supplier<Duration> timeout;
    private final HttpClient client;

    public HttpAccountIds(String base, Supplier<Duration> timeout) {
        this.base = Objects.requireNonNull(base, "base");
        this.timeout = Objects.requireNonNull(timeout, "timeout");
        this.client = HttpClient.newBuilder()
                .followRedirects(HttpClient.Redirect.NEVER)
                .connectTimeout(timeout.get())
                .build();
    }

    @Override
    public Optional<UUID> idOf(String name) throws IOException {
        Objects.requireNonNull(name, "name");
        HttpRequest request = HttpRequest.newBuilder(URI.create(base + URLEncoder.encode(name, StandardCharsets.UTF_8)))
                .timeout(timeout.get())
                .GET()
                .build();
        HttpResponse<String> response;
        try {
            response = client.send(request, HttpResponse.BodyHandlers.ofString(StandardCharsets.UTF_8));
        } catch (InterruptedException interrupted) {
            Thread.currentThread().interrupt();
            throw new IOException("the lookup of " + name + " was interrupted", interrupted);
        }
        return switch (response.statusCode()) {
            case FOUND -> idIn(response.body());
            case NO_CONTENT, NOT_FOUND -> Optional.empty();
            default -> throw new IOException("the account service answered " + response.statusCode() + " for " + name);
        };
    }

    private static Optional<UUID> idIn(String body) {
        Matcher id = ID.matcher(body);
        if (!id.find()) {
            return Optional.empty();
        }
        String hex = id.group(1);
        return Optional.of(UUID.fromString(hex.substring(0, 8)
                + '-'
                + hex.substring(8, 12)
                + '-'
                + hex.substring(12, 16)
                + '-'
                + hex.substring(16, 20)
                + '-'
                + hex.substring(20)));
    }

    @Override
    public void close() {
        client.close();
    }
}
