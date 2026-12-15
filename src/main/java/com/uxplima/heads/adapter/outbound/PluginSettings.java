package com.uxplima.heads.adapter.outbound;

import java.nio.file.Files;
import java.nio.file.Path;
import java.time.Duration;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.Objects;
import java.util.Optional;

import com.uxplima.heads.application.FaceLibrary;
import com.uxplima.heads.application.PlayerFaces;
import com.uxplima.uxmlib.common.Durations;
import com.uxplima.uxmlib.config.HoconConfig;
import com.uxplima.uxmlib.text.language.LanguageSettings;
import org.jspecify.annotations.Nullable;

public final class PluginSettings {

    private static final String BLOCK = "\u2588";

    private static final String MOJANG = "textures.minecraft.net";

    public static boolean bringUpToDate(Path file, ClassLoader resources) {
        Objects.requireNonNull(file, "file");
        Objects.requireNonNull(resources, "resources");
        if (!Files.isRegularFile(file)) {
            return false;
        }
        return HoconConfig.load(file).mergeDefaults("config.conf", resources);
    }

    public record Snapshot(LanguageSettings language, Look look, Skins skins, Welcome welcome) {

        public Snapshot {
            Objects.requireNonNull(language, "language");
            Objects.requireNonNull(look, "look");
            Objects.requireNonNull(skins, "skins");
            Objects.requireNonNull(welcome, "welcome");
        }

        public Locale defaultLocale() {
            return language.defaultLocale();
        }

        public FaceLibrary.Options library() {
            return new FaceLibrary.Options(look.hat(), skins.memory());
        }

        public PlayerFaces.Options players() {
            return new PlayerFaces.Options(skins.hosts(), look.fallback(), skins.findByName());
        }
    }

    public enum BedrockFace {
        PALETTE,
        HIDDEN
    }

    public record Look(String glyph, boolean hat, Optional<String> fallback, BedrockFace bedrock, String bedrockGlyph) {

        public Look {
            glyph = checkedGlyph("face.glyph", glyph);
            bedrockGlyph = checkedGlyph("bedrock.glyph", bedrockGlyph);
            Objects.requireNonNull(fallback, "fallback");
            Objects.requireNonNull(bedrock, "bedrock");
        }
    }

    public record Skins(
            List<String> hosts, boolean findByName, Duration timeout, Duration waitAtLogin, int keepDays, int memory) {

        public Skins {
            hosts = List.copyOf(hosts);
            Objects.requireNonNull(timeout, "timeout");
            Objects.requireNonNull(waitAtLogin, "waitAtLogin");
            if (timeout.isZero() || timeout.isNegative()) {
                throw new IllegalArgumentException("skins.timeout must be longer than nothing, got " + timeout);
            }
            if (keepDays < 1) {
                throw new IllegalArgumentException("skins.keep-days must be at least 1, got " + keepDays);
            }
            if (memory < 1) {
                throw new IllegalArgumentException("skins.memory must be at least 1, got " + memory);
            }
        }
    }

    public record Welcome(boolean enabled, Duration delay, List<String> firstJoin, List<String> join) {

        public Welcome {
            Objects.requireNonNull(delay, "delay");
            firstJoin = List.copyOf(firstJoin);
            join = List.copyOf(join);
        }

        public List<String> effectsFor(boolean firstJoin) {
            return firstJoin && !this.firstJoin.isEmpty() ? this.firstJoin : join;
        }
    }

    private static String checkedGlyph(String path, String glyph) {
        Objects.requireNonNull(glyph, path);
        if (glyph.isEmpty() || glyph.codePointCount(0, glyph.length()) != 1) {
            throw new IllegalArgumentException(path + " is one character, got '" + glyph + "'");
        }
        if (glyph.equals("<") || glyph.equals(">") || glyph.equals("\\")) {
            throw new IllegalArgumentException(path + " cannot be a bracket or a backslash, got '" + glyph + "'");
        }
        return glyph;
    }

    private final Path file;

    private volatile Snapshot current;

    public PluginSettings(Path file) {
        this.file = Objects.requireNonNull(file, "file");
        this.current = read();
    }

    public Snapshot current() {
        return current;
    }

    private final List<Runnable> afterReload = new ArrayList<>();

    public void afterReload(Runnable action) {
        afterReload.add(Objects.requireNonNull(action, "action"));
    }

    public void reload() {
        this.current = read();
        for (Runnable action : afterReload) {
            action.run();
        }
    }

    private Snapshot read() {
        HoconConfig config = HoconConfig.load(file);
        return new Snapshot(language(config), look(config), skins(config), welcome(config));
    }

    private static Look look(HoconConfig config) {
        String fallback = config.getString("face.fallback", "").trim();
        return new Look(
                config.getString("face.glyph", BLOCK),
                config.getBoolean("face.hat", true),
                fallback.isEmpty() ? Optional.empty() : Optional.of(fallback),
                bedrockFace(config.getString("bedrock.face", "palette")),
                config.getString("bedrock.glyph", BLOCK));
    }

    private static BedrockFace bedrockFace(String value) {
        return switch (value.trim().toLowerCase(Locale.ROOT)) {
            case "palette" -> BedrockFace.PALETTE;
            case "hidden" -> BedrockFace.HIDDEN;
            default -> throw new IllegalArgumentException("bedrock.face is palette or hidden, got '" + value + "'");
        };
    }

    private static Skins skins(HoconConfig config) {
        List<String> hosts = config.nodeAt("skins", "hosts").virtual()
                ? List.of(MOJANG)
                : config.getList("skins.hosts", String.class);
        return new Skins(
                hosts,
                config.getBoolean("skins.find-by-name", true),
                duration(config, "skins.timeout", "5s"),
                duration(config, "skins.wait-at-login", "2s"),
                config.getInt("skins.keep-days", 30),
                config.getInt("skins.memory", 1000));
    }

    private static Welcome welcome(HoconConfig config) {
        return new Welcome(
                config.getBoolean("welcome.enabled", true),
                duration(config, "welcome.delay", "500ms"),
                config.getList("welcome.first-join", String.class),
                config.getList("welcome.join", String.class));
    }

    private static Duration duration(HoconConfig config, String path, String fallback) {
        String value = config.getString(path, fallback);
        return Durations.tryParse(value)
                .orElseThrow(
                        () -> new IllegalArgumentException(path + " is a duration such as 2s, got '" + value + "'"));
    }

    private static LanguageSettings language(HoconConfig config) {
        return new LanguageSettings(
                localeOf(config.getString("language.default", "en"), Locale.ENGLISH),
                config.getBoolean("language.follow-client", true),
                forcedLocale(config.getString("language.force", "")));
    }

    private static @Nullable Locale forcedLocale(String tag) {
        return tag.isBlank() ? null : localeOf(tag, Locale.ENGLISH);
    }

    private static Locale localeOf(String tag, Locale fallback) {
        Locale locale = Locale.forLanguageTag(tag.trim().replace('_', '-'));
        return locale.getLanguage().isEmpty() ? fallback : locale;
    }
}
