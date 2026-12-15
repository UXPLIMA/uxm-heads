package com.uxplima.heads.domain;

import static org.assertj.core.api.Assertions.assertThat;

import java.nio.charset.StandardCharsets;
import java.util.Base64;
import java.util.List;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;

class SkinAddressTest {

    private static final List<String> MOJANG = List.of("textures.minecraft.net");

    @Test
    void aSkinOnAnAllowedHostIsReadWithItsTextureName() {
        assertThat(SkinAddress.parse("http://textures.minecraft.net/texture/abc123", MOJANG))
                .contains(new SkinAddress("http://textures.minecraft.net/texture/abc123", "abc123"));
        assertThat(SkinAddress.parse(" https://TEXTURES.minecraft.net/texture/abc123.png ", MOJANG))
                .hasValueSatisfying(address -> assertThat(address.texture()).isEqualTo("abc123"));
    }

    @ParameterizedTest
    @ValueSource(
            strings = {
                "http://evil.example/texture/abc123",
                "http://textures.minecraft.net.evil.example/texture/abc123",
                "file:///etc/passwd",
                "ftp://textures.minecraft.net/texture/abc123",
                "http://textures.minecraft.net/",
                "not a url at all"
            })
    void anythingElseIsNeverFetched(String url) {
        assertThat(SkinAddress.parse(url, MOJANG)).isEmpty();
    }

    @Test
    void theSkinUrlIsReadOutOfAProfileTexturesValue() {
        String json =
                "{\"timestamp\":1,\"textures\":{\"SKIN\":{\"url\":\"http:\\/\\/textures.minecraft.net\\/texture\\/abc\"},"
                        + "\"CAPE\":{\"url\":\"http://textures.minecraft.net/texture/cape\"}}}";
        String value = Base64.getEncoder().encodeToString(json.getBytes(StandardCharsets.UTF_8));

        assertThat(Textures.skinUrl(value)).contains("http://textures.minecraft.net/texture/abc");
    }

    @Test
    void aValueWithoutASkinOrNotInBase64HasNoUrl() {
        String capeOnly = Base64.getEncoder()
                .encodeToString("{\"textures\":{\"CAPE\":{\"url\":\"x\"}}}".getBytes(StandardCharsets.UTF_8));

        assertThat(Textures.skinUrl(capeOnly)).isEmpty();
        assertThat(Textures.skinUrl("%%%")).isEmpty();
    }
}
