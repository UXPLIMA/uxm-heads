package com.uxplima.heads.application.port;

import java.io.IOException;

import com.uxplima.heads.domain.SkinImage;

public interface SkinDecoder {

    SkinImage decode(byte[] file) throws IOException;
}
