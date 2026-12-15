package com.uxplima.heads.application.port;

import java.io.IOException;
import java.util.Optional;

public interface NameLookup {

    Optional<String> texturesOf(String name) throws IOException;
}
