package com.uxplima.heads.adapter.outbound;

import java.io.IOException;
import java.util.Objects;
import java.util.Optional;
import java.util.UUID;
import java.util.regex.Pattern;

import org.bukkit.Server;

import com.destroystokyo.paper.profile.PlayerProfile;
import com.uxplima.heads.application.port.NameLookup;

public final class PaperNameLookup implements NameLookup {

    public interface AccountIds {

        Optional<UUID> idOf(String name) throws IOException;
    }

    private static final Pattern ACCOUNT = Pattern.compile("[A-Za-z0-9_]{1,16}");

    private final Server server;
    private final AccountIds ids;

    public PaperNameLookup(Server server, AccountIds ids) {
        this.server = Objects.requireNonNull(server, "server");
        this.ids = Objects.requireNonNull(ids, "ids");
    }

    @Override
    public Optional<String> texturesOf(String name) throws IOException {
        Objects.requireNonNull(name, "name");
        if (!ACCOUNT.matcher(name).matches()) {
            return Optional.empty();
        }
        Optional<UUID> id = ids.idOf(name);
        if (id.isEmpty()) {
            return Optional.empty();
        }
        PlayerProfile profile = server.createProfile(id.get(), name);
        try {
            return profile.complete(true, true) ? ProfileTextures.of(profile) : Optional.empty();
        } catch (RuntimeException unreachable) {
            throw new IOException("the profile service did not answer for " + name, unreachable);
        }
    }
}
