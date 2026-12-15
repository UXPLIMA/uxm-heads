package com.uxplima.heads.application;

import static org.assertj.core.api.Assertions.assertThat;

import java.io.IOException;
import java.time.Duration;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.concurrent.CompletableFuture;

import com.uxplima.heads.application.port.SkinFiles;
import com.uxplima.heads.domain.Face;
import com.uxplima.heads.domain.SkinAddress;
import com.uxplima.heads.domain.SkinImage;
import org.junit.jupiter.api.Test;

class FaceLibraryTest {

    private static final SkinAddress STEVE = new SkinAddress("http://textures.minecraft.net/texture/steve", "steve");
    private static final byte[] GOOD = {1};
    private static final byte[] BROKEN = {9};

    private final Map<String, byte[]> kept = new HashMap<>();
    private int downloads;
    private boolean offline;

    private final SkinFiles files = new SkinFiles() {
        @Override
        public Optional<byte[]> read(String texture) {
            return Optional.ofNullable(kept.get(texture));
        }

        @Override
        public void write(String texture, byte[] file) {
            kept.put(texture, file);
        }

        @Override
        public int forgetUnusedFor(Duration age) {
            return 0;
        }

        @Override
        public int count() {
            return kept.size();
        }
    };

    private FaceLibrary library(int memory) {
        return new FaceLibrary(
                address -> {
                    if (offline) {
                        throw new IOException("no network");
                    }
                    downloads++;
                    return GOOD;
                },
                file -> {
                    if (file[0] == BROKEN[0]) {
                        throw new IOException("not a png");
                    }
                    return SkinImage.of(64, 64, new int[64 * 64]);
                },
                files,
                Runnable::run,
                () -> new FaceLibrary.Options(true, memory));
    }

    @Test
    void aFaceIsDownloadedOnceThenServedFromMemoryAndFromDisk() {
        FaceLibrary library = library(10);

        Face first = library.load(STEVE).join();
        library.load(STEVE).join();
        library.forgetFaces();
        Face again = library.load(STEVE).join();

        assertThat(downloads).isEqualTo(1);
        assertThat(kept).containsKey("steve");
        assertThat(again).isEqualTo(first);
    }

    @Test
    void aBrokenKeptCopyIsFetchedAgain() {
        kept.put("steve", BROKEN);

        library(10).load(STEVE).join();

        assertThat(downloads).isEqualTo(1);
        assertThat(kept.get("steve")).isEqualTo(GOOD);
    }

    @Test
    void aFailedDownloadFailsTheFaceAndSaysWhy() {
        offline = true;
        FaceLibrary library = library(10);

        CompletableFuture<Face> face = library.load(STEVE);

        assertThat(face).isCompletedExceptionally();
        assertThat(library.lastFailure())
                .hasValueSatisfying(reason -> assertThat(reason).contains("no network"));
    }

    @Test
    void memoryKeepsOnlyAsManyFacesAsConfigured() {
        FaceLibrary library = library(1);

        for (String name : List.of("a", "b", "c")) {
            library.load(new SkinAddress("http://textures.minecraft.net/texture/" + name, name))
                    .join();
        }

        assertThat(library.size()).isEqualTo(1);
    }
}
