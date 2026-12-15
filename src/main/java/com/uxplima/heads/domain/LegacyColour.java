package com.uxplima.heads.domain;

import java.util.Locale;

public enum LegacyColour {
    BLACK(0x000000),
    DARK_BLUE(0x0000AA),
    DARK_GREEN(0x00AA00),
    DARK_AQUA(0x00AAAA),
    DARK_RED(0xAA0000),
    DARK_PURPLE(0xAA00AA),
    GOLD(0xFFAA00),
    GRAY(0xAAAAAA),
    DARK_GRAY(0x555555),
    BLUE(0x5555FF),
    GREEN(0x55FF55),
    AQUA(0x55FFFF),
    RED(0xFF5555),
    LIGHT_PURPLE(0xFF55FF),
    YELLOW(0xFFFF55),
    WHITE(0xFFFFFF);

    private final int rgb;

    private final double lightness;
    private final double greenRed;
    private final double blueYellow;

    LegacyColour(int rgb) {
        this.rgb = rgb;
        Lab lab = Lab.of(rgb);
        this.lightness = lab.lightness();
        this.greenRed = lab.greenRed();
        this.blueYellow = lab.blueYellow();
    }

    public int rgb() {
        return rgb;
    }

    public String chatName() {
        return name().toLowerCase(Locale.ROOT);
    }

    public static LegacyColour nearest(int rgb) {
        Lab wanted = Lab.of(rgb);
        LegacyColour best = BLACK;
        double bestDistance = Double.MAX_VALUE;
        for (LegacyColour colour : values()) {
            double distance = wanted.distance(new Lab(colour.lightness, colour.greenRed, colour.blueYellow));
            if (distance < bestDistance) {
                best = colour;
                bestDistance = distance;
            }
        }
        return best;
    }

    private record Lab(double lightness, double greenRed, double blueYellow) {

        private static final double WHITE_X = 0.95047;
        private static final double WHITE_Z = 1.08883;

        static Lab of(int rgb) {
            double r = linear((rgb >> 16) & 0xFF);
            double g = linear((rgb >> 8) & 0xFF);
            double b = linear(rgb & 0xFF);
            double x = (0.4124 * r + 0.3576 * g + 0.1805 * b) / WHITE_X;
            double y = 0.2126 * r + 0.7152 * g + 0.0722 * b;
            double z = (0.0193 * r + 0.1192 * g + 0.9505 * b) / WHITE_Z;
            double fx = f(x);
            double fy = f(y);
            double fz = f(z);
            return new Lab(116 * fy - 16, 500 * (fx - fy), 200 * (fy - fz));
        }

        double distance(Lab other) {
            double dl = lightness - other.lightness;
            double da = greenRed - other.greenRed;
            double db = blueYellow - other.blueYellow;
            return dl * dl + da * da + db * db;
        }

        private static double linear(int channel) {
            double c = channel / 255.0;
            return c <= 0.04045 ? c / 12.92 : Math.pow((c + 0.055) / 1.055, 2.4);
        }

        private static double f(double t) {
            return t > 0.008856 ? Math.cbrt(t) : 7.787 * t + 16.0 / 116.0;
        }
    }
}
