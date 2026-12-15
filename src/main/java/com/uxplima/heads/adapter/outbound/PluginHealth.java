package com.uxplima.heads.adapter.outbound;

import java.util.List;
import java.util.Optional;
import java.util.function.BooleanSupplier;
import java.util.function.IntSupplier;
import java.util.function.Supplier;

import com.uxplima.heads.domain.SkinAddress;
import com.uxplima.uxmlib.health.HealthCheck;
import com.uxplima.uxmlib.health.HealthResult;

public final class PluginHealth {

    private PluginHealth() {}

    public static HealthCheck faces(IntSupplier inMemory, IntSupplier onDisk) {
        return check(
                "faces",
                () -> HealthResult.ok(
                        inMemory.getAsInt() + " in memory, " + onDisk.getAsInt() + " skins kept on disk"));
    }

    public static HealthCheck fetches(Supplier<Optional<String>> lastFailure) {
        return check(
                "fetches",
                () -> lastFailure
                        .get()
                        .map(said -> HealthResult.warn("the last skin that could not be read: " + said))
                        .orElseGet(() -> HealthResult.ok("every skin asked for was read")));
    }

    public static HealthCheck fallback(Supplier<Optional<String>> fallback, Supplier<List<String>> hosts) {
        return check("fallback", () -> {
            Optional<String> url = fallback.get();
            if (url.isEmpty()) {
                return HealthResult.ok("none: a player without a skin has no face");
            }
            return SkinAddress.parse(url.get(), hosts.get()).isPresent()
                    ? HealthResult.ok(url.get())
                    : HealthResult.fail(url.get() + " is not an address on a host under skins.hosts");
        });
    }

    public static HealthCheck placeholders(BooleanSupplier published) {
        return check(
                "placeholders",
                () -> published.getAsBoolean()
                        ? HealthResult.ok("%uxmheads_...% answers in every plugin that reads PlaceholderAPI")
                        : HealthResult.warn(
                                "PlaceholderAPI is not on the server, so only this plugin's own lines draw faces"));
    }

    private static HealthCheck check(String name, Supplier<HealthResult> answer) {
        return new HealthCheck() {

            @Override
            public String name() {
                return name;
            }

            @Override
            public HealthResult check() {
                return answer.get();
            }
        };
    }
}
