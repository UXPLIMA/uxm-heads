package com.uxplima.heads.adapter.outbound;

import java.util.List;
import java.util.Optional;
import java.util.function.BooleanSupplier;
import java.util.function.IntSupplier;
import java.util.function.Supplier;

import com.uxplima.heads.application.message.Keys;
import com.uxplima.heads.domain.SkinAddress;
import com.uxplima.uxmlib.health.HealthCheck;
import com.uxplima.uxmlib.health.HealthResult;

public final class PluginHealth {

    private PluginHealth() {}

    public static HealthCheck faces(IntSupplier inMemory, IntSupplier onDisk) {
        return check(
                "faces",
                () -> HealthResult.ok(
                        Keys.DOCTOR_FACES_LOADED, "in-memory", inMemory.getAsInt(), "on-disk", onDisk.getAsInt()));
    }

    public static HealthCheck fetches(Supplier<Optional<String>> lastFailure) {
        return check(
                "fetches",
                () -> lastFailure
                        .get()
                        .map(said -> HealthResult.warn(Keys.DOCTOR_FETCHES_FAILED, "said", said))
                        .orElseGet(() -> HealthResult.ok(Keys.DOCTOR_FETCHES_FINE)));
    }

    public static HealthCheck fallback(Supplier<Optional<String>> fallback, Supplier<List<String>> hosts) {
        return check("fallback", () -> {
            Optional<String> url = fallback.get();
            if (url.isEmpty()) {
                return HealthResult.ok(Keys.DOCTOR_FALLBACK_NONE);
            }
            return SkinAddress.parse(url.get(), hosts.get()).isPresent()
                    ? HealthResult.ok(url.get())
                    : HealthResult.fail(Keys.DOCTOR_FALLBACK_REFUSED, "url", url.get());
        });
    }

    public static HealthCheck placeholders(BooleanSupplier published) {
        return check(
                "placeholders",
                () -> published.getAsBoolean()
                        ? HealthResult.ok(Keys.DOCTOR_PLACEHOLDERS_PUBLISHED)
                        : HealthResult.warn(Keys.DOCTOR_PLACEHOLDERS_ABSENT));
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
