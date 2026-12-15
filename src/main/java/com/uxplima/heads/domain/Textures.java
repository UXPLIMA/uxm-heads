package com.uxplima.heads.domain;

import java.nio.charset.StandardCharsets;
import java.util.Base64;
import java.util.Objects;
import java.util.Optional;

public final class Textures {

    private static final String SKIN = "\"SKIN\"";
    private static final String URL = "\"url\"";

    private Textures() {}

    public static Optional<String> skinUrl(String value) {
        Objects.requireNonNull(value, "value");
        String json;
        try {
            json = new String(Base64.getDecoder().decode(value.trim()), StandardCharsets.UTF_8);
        } catch (IllegalArgumentException notBase64) {
            return Optional.empty();
        }
        int skin = json.indexOf(SKIN);
        if (skin < 0) {
            return Optional.empty();
        }
        int end = json.indexOf('}', skin);
        int url = json.indexOf(URL, skin);
        if (url < 0 || (end >= 0 && url > end)) {
            return Optional.empty();
        }
        return quoted(json, json.indexOf(':', url + URL.length())).map(address -> address.replace("\\/", "/"));
    }

    private static Optional<String> quoted(String json, int from) {
        if (from < 0) {
            return Optional.empty();
        }
        int open = json.indexOf('"', from);
        int close = open < 0 ? -1 : json.indexOf('"', open + 1);
        return close < 0 ? Optional.empty() : Optional.of(json.substring(open + 1, close));
    }
}
