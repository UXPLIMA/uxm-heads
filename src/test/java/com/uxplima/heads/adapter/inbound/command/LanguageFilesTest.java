package com.uxplima.heads.adapter.inbound.command;

import static org.assertj.core.api.Assertions.assertThat;

import java.util.List;

import com.uxplima.heads.application.message.Keys;
import com.uxplima.uxmlib.command.annotation.LanguageCoverage;
import org.junit.jupiter.api.Test;

class LanguageFilesTest {

    @Test
    void everyLanguageFileHasEveryLineAndDescribesEveryCommand() {
        assertThat(LanguageCoverage.missing(HeadsCommand.class, List.of(Keys.values())))
                .isEmpty();
    }
}
