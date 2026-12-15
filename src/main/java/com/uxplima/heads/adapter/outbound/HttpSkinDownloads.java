package com.uxplima.heads.adapter.outbound;

import java.io.IOException;
import java.io.InputStream;
import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.time.Duration;
import java.util.Objects;
import java.util.function.Supplier;

import com.uxplima.heads.application.port.SkinDownloads;
import com.uxplima.heads.domain.SkinAddress;

public final class HttpSkinDownloads implements SkinDownloads, AutoCloseable {

    private static final int LARGEST = 1024 * 1024;

    private static final int OK = 200;

    private final Supplier<Duration> timeout;
    private final HttpClient client;

    public HttpSkinDownloads(Supplier<Duration> timeout) {
        this.timeout = Objects.requireNonNull(timeout, "timeout");
        this.client = HttpClient.newBuilder()
                .followRedirects(HttpClient.Redirect.NEVER)
                .connectTimeout(timeout.get())
                .build();
    }

    @Override
    public byte[] fetch(SkinAddress address) throws IOException {
        Objects.requireNonNull(address, "address");
        HttpRequest request = HttpRequest.newBuilder(URI.create(address.url()))
                .timeout(timeout.get())
                .GET()
                .build();
        HttpResponse<InputStream> response;
        try {
            response = client.send(request, HttpResponse.BodyHandlers.ofInputStream());
        } catch (InterruptedException interrupted) {
            Thread.currentThread().interrupt();
            throw new IOException("the fetch of " + address.url() + " was interrupted", interrupted);
        }
        try (InputStream body = response.body()) {
            if (response.statusCode() != OK) {
                throw new IOException(address.url() + " answered " + response.statusCode());
            }
            byte[] file = body.readNBytes(LARGEST + 1);
            if (file.length > LARGEST) {
                throw new IOException(address.url() + " is larger than any skin");
            }
            return file;
        }
    }

    @Override
    public void close() {
        client.close();
    }
}
