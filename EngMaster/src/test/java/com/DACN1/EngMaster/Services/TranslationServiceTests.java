package com.DACN1.EngMaster.Services;

import com.fasterxml.jackson.databind.ObjectMapper;
import org.junit.jupiter.api.Test;

import java.nio.charset.StandardCharsets;

import static org.assertj.core.api.Assertions.assertThat;

class TranslationServiceTests {
    @Test
    void dividesUnicodeTextIntoSegmentsWithinTheProviderLimit() {
        String source = "Xin chào! 🦊\n".repeat(50) + "日本語".repeat(200);

        var chunks = TranslationService.chunks(source);

        assertThat(chunks).hasSizeGreaterThan(1).allSatisfy(chunk -> {
            assertThat(chunk.getBytes(StandardCharsets.UTF_8).length).isBetween(1, 500);
            assertThat(chunk).doesNotContain("\ufffd");
            assertThat(Character.isHighSurrogate(chunk.charAt(chunk.length() - 1))).isFalse();
        });
        assertThat(String.join("", chunks)).isEqualTo(source);
    }

    @Test
    void leavesTextInTheSameLanguageUntouched() throws Exception {
        var service = new TranslationService(new ObjectMapper());
        assertThat(service.translate("  Xin chào!  ", "vi", "vi")).isEqualTo("  Xin chào!  ");
    }
}
