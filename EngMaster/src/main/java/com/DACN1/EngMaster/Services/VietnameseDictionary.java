package com.DACN1.EngMaster.Services;

import com.fasterxml.jackson.databind.ObjectMapper;
import org.springframework.core.io.ClassPathResource;
import org.springframework.stereotype.Service;

import java.io.BufferedReader;
import java.io.IOException;
import java.io.InputStreamReader;
import java.nio.charset.StandardCharsets;
import java.util.List;
import java.util.Locale;
import java.util.Optional;
import java.util.zip.GZIPInputStream;

@Service
public class VietnameseDictionary {
    private final ObjectMapper mapper;

    public VietnameseDictionary(ObjectMapper mapper) {
        this.mapper = mapper;
    }

    public Optional<Entry> find(String input) throws IOException {
        String word = input.strip().toLowerCase(Locale.ROOT).replace('’', '\'');
        Optional<String> row = findRow(word);
        if (row.isEmpty()) {
            return Optional.empty();
        }
        String value = row.get();
        if (value.startsWith("@")) {
            Optional<String> headword = findRow(value.substring(1));
            if (headword.isEmpty()) {
                return Optional.empty();
            }
            Entry entry = mapper.readValue(headword.get(), Entry.class);
            return Optional.of(new Entry(entry.headword(), List.of(), entry.meanings()));
        }
        return Optional.of(mapper.readValue(value, Entry.class));
    }

    private Optional<String> findRow(String word) throws IOException {
        if (word.isEmpty()) {
            return Optional.empty();
        }
        char firstLetter = word.charAt(0);
        String shard = firstLetter >= 'a' && firstLetter <= 'z' ? String.valueOf(firstLetter) : "other";
        var resource = new ClassPathResource("dictionary/en-vi/" + shard + ".tsv.gz");
        String prefix = word + "\t";
        try (var stream = resource.getInputStream();
             var gzip = new GZIPInputStream(stream);
             var rows = new BufferedReader(new InputStreamReader(gzip, StandardCharsets.UTF_8))) {
            String row;
            while ((row = rows.readLine()) != null) {
                if (row.startsWith(prefix)) {
                    return Optional.of(row.substring(prefix.length()));
                }
            }
        }
        return Optional.empty();
    }

    public record Entry(String headword, List<String> phonetics, List<Meaning> meanings) {}
    public record Meaning(String partOfSpeech, String text) {}
}
