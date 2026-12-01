package com.DA.EngMaster;

import com.DA.EngMaster.Models.Vocab;
import org.bson.Document;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.data.mongodb.core.convert.MappingMongoConverter;

import static org.assertj.core.api.Assertions.assertThat;

@SpringBootTest(properties = {
		"spring.data.mongodb.uri=mongodb://localhost:27017",
		"spring.data.mongodb.auto-index-creation=false"
})
class EngMasterApplicationTests {
	@Autowired
	private MappingMongoConverter converter;

	@Test
	void contextLoads() {
	}

	@ParameterizedTest
	@ValueSource(strings = {"com.DACS4.EngMaster.Models.Vocab", "com.DACN1.EngMaster.Models.Vocab"})
	void readsLegacyMongoTypeNamesAndWritesRenamedPackage(String legacyType) {
		var oldDocument = new Document("_class", legacyType)
				.append("_id", 42L).append("vocabulary", "hello");
		var word = (Vocab) converter.read(Object.class, oldDocument);
		assertThat(word.getVocabulary()).isEqualTo("hello");

		var saved = new Document();
		converter.write(word, saved);
		assertThat(saved.getString("_class")).isEqualTo("com.DA.EngMaster.Models.Vocab");
	}
}
