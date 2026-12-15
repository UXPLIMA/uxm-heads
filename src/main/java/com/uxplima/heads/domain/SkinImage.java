package com.uxplima.heads.domain;

import java.util.Arrays;
import java.util.Objects;

public final class SkinImage {

    static final int BASE = 64;

    private final int width;
    private final int height;
    private final int[] argb;

    private SkinImage(int width, int height, int[] argb) {
        this.width = width;
        this.height = height;
        this.argb = argb;
    }

    public static SkinImage of(int width, int height, int[] argb) {
        Objects.requireNonNull(argb, "argb");
        if (width < BASE || width % BASE != 0) {
            throw new IllegalArgumentException("a skin is a multiple of 64 wide, this one is " + width);
        }
        if (height != width && height * 2 != width) {
            throw new IllegalArgumentException(
                    "a skin is as high as it is wide, or half that, this one is " + width + " by " + height);
        }
        if (argb.length != width * height) {
            throw new IllegalArgumentException(
                    "a " + width + " by " + height + " skin holds " + width * height + " pixels, not " + argb.length);
        }
        return new SkinImage(width, height, argb.clone());
    }

    public int width() {
        return width;
    }

    public int height() {
        return height;
    }

    public int scale() {
        return width / BASE;
    }

    public boolean legacy() {
        return height * 2 == width;
    }

    public int argb(int x, int y) {
        if (x < 0 || y < 0 || x >= width || y >= height) {
            throw new IndexOutOfBoundsException("(" + x + ", " + y + ") is outside " + width + " by " + height);
        }
        return argb[y * width + x];
    }

    @Override
    public boolean equals(Object other) {
        return other instanceof SkinImage image
                && image.width == width
                && image.height == height
                && Arrays.equals(image.argb, argb);
    }

    @Override
    public int hashCode() {
        return 31 * (31 * width + height) + Arrays.hashCode(argb);
    }
}
