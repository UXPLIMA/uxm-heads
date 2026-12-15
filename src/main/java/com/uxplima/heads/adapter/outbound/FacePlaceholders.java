package com.uxplima.heads.adapter.outbound;

import java.util.Objects;
import java.util.Optional;
import java.util.UUID;
import java.util.regex.Pattern;

import org.bukkit.OfflinePlayer;
import org.bukkit.entity.Player;

import net.kyori.adventure.text.minimessage.MiniMessage;
import net.kyori.adventure.text.serializer.legacy.LegacyComponentSerializer;

import com.uxplima.heads.application.PlayerFaces;
import com.uxplima.heads.domain.Face;
import com.uxplima.uxmlib.hook.placeholder.PlaceholderProvider;
import com.uxplima.uxmlib.hook.placeholder.RelationalPlaceholderProvider;
import org.jspecify.annotations.Nullable;

public final class FacePlaceholders implements PlaceholderProvider, RelationalPlaceholderProvider {

    public static final String IDENTIFIER = "uxmheads";

    private static final String FACE = "face";
    private static final String HEAD = "head";
    private static final String LEGACY = "legacy";

    private static final LegacyComponentSerializer SECTION_HEX = LegacyComponentSerializer.builder()
            .character(LegacyComponentSerializer.SECTION_CHAR)
            .hexColors()
            .useUnusualXRepeatedCharacterHexFormat()
            .build();

    private static final char SEPARATOR = '_';

    private static final Pattern ACCOUNT = Pattern.compile("[A-Za-z0-9_]{1,16}");

    private static final UUID NOBODY = new UUID(0L, 0L);

    private final PlayerFaces faces;
    private final FaceRows rows;

    public FacePlaceholders(PlayerFaces faces, FaceRows rows) {
        this.faces = Objects.requireNonNull(faces, "faces");
        this.rows = Objects.requireNonNull(rows, "rows");
    }

    @Override
    public @Nullable String onRequest(@Nullable OfflinePlayer player, String params) {
        Objects.requireNonNull(params, "params");
        UUID reader = player == null ? NOBODY : player.getUniqueId();
        return answer(reader, player == null ? null : player.getName(), reader, params);
    }

    @Override
    public @Nullable String onRequest(Player viewer, Player target, String params) {
        Objects.requireNonNull(viewer, "viewer");
        Objects.requireNonNull(target, "target");
        Objects.requireNonNull(params, "params");
        return answer(viewer.getUniqueId(), target.getName(), target.getUniqueId(), params);
    }

    private @Nullable String answer(UUID reader, @Nullable String subjectName, UUID subject, String params) {
        String[] parts = params.split(String.valueOf(SEPARATOR), 2);
        return switch (parts[0]) {
            case FACE -> face(reader, subject, parts.length > 1 ? parts[1] : "");
            case LEGACY -> legacy(reader, subject, parts.length > 1 ? parts[1] : "");
            case HEAD -> rows.onBedrock(reader) ? "" : head(parts.length > 1 ? parts[1] : subjectName);
            default -> null;
        };
    }

    private @Nullable String face(UUID reader, UUID subject, String rest) {
        String[] parts = rest.split(String.valueOf(SEPARATOR), 2);
        int row;
        try {
            row = Integer.parseInt(parts[0]);
        } catch (NumberFormatException notARow) {
            return null;
        }
        Optional<Face> face = parts.length > 1 ? faces.faceOfName(parts[1]) : faces.faceOf(subject);
        return rows.source(reader, face, row);
    }

    private @Nullable String legacy(UUID reader, UUID subject, String rest) {
        String[] parts = rest.split(String.valueOf(SEPARATOR), 2);
        if (!FACE.equals(parts[0])) {
            return null;
        }
        String markup = face(reader, subject, parts.length > 1 ? parts[1] : "");
        return markup == null
                ? null
                : SECTION_HEX.serialize(MiniMessage.miniMessage().deserialize(markup));
    }

    private String head(@Nullable String name) {
        if (name == null || !ACCOUNT.matcher(name).matches()) {
            return "";
        }
        return '<' + HEAD + ':' + name + '>';
    }
}
