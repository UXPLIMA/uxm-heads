package com.uxplima.heads.domain;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import java.util.Objects;

public final class Face {

    public static final int SIZE = 8;

    private static final int FACE_X = 8;
    private static final int HAT_X = 40;
    private static final int TOP = 8;

    private static final int HOLE = 128;

    private final int[] rgb;

    private Face(int[] rgb) {
        this.rgb = rgb;
    }

    public static Face of(SkinImage skin, boolean hat) {
        Objects.requireNonNull(skin, "skin");
        int[] face = new int[SIZE * SIZE];
        boolean wearsHat = hat && wearsHat(skin);
        for (int y = 0; y < SIZE; y++) {
            for (int x = 0; x < SIZE; x++) {
                int base = mean(skin, FACE_X + x, TOP + y);
                int over = wearsHat ? mean(skin, HAT_X + x, TOP + y) : 0;
                face[y * SIZE + x] = over(base, over);
            }
        }
        return new Face(face);
    }

    public int rgb(int x, int y) {
        if (x < 0 || y < 0 || x >= SIZE || y >= SIZE) {
            throw new IndexOutOfBoundsException("(" + x + ", " + y + ") is outside the face");
        }
        return rgb[y * SIZE + x];
    }

    public List<Run> row(int index) {
        if (index < 0 || index >= SIZE) {
            throw new IndexOutOfBoundsException("a face has rows 0 to 7, not " + index);
        }
        List<Run> runs = new ArrayList<>();
        int start = 0;
        for (int x = 1; x <= SIZE; x++) {
            if (x == SIZE || rgb(x, index) != rgb(start, index)) {
                runs.add(new Run(rgb(start, index), x - start));
                start = x;
            }
        }
        return List.copyOf(runs);
    }

    public Face inLegacyColours() {
        int[] mapped = new int[rgb.length];
        for (int i = 0; i < rgb.length; i++) {
            mapped[i] = LegacyColour.nearest(rgb[i]).rgb();
        }
        return new Face(mapped);
    }

    private static boolean wearsHat(SkinImage skin) {
        if (!skin.legacy()) {
            return true;
        }
        int scale = skin.scale();
        for (int y = TOP * scale; y < (TOP + SIZE) * scale; y++) {
            for (int x = HAT_X * scale; x < (HAT_X + SIZE) * scale; x++) {
                if ((skin.argb(x, y) >>> 24) < HOLE) {
                    return true;
                }
            }
        }
        return false;
    }

    private static int mean(SkinImage skin, int layoutX, int layoutY) {
        int scale = skin.scale();
        long a = 0;
        long r = 0;
        long g = 0;
        long b = 0;
        for (int dy = 0; dy < scale; dy++) {
            for (int dx = 0; dx < scale; dx++) {
                int pixel = skin.argb(layoutX * scale + dx, layoutY * scale + dy);
                a += pixel >>> 24;
                r += (pixel >> 16) & 0xFF;
                g += (pixel >> 8) & 0xFF;
                b += pixel & 0xFF;
            }
        }
        int n = scale * scale;
        return (int) (a / n) << 24 | (int) (r / n) << 16 | (int) (g / n) << 8 | (int) (b / n);
    }

    private static int over(int base, int top) {
        int alpha = top >>> 24;
        return channel(base, top, alpha, 16) << 16 | channel(base, top, alpha, 8) << 8 | channel(base, top, alpha, 0);
    }

    private static int channel(int base, int top, int alpha, int shift) {
        int under = (base >> shift) & 0xFF;
        int above = (top >> shift) & 0xFF;
        return (above * alpha + under * (255 - alpha) + 127) / 255;
    }

    @Override
    public boolean equals(Object other) {
        return other instanceof Face face && Arrays.equals(face.rgb, rgb);
    }

    @Override
    public int hashCode() {
        return Arrays.hashCode(rgb);
    }
}
