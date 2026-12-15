package com.uxplima.heads.domain;

import java.net.URI;
import java.net.URISyntaxException;
import java.util.Collection;
import java.util.Locale;
import java.util.Objects;
import java.util.Optional;
import java.util.regex.Pattern;

import org.jspecify.annotations.Nullable;

public record SkinAddress(String url, String texture) {

    private static final Pattern TEXTURE = Pattern.compile("[A-Za-z0-9_-]{1,128}");

    private static final String PNG = ".png";

    public SkinAddress {
        Objects.requireNonNull(url, "url");
        Objects.requireNonNull(texture, "texture");
        if (!TEXTURE.matcher(texture).matches()) {
            throw new IllegalArgumentException("a texture name holds letters, digits, '-' and '_', got " + texture);
        }
    }

    public static Optional<SkinAddress> parse(String url, Collection<String> hosts) {
        Objects.requireNonNull(url, "url");
        Objects.requireNonNull(hosts, "hosts");
        URI uri;
        try {
            uri = new URI(url.trim());
        } catch (URISyntaxException notAnAddress) {
            return Optional.empty();
        }
        if (!isWeb(uri.getScheme()) || !allowed(uri.getHost(), hosts)) {
            return Optional.empty();
        }
        return textureOf(uri.getPath()).map(texture -> new SkinAddress(uri.toString(), texture));
    }

    private static boolean isWeb(@Nullable String scheme) {
        return "http".equalsIgnoreCase(scheme) || "https".equalsIgnoreCase(scheme);
    }

    private static boolean allowed(@Nullable String host, Collection<String> hosts) {
        if (host == null) {
            return false;
        }
        String wanted = host.toLowerCase(Locale.ROOT);
        return hosts.stream()
                .anyMatch(each -> each.trim().toLowerCase(Locale.ROOT).equals(wanted));
    }

    private static Optional<String> textureOf(@Nullable String path) {
        if (path == null) {
            return Optional.empty();
        }
        String last = path.substring(path.lastIndexOf('/') + 1);
        if (last.toLowerCase(Locale.ROOT).endsWith(PNG)) {
            last = last.substring(0, last.length() - PNG.length());
        }
        return TEXTURE.matcher(last).matches() ? Optional.of(last) : Optional.empty();
    }
}
