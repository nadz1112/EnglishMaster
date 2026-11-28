package com.DACN1.EngMaster.Repository;

import com.mongodb.client.gridfs.GridFSBucket;
import com.mongodb.client.gridfs.GridFSBuckets;
import org.bson.BsonString;
import org.bson.Document;
import org.bson.types.Binary;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.data.mongodb.MongoDatabaseFactory;
import org.springframework.data.mongodb.core.mapping.event.AbstractMongoEventListener;
import org.springframework.data.mongodb.core.mapping.event.AfterLoadEvent;
import org.springframework.data.mongodb.core.mapping.event.BeforeSaveEvent;
import org.springframework.stereotype.Component;
import org.springframework.transaction.support.TransactionSynchronization;
import org.springframework.transaction.support.TransactionSynchronizationManager;

import java.io.ByteArrayInputStream;
import java.io.ByteArrayOutputStream;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.util.HexFormat;
import java.util.Map;

import static com.mongodb.client.model.Filters.eq;

@Component
class MongoLargeFiles extends AbstractMongoEventListener<Object> {
    private static final Logger logger = LoggerFactory.getLogger(MongoLargeFiles.class);
    private static final int INLINE_LIMIT = 8 * 1024 * 1024;
    private static final Map<String, String> BINARY_FIELDS = Map.of(
            "course", "imageAvatar", "user", "UserAvatar", "become_lec_request", "cvFile");

    private final MongoDatabaseFactory databaseFactory;

    MongoLargeFiles(MongoDatabaseFactory databaseFactory) {
        this.databaseFactory = databaseFactory;
    }

    @Override
    public void onBeforeSave(BeforeSaveEvent<Object> event) {
        String collection = event.getCollectionName();
        String field = BINARY_FIELDS.get(collection);
        if (field == null) {
            return;
        }

        Document document = event.getDocument();
        Object value = document.get(field);
        byte[] bytes = value instanceof Binary binary ? binary.getData() : (byte[]) value;
        if (bytes == null || bytes.length <= INLINE_LIMIT) {
            return;
        }

        String fileName = collection + "/" + document.get("_id") + "/" + field;
        BsonString fileId = new BsonString(fileName + "/" + digest(bytes));
        GridFSBucket bucket = bucket();
        if (bucket.find(eq("_id", fileId)).first() == null) {
            bucket.uploadFromStream(fileId, fileName, new ByteArrayInputStream(bytes));
        }
        document.remove(field);
        document.put(field + "GridFsId", fileId.getValue());
    }

    @Override
    public void onAfterLoad(AfterLoadEvent<Object> event) {
        String field = BINARY_FIELDS.get(event.getCollectionName());
        if (field == null) {
            return;
        }

        Document document = event.getDocument();
        String fileId = document.getString(field + "GridFsId");
        if (fileId != null) {
            ByteArrayOutputStream bytes = new ByteArrayOutputStream();
            bucket().downloadToStream(new BsonString(fileId), bytes);
            document.put(field, new Binary(bytes.toByteArray()));
        }
    }

    void deleteAfterCommit(String collection, Long ownerId) {
        String fileName = collection + "/" + ownerId + "/" + BINARY_FIELDS.get(collection);
        TransactionSynchronizationManager.registerSynchronization(new TransactionSynchronization() {
            @Override
            public void afterCommit() {
                try {
                    GridFSBucket bucket = bucket();
                    for (var file : bucket.find(eq("filename", fileName))) {
                        bucket.delete(file.getId());
                    }
                } catch (RuntimeException ex) {
                    logger.warn("Could not remove GridFS files for {}", fileName, ex);
                }
            }
        });
    }

    private GridFSBucket bucket() {
        return GridFSBuckets.create(databaseFactory.getMongoDatabase());
    }

    private static String digest(byte[] bytes) {
        try {
            return HexFormat.of().formatHex(MessageDigest.getInstance("SHA-256").digest(bytes));
        } catch (NoSuchAlgorithmException ex) {
            throw new IllegalStateException(ex);
        }
    }
}
