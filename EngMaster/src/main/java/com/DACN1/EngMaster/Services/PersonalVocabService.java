package com.DACN1.EngMaster.Services;

import com.DACN1.EngMaster.Models.PersonalVocab;
import com.DACN1.EngMaster.Models.User;
import com.DACN1.EngMaster.Repository.PersonalVocabRepository;
import org.springframework.stereotype.Service;

import java.util.*;
import java.util.stream.Collectors;

@Service
public class PersonalVocabService {

    private final PersonalVocabRepository repo;

    public PersonalVocabService(PersonalVocabRepository repo) {
        this.repo = repo;
    }

    public List<PersonalVocab> getNotebook(Long userId, String topic, String query, String status) {
        List<PersonalVocab> all = repo.findByUserIdOrderByCreatedAtDesc(userId);
        return all.stream().filter(item -> {
            if (topic != null && !topic.isBlank() && !"all".equalsIgnoreCase(topic)) {
                if (!topic.equalsIgnoreCase(item.getTopic())) {
                    return false;
                }
            }
            if (status != null && !status.isBlank() && !"all".equalsIgnoreCase(status)) {
                if ("mastered".equalsIgnoreCase(status) && !item.isMastered()) {
                    return false;
                }
                if ("learning".equalsIgnoreCase(status) && item.isMastered()) {
                    return false;
                }
            }
            if (query != null && !query.isBlank()) {
                String q = query.trim().toLowerCase();
                String w = item.getWord() != null ? item.getWord().toLowerCase() : "";
                String m = item.getMeaningVi() != null ? item.getMeaningVi().toLowerCase() : "";
                if (!w.contains(q) && !m.contains(q)) {
                    return false;
                }
            }
            return true;
        }).collect(Collectors.toList());
    }

    public Set<String> getSavedWordsLowercase(Long userId) {
        return repo.findByUserIdOrderByCreatedAtDesc(userId).stream()
                .map(v -> v.getWord() == null ? "" : v.getWord().trim().toLowerCase())
                .filter(s -> !s.isEmpty())
                .collect(Collectors.toSet());
    }

    public PersonalVocab saveOrUpdateWord(User user, Map<String, Object> payload) {
        String rawWord = strVal(payload.get("word"));
        if (rawWord.isBlank()) {
            throw new IllegalArgumentException("Thiếu từ vựng tiếng Anh (word)");
        }
        String word = rawWord.trim().toLowerCase();

        PersonalVocab entity = repo.findByUserIdAndWordIgnoreCase(user.getId(), word)
                .orElseGet(PersonalVocab::new);

        entity.setUser(user);
        entity.setWord(word);
        entity.setIpa(defaultIfBlank(strVal(payload.get("ipa")), "N/A"));
        entity.setPartOfSpeech(defaultIfBlank(strVal(payload.get("part_of_speech")), "noun"));

        String meaning = strVal(payload.get("meaning_vi"));
        if (meaning.isBlank()) {
            meaning = strVal(payload.get("meaningVi"));
        }
        entity.setMeaningVi(defaultIfBlank(meaning, word));

        String exEn = strVal(payload.get("example_en"));
        if (exEn.isBlank()) {
            exEn = strVal(payload.get("exampleEn"));
        }
        entity.setExampleEn(exEn);

        String exVi = strVal(payload.get("example_vi"));
        if (exVi.isBlank()) {
            exVi = strVal(payload.get("exampleVi"));
        }
        entity.setExampleVi(exVi);

        entity.setTopic(defaultIfBlank(strVal(payload.get("topic")), "general"));

        String topicLabel = strVal(payload.get("topic_label"));
        if (topicLabel.isBlank()) {
            topicLabel = strVal(payload.get("topicLabel"));
        }
        entity.setTopicLabel(defaultIfBlank(topicLabel, "Đời sống & Khác"));

        Object confObj = payload.get("confidence");
        if (confObj instanceof Number num) {
            entity.setConfidence(num.doubleValue());
        } else if (confObj != null) {
            try {
                entity.setConfidence(Double.parseDouble(confObj.toString()));
            } catch (NumberFormatException ignored) {
            }
        }

        return repo.save(entity);
    }

    public List<PersonalVocab> saveBatch(User user, List<Map<String, Object>> items) {
        List<PersonalVocab> saved = new ArrayList<>();
        if (items == null) {
            return saved;
        }
        for (Map<String, Object> item : items) {
            if (item != null && !strVal(item.get("word")).isBlank()) {
                saved.add(saveOrUpdateWord(user, item));
            }
        }
        return saved;
    }

    public Optional<PersonalVocab> toggleMastered(Long id, Long userId) {
        Optional<PersonalVocab> found = repo.findByIdAndUserId(id, userId);
        if (found.isPresent()) {
            PersonalVocab vocab = found.get();
            vocab.setMastered(!vocab.isMastered());
            return Optional.of(repo.save(vocab));
        }
        return Optional.empty();
    }

    public boolean deleteWord(Long id, Long userId) {
        Optional<PersonalVocab> found = repo.findByIdAndUserId(id, userId);
        if (found.isPresent()) {
            repo.delete(found.get());
            return true;
        }
        return false;
    }

    private String strVal(Object val) {
        return val == null ? "" : val.toString().trim();
    }

    private String defaultIfBlank(String val, String fallback) {
        return (val == null || val.isBlank()) ? fallback : val;
    }
}
