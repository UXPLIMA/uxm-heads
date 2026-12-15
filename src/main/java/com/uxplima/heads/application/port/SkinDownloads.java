package com.uxplima.heads.application.port;

import java.io.IOException;

import com.uxplima.heads.domain.SkinAddress;

public interface SkinDownloads {

    byte[] fetch(SkinAddress address) throws IOException;
}
