package com.uxplima.heads.adapter.outbound;

import java.util.Objects;
import java.util.Optional;

import com.destroystokyo.paper.profile.PlayerProfile;
import com.destroystokyo.paper.profile.ProfileProperty;

public final class ProfileTextures {

    private static final String TEXTURES = "textures";

    private ProfileTextures() {}

    public static Optional<String> of(PlayerProfile profile) {
        Objects.requireNonNull(profile, "profile");
        return profile.getProperties().stream()
                .filter(property -> TEXTURES.equals(property.getName()))
                .map(ProfileProperty::getValue)
                .findFirst();
    }
}
