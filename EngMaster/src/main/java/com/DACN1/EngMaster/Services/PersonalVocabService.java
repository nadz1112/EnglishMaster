package com.DACN1.EngMaster.Services;

import com.DACN1.EngMaster.Models.PersonalVocab;
import com.DACN1.EngMaster.Models.User;
import com.DACN1.EngMaster.Repository.PersonalVocabRepository;
import org.springframework.dao.DataAccessException;
import org.springframework.dao.DuplicateKeyException;
import org.springframework.data.mongodb.core.FindAndModifyOptions;
import org.springframework.data.mongodb.core.MongoTemplate;
import org.springframework.data.mongodb.core.aggregation.AggregationUpdate;
import org.springframework.data.mongodb.core.aggregation.BooleanOperators;
import org.springframework.data.mongodb.core.query.Query;
import org.springframework.data.mongodb.core.query.Update;
import org.springframework.stereotype.Service;

import java.util.*;
import java.util.stream.Collectors;
import static org.springframework.data.mongodb.core.query.Criteria.where;

@Service
public class PersonalVocabService {

    private final PersonalVocabRepository repo;
    private final MongoTemplate mongo;

    public PersonalVocabService(PersonalVocabRepository repo, MongoTemplate mongo) {
        this.repo = repo;
        this.mongo = mongo;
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
                String q = query.trim().toLowerCase(Locale.ROOT);
                String w = item.getWord() != null ? item.getWord().toLowerCase(Locale.ROOT) : "";
                String m = item.getMeaningVi() != null ? item.getMeaningVi().toLowerCase(Locale.ROOT) : "";
                if (!w.contains(q) && !m.contains(q)) {
                    return false;
                }
            }
            return true;
        }).collect(Collectors.toList());
    }

    public Set<String> getSavedWordsLowercase(Long userId) {
        return repo.findByUserIdOrderByCreatedAtDesc(userId).stream()
                .map(v -> v.getWord() == null ? "" : v.getWord().trim().toLowerCase(Locale.ROOT))
                .filter(s -> !s.isEmpty())
                .collect(Collectors.toSet());
    }

    public PersonalVocab saveOrUpdateWord(User user, Map<?, ?> payload) {
        String rawWord = strVal(payload.get("word"));
        if (rawWord.isBlank()) {
            throw new IllegalArgumentException("Thiếu từ vựng tiếng Anh (word)");
        }
        String word = rawWord.toLowerCase(Locale.ROOT);

        var entity = new PersonalVocab();
        entity.setUserId(user.getId());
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

        var query = Query.query(where("userId").is(user.getId()).and("word").is(word));
        var update = new Update().set("ipa", entity.getIpa()).set("partOfSpeech", entity.getPartOfSpeech())
                .set("meaningVi", entity.getMeaningVi()).set("exampleEn", entity.getExampleEn())
                .set("exampleVi", entity.getExampleVi()).set("topic", entity.getTopic())
                .set("topicLabel", entity.getTopicLabel()).set("confidence", entity.getConfidence());
        var options = FindAndModifyOptions.options().returnNew(true);
        var existing = mongo.findAndModify(query, update, options, PersonalVocab.class);
        if (existing != null) return existing;
        try {
            return repo.insert(entity);
        } catch (DuplicateKeyException race) {
            var updated = mongo.findAndModify(query, update, options, PersonalVocab.class);
            if (updated == null) throw race;
            return updated;
        }
    }

    public record BatchSaveResult(List<PersonalVocab> saved, int failedCount) {}

    public BatchSaveResult saveBatch(User user, List<?> items) {
        List<PersonalVocab> saved = new ArrayList<>();
        int failedCount = 0;
        for (Object entry : items) {
            if (!(entry instanceof Map<?, ?> item)) {
                failedCount++;
                continue;
            }
            try {
                saved.add(saveOrUpdateWord(user, item));
            } catch (IllegalArgumentException | DataAccessException e) {
                failedCount++;
            }
        }
        return new BatchSaveResult(saved, failedCount);
    }

    public Optional<PersonalVocab> updateMastered(Long id, Long userId, Boolean mastered) {
        var query = Query.query(where("_id").is(id).and("userId").is(userId));
        var update = mastered == null
                ? AggregationUpdate.update().set("mastered").toValue(BooleanOperators.Not.not("mastered"))
                : new Update().set("mastered", mastered);
        return Optional.ofNullable(mongo.findAndModify(query, update,
                FindAndModifyOptions.options().returnNew(true), PersonalVocab.class));
    }

    public boolean deleteWord(Long id, Long userId) {
        return repo.deleteByIdAndUserId(id, userId) > 0;
    }

    private String strVal(Object val) {
        return val == null ? "" : val.toString().trim();
    }

    private String defaultIfBlank(String val, String fallback) {
        return (val == null || val.isBlank()) ? fallback : val;
    }
}
