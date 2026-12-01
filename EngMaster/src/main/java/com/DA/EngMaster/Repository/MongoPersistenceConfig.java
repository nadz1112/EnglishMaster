package com.DA.EngMaster.Repository;

import com.mongodb.client.model.FindOneAndUpdateOptions;
import com.mongodb.client.model.ReturnDocument;
import org.bson.Document;
import org.springframework.beans.factory.config.BeanPostProcessor;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.data.convert.MappingContextTypeInformationMapper;
import org.springframework.data.convert.SimpleTypeInformationMapper;
import org.springframework.data.mapping.Alias;
import org.springframework.data.mongodb.MongoDatabaseFactory;
import org.springframework.data.mongodb.MongoTransactionManager;
import org.springframework.data.mongodb.core.convert.DefaultMongoTypeMapper;
import org.springframework.data.mongodb.core.convert.MappingMongoConverter;
import org.springframework.data.mongodb.core.mapping.MongoMappingContext;
import org.springframework.data.mongodb.core.mapping.event.BeforeConvertCallback;
import org.springframework.data.util.TypeInformation;

import java.util.List;

import static com.mongodb.client.model.Filters.eq;
import static com.mongodb.client.model.Updates.inc;

@Configuration
class MongoPersistenceConfig {
    @Bean
    static BeanPostProcessor legacyMongoPackageNames() {
        return new BeanPostProcessor() {
            @Override
            public Object postProcessAfterInitialization(Object bean, String beanName) {
                if (bean instanceof MappingMongoConverter converter) {
                    var originalMapper = converter.getTypeMapper();
                    var aliases = new MappingContextTypeInformationMapper(converter.getMappingContext());
                    converter.setTypeMapper(new DefaultMongoTypeMapper(DefaultMongoTypeMapper.DEFAULT_TYPE_KEY,
                            List.of(aliases, new PackageTypeInformationMapper())) {
                        @Override
                        public Class<?> getWriteTargetTypeFor(Class<?> source) {
                            return originalMapper.getWriteTargetTypeFor(source);
                        }
                    });
                }
                return bean;
            }
        };
    }

    private static final class PackageTypeInformationMapper extends SimpleTypeInformationMapper {
        private static final List<String> LEGACY_PREFIXES = List.of("com.DACS4.EngMaster.", "com.DACN1.EngMaster.");
        private static final String PACKAGE_PREFIX = "com.DA.EngMaster.";

        @Override
        public TypeInformation<?> resolveTypeFrom(Alias alias) {
            String name = alias.mapTyped(String.class);
            if (name != null) {
                for (String prefix : LEGACY_PREFIXES) {
                    if (name.startsWith(prefix)) {
                        return super.resolveTypeFrom(Alias.of(PACKAGE_PREFIX + name.substring(prefix.length())));
                    }
                }
            }
            return super.resolveTypeFrom(alias);
        }
    }

    @Bean
    MongoTransactionManager transactionManager(MongoDatabaseFactory databaseFactory) {
        return new MongoTransactionManager(databaseFactory);
    }

    @Bean
    BeforeConvertCallback<Object> assignNumericId(MongoDatabaseFactory databaseFactory, MongoMappingContext mappings) {
        return (entity, collection) -> {
            var metadata = mappings.getRequiredPersistentEntity(entity.getClass());
            var id = metadata.getIdProperty();
            if (id != null && id.getType() == Long.class) {
                var accessor = metadata.getPropertyAccessor(entity);
                if (accessor.getProperty(id) == null) {
                    Document sequence = databaseFactory.getMongoDatabase().getCollection("id_sequence")
                            .findOneAndUpdate(eq("_id", collection), inc("value", 1L),
                                    new FindOneAndUpdateOptions().upsert(true).returnDocument(ReturnDocument.AFTER));
                    accessor.setProperty(id, sequence.getLong("value"));
                    return accessor.getBean();
                }
            }
            return entity;
        };
    }
}
