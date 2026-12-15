package com.uxplima.heads.adapter.outbound;

import java.awt.image.BufferedImage;
import java.io.ByteArrayInputStream;
import java.io.IOException;
import java.util.Iterator;
import java.util.Objects;

import javax.imageio.ImageIO;
import javax.imageio.ImageReader;
import javax.imageio.stream.ImageInputStream;

import com.uxplima.heads.application.port.SkinDecoder;
import com.uxplima.heads.domain.SkinImage;

public final class ImageIoSkinDecoder implements SkinDecoder {

    private static final int WIDEST = 1024;

    @Override
    public SkinImage decode(byte[] file) throws IOException {
        Objects.requireNonNull(file, "file");
        try (ImageInputStream in = ImageIO.createImageInputStream(new ByteArrayInputStream(file))) {
            Iterator<ImageReader> readers = in == null ? null : ImageIO.getImageReaders(in);
            if (readers == null || !readers.hasNext()) {
                throw new IOException("the file is not a picture");
            }
            ImageReader reader = readers.next();
            try {
                reader.setInput(in, true, true);
                int width = reader.getWidth(0);
                int height = reader.getHeight(0);
                if (width > WIDEST || height > WIDEST) {
                    throw new IOException(
                            "a skin is at most " + WIDEST + " wide, this one is " + width + " by " + height);
                }
                return pixels(reader.read(0));
            } finally {
                reader.dispose();
            }
        }
    }

    private static SkinImage pixels(BufferedImage image) throws IOException {
        int width = image.getWidth();
        int height = image.getHeight();
        int[] argb = image.getRGB(0, 0, width, height, null, 0, width);
        try {
            return SkinImage.of(width, height, argb);
        } catch (IllegalArgumentException notASkin) {
            throw new IOException(notASkin.getMessage(), notASkin);
        }
    }
}
