package com.uxplima.heads.adapter.outbound;

import java.util.Objects;
import java.util.Optional;
import java.util.OptionalInt;
import java.util.UUID;
import java.util.function.Supplier;

import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.format.TextColor;
import net.kyori.adventure.text.minimessage.MiniMessage;
import net.kyori.adventure.text.minimessage.tag.Tag;
import net.kyori.adventure.text.minimessage.tag.resolver.TagResolver;

import com.uxplima.heads.adapter.outbound.PluginSettings.BedrockFace;
import com.uxplima.heads.adapter.outbound.PluginSettings.Look;
import com.uxplima.heads.domain.Face;
import com.uxplima.heads.domain.LegacyColour;
import com.uxplima.heads.domain.Run;
import com.uxplima.uxmlib.bedrock.BedrockDetector;

public final class FaceRows {

    public static final String TAG = "face";

    private static final char OPEN = '<';
    private static final char CLOSE = '>';
    private static final char END = '/';

    private final Supplier<Look> look;
    private final BedrockDetector bedrock;

    public FaceRows(Supplier<Look> look, BedrockDetector bedrock) {
        this.look = Objects.requireNonNull(look, "look");
        this.bedrock = Objects.requireNonNull(bedrock, "bedrock");
    }

    public String source(UUID reader, Optional<Face> face, int row) {
        Objects.requireNonNull(reader, "reader");
        Objects.requireNonNull(face, "face");
        if (face.isEmpty() || row < 1 || row > Face.SIZE) {
            return "";
        }
        Look now = look.get();
        if (!bedrock.isBedrock(reader)) {
            return draw(face.get(), row, now.glyph(), false);
        }
        return now.bedrock() == BedrockFace.HIDDEN
                ? ""
                : draw(face.get().inLegacyColours(), row, now.bedrockGlyph(), true);
    }

    public boolean onBedrock(UUID reader) {
        return bedrock.isBedrock(Objects.requireNonNull(reader, "reader"));
    }

    public Component component(UUID reader, Optional<Face> face, int row) {
        return MiniMessage.miniMessage().deserialize(source(reader, face, row));
    }

    public TagResolver tags(UUID reader, Optional<Face> face) {
        Objects.requireNonNull(reader, "reader");
        Objects.requireNonNull(face, "face");
        return TagResolver.resolver(TAG, (arguments, context) -> {
            OptionalInt row = arguments.hasNext() ? arguments.pop().asInt() : OptionalInt.empty();
            return Tag.selfClosingInserting(component(reader, face, row.orElse(0)));
        });
    }

    private static String draw(Face face, int row, String glyph, boolean named) {
        StringBuilder line = new StringBuilder();
        for (Run run : face.row(row - 1)) {
            String colour = named
                    ? LegacyColour.nearest(run.rgb()).chatName()
                    : TextColor.color(run.rgb()).asHexString();
            line.append(OPEN).append(colour).append(CLOSE);
            line.append(glyph.repeat(run.length()));
            line.append(OPEN).append(END).append(colour).append(CLOSE);
        }
        return line.toString();
    }
}
