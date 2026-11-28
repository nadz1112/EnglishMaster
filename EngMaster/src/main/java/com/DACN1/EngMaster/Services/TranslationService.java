package com.DACN1.EngMaster.Services;

import com.fasterxml.jackson.databind.ObjectMapper;
import org.springframework.stereotype.Service;
import org.springframework.web.util.HtmlUtils;
import org.springframework.web.util.UriComponentsBuilder;

import java.io.IOException;
import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.net.http.HttpTimeoutException;
import java.text.Normalizer;
import java.time.Duration;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;

@Service
public class TranslationService {
    public static final int MAX_LENGTH = 5000;
    public static final List<Language> LANGUAGES = List.of(
            new Language("en", "English", "en-US", "eng"),
            new Language("vi", "Tiếng Việt", "vi-VN", "vie"),
            new Language("ja", "日本語", "ja-JP", "jpn"),
            new Language("ko", "한국어", "ko-KR", "kor"),
            new Language("zh-CN", "简体中文", "zh-CN", "chi_sim"),
            new Language("fr", "Français", "fr-FR", "fra"),
            new Language("es", "Español", "es-ES", "spa"));

    private final HttpClient client = HttpClient.newBuilder().connectTimeout(Duration.ofSeconds(5)).build();
    private final ObjectMapper mapper;

    public TranslationService(ObjectMapper mapper) {
        this.mapper = mapper;
    }

    public static boolean supports(String language) {
        return LANGUAGES.stream().anyMatch(option -> option.code().equals(language));
    }

    public String translate(String text, String source, String target) throws IOException, InterruptedException {
        if (source.equals(target)) {
            return text;
        }
        return translateText(text, source, target, System.nanoTime() + Duration.ofSeconds(28).toNanos());
    }

    private String translateText(String text, String source, String target, long deadline)
            throws IOException, InterruptedException {
        StringBuilder translated = new StringBuilder();
        for (String chunk : chunks(text)) {
            if (chunk.isBlank()) {
                translated.append(chunk);
                continue;
            }
            String segment = chunk.strip();
            int start = chunk.indexOf(segment);
            ProviderTranslation direct = translateChunk(segment, source, target, deadline);
            String result = direct.text();
            if (!direct.reliable() && !source.equals("en") && !target.equals("en")) {
                String english = translateText(segment, source, "en", deadline);
                result = translateText(english, "en", target, deadline);
            }
            translated.append(chunk, 0, start).append(result)
                    .append(chunk, start + segment.length(), chunk.length());
        }
        return translated.toString();
    }

    private ProviderTranslation translateChunk(String text, String source, String target, long deadline)
            throws IOException, InterruptedException {
        long remaining = deadline - System.nanoTime();
        if (remaining <= 0) {
            throw new HttpTimeoutException("Translation timed out");
        }
        URI uri = UriComponentsBuilder.fromUriString("https://api.mymemory.translated.net/get")
                .queryParam("q", "{text}").queryParam("langpair", "{pair}")
                .encode().buildAndExpand(text, source + "|" + target).toUri();
        HttpRequest request = HttpRequest.newBuilder(uri)
                .timeout(Duration.ofNanos(Math.min(remaining, Duration.ofSeconds(8).toNanos())))
                .header("Accept", "application/json").GET().build();
        var response = client.send(request, HttpResponse.BodyHandlers.ofString());
        if (response.statusCode() == 429) {
            throw new QuotaExceeded();
        }
        if (response.statusCode() != 200) {
            throw new IOException("Translation provider returned HTTP " + response.statusCode());
        }
        var body = mapper.readTree(response.body());
        if (body == null) {
            throw new IOException("Translation provider returned an empty response");
        }
        int status = body.path("responseStatus").asInt();
        String result = normalized(body.path("responseData").path("translatedText").asText());
        if (status == 429 || result.toUpperCase(Locale.ROOT).startsWith("MYMEMORY WARNING")) {
            throw new QuotaExceeded();
        }
        if (status != 200 || result.isBlank()) {
            throw new IOException("Translation provider did not return translated text");
        }
        for (var match : body.path("matches")) {
            if (match.path("quality").asInt() > 0
                    && normalized(match.path("translation").asText()).equals(result)) {
                return new ProviderTranslation(result, true);
            }
        }
        return new ProviderTranslation(result, false);
    }

    private static String normalized(String text) {
        return Normalizer.normalize(HtmlUtils.htmlUnescape(text).strip(), Normalizer.Form.NFC);
    }
    static List<String> chunks(String text) {
        List<String> chunks = new ArrayList<>();
        int start = 0;
        while (start < text.length()) {
            int end = start;
            int bytes = 0;
            int boundary = start;
            int sentenceEnd = start;
            while (end < text.length()) {
                int codePoint = text.codePointAt(end);
                int size = codePoint <= 0x7f ? 1 : codePoint <= 0x7ff ? 2 : codePoint <= 0xffff ? 3 : 4;
                if (bytes + size > 500) {
                    break;
                }
                end += Character.charCount(codePoint);
                bytes += size;
                if (Character.isWhitespace(codePoint)) {
                    boundary = end;
                }
                if (".!?。！？\n".indexOf(codePoint) >= 0) {
                    sentenceEnd = end;
                }
            }
            if (end < text.length()) {
                if (sentenceEnd > start + (end - start) / 2) {
                    end = sentenceEnd;
                } else if (boundary > start + (end - start) / 2) {
                    end = boundary;
                }
            }
            chunks.add(text.substring(start, end));
            start = end;
        }
        return chunks;
    }

    public record Language(String code, String label, String speech, String ocr) {}
    private record ProviderTranslation(String text, boolean reliable) {}
    public static final class QuotaExceeded extends IOException {}
}
