package com.uxplima.heads.application.port;

import java.io.IOException;
import java.time.Duration;
import java.util.Optional;

public interface SkinFiles {

    Optional<byte[]> read(String texture) throws IOException;

    void write(String texture, byte[] file) throws IOException;

    int forgetUnusedFor(Duration age) throws IOException;

    int count();
}
