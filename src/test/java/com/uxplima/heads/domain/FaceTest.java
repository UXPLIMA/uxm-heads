package com.uxplima.heads.domain;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import java.util.Arrays;
import java.util.List;

import org.junit.jupiter.api.Test;

class FaceTest {

    private static final int SKIN_TONE = 0xFFC08060;
    private static final int HAT_RED = 0xFFFF0000;

    private static SkinImage skin(int width, int height, int hatPixel) {
        return skin(width, height, hatPixel, 4);
    }

    private static SkinImage skin(int width, int height, int hatPixel, int hatColumns) {
        int scale = width / 64;
        int[] pixels = new int[width * height];
        for (int y = 8 * scale; y < 16 * scale; y++) {
            for (int x = 8 * scale; x < 16 * scale; x++) {
                pixels[y * width + x] = SKIN_TONE;
            }
            for (int x = 40 * scale; x < (40 + hatColumns) * scale; x++) {
                pixels[y * width + x] = hatPixel;
            }
        }
        return SkinImage.of(width, height, pixels);
    }

    @Test
    void theFaceIsTheEightByEightSquareOfTheSkin() {
        Face face = Face.of(skin(64, 64, 0), false);

        assertThat(face.rgb(0, 0)).isEqualTo(SKIN_TONE & 0xFFFFFF);
        assertThat(face.row(3)).containsExactly(new Run(SKIN_TONE & 0xFFFFFF, 8));
    }

    @Test
    void theHatLayerIsDrawnOverTheFaceWhenAsked() {
        Face face = Face.of(skin(64, 64, HAT_RED), true);

        assertThat(face.row(0)).containsExactly(new Run(0xFF0000, 4), new Run(SKIN_TONE & 0xFFFFFF, 4));
        assertThat(Face.of(skin(64, 64, HAT_RED), false).rgb(0, 0)).isEqualTo(SKIN_TONE & 0xFFFFFF);
    }

    @Test
    void anOldSkinWithAnOpaqueHatAreaWearsNoHat() {
        assertThat(Face.of(skin(64, 32, HAT_RED, 8), true).rgb(0, 0)).isEqualTo(SKIN_TONE & 0xFFFFFF);
        assertThat(Face.of(skin(64, 32, HAT_RED, 4), true).rgb(0, 0)).isEqualTo(0xFF0000);
    }

    @Test
    void aHighResolutionSkinIsAveragedDownToEightPixels() {
        Face face = Face.of(skin(128, 128, 0), false);

        assertThat(face.row(7)).containsExactly(new Run(SKIN_TONE & 0xFFFFFF, 8));
    }

    @Test
    void aSkinOfTheWrongSizeIsRefused() {
        assertThatThrownBy(() -> SkinImage.of(60, 60, new int[3600])).isInstanceOf(IllegalArgumentException.class);
        assertThatThrownBy(() -> SkinImage.of(64, 48, new int[64 * 48])).isInstanceOf(IllegalArgumentException.class);
        assertThatThrownBy(() -> SkinImage.of(64, 64, new int[10])).isInstanceOf(IllegalArgumentException.class);
    }

    @Test
    void legacyColoursMapEveryPixelToTheNearestOfTheSixteen() {
        assertThat(LegacyColour.nearest(0xFF5050)).isEqualTo(LegacyColour.RED);
        assertThat(LegacyColour.nearest(0x0000A8)).isEqualTo(LegacyColour.DARK_BLUE);
        Face legacy = Face.of(skin(64, 64, 0), false).inLegacyColours();
        List<Integer> sixteen =
                Arrays.stream(LegacyColour.values()).map(LegacyColour::rgb).toList();

        assertThat(sixteen).contains(legacy.rgb(4, 4));
    }
}
