package com.DACN1.EngMaster;

import com.DACN1.EngMaster.Models.Vocab;
import org.bson.Document;
import org.junit.jupiter.api.Test;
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

	@Test
	void readsLegacyMongoTypeNamesAndWritesRenamedPackage() {
		var oldDocument = new Document("_class", "com.DACS4.EngMaster.Models.Vocab")
				.append("_id", 42L).append("vocabulary", "hello");
		var word = (Vocab) converter.read(Object.class, oldDocument);
		assertThat(word.getVocabulary()).isEqualTo("hello");

		var saved = new Document();
		converter.write(word, saved);
		assertThat(saved.getString("_class")).isEqualTo("com.DACN1.EngMaster.Models.Vocab");
	}
}
