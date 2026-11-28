package com.DACN1.EngMaster.Services;

import com.DACN1.EngMaster.Models.LessonVideo;
import com.DACN1.EngMaster.Models.Session;
import com.mongodb.client.gridfs.GridFSBucket;
import com.mongodb.client.gridfs.GridFSBuckets;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.data.mongodb.MongoDatabaseFactory;
import org.springframework.data.mongodb.MongoTransactionManager;
import org.springframework.data.mongodb.core.MongoTemplate;
import org.springframework.data.mongodb.core.query.Query;
import org.springframework.data.mongodb.core.query.Update;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.support.TransactionSynchronization;
import org.springframework.transaction.support.TransactionSynchronizationManager;
import org.springframework.transaction.support.TransactionTemplate;
import org.springframework.web.multipart.MultipartFile;
import org.springframework.web.server.ResponseStatusException;

import java.io.BufferedInputStream;
import java.io.IOException;
import java.io.OutputStream;
import java.util.concurrent.atomic.AtomicBoolean;

import static org.springframework.data.mongodb.core.query.Criteria.where;

@Service
public class LessonVideoStorage {
    public static final long MAX_BYTES = 100L * 1024 * 1024;
    private static final Logger logger = LoggerFactory.getLogger(LessonVideoStorage.class);
    private final MongoDatabaseFactory database;
    private final CloudinaryLessonVideos cloudinary;
    private final MongoTemplate mongo;
    private final TransactionTemplate transactions;

    public LessonVideoStorage(MongoDatabaseFactory database, CloudinaryLessonVideos cloudinary,
                              MongoTemplate mongo, MongoTransactionManager transactionManager) {
        this.database = database;
        this.cloudinary = cloudinary;
        this.mongo = mongo;
        this.transactions = new TransactionTemplate(transactionManager);
    }

    public void update(Long courseId, Long lessonId, MultipartFile file, boolean remove) throws IOException {
        String filename = file == null ? null : file.getOriginalFilename();
        if (file != null && file.isEmpty() && filename != null && !filename.isBlank()) {
            throw new IllegalArgumentException("Tệp video đang trống. Hãy chọn một tệp khác.");
        }
        boolean hasFile = file != null && !file.isEmpty();
        if (!hasFile && !remove) {
            throw new IllegalArgumentException("Chọn tệp video để tải lên.");
        }
        var replacement = hasFile ? upload(lessonId, file) : null;
        var update = replacement == null ? new Update().unset("lectureVideo")
                : new Update().set("lectureVideo", replacement);
        var transactionStarted = new AtomicBoolean();
        try {
            transactions.executeWithoutResult(status -> {
                if (replacement != null) deleteOnRollback(replacement);
                transactionStarted.set(true);
                var query = Query.query(where("_id").is(lessonId).and("courseId").is(courseId));
                var previous = mongo.findAndModify(query, update, Session.class);
                if (previous == null) throw new ResponseStatusException(HttpStatus.NOT_FOUND);
                deleteAfterCommit(previous.getLectureVideo());
            });
        } catch (RuntimeException failure) {
            if (replacement != null && !transactionStarted.get()) delete(replacement);
            throw failure;
        }
    }

    private LessonVideo upload(Long lessonId, MultipartFile file) throws IOException {
        if (file.getSize() > MAX_BYTES) {
            throw new IllegalArgumentException("Video tối đa 100 MB.");
        }
        String type;
        try (var input = new BufferedInputStream(file.getInputStream())) {
            type = contentType(input.readNBytes(12));
        }
        return cloudinary.upload(lessonId, file, type);
    }

    private void deleteOnRollback(LessonVideo video) {
        TransactionSynchronizationManager.registerSynchronization(new TransactionSynchronization() {
            @Override
            public void afterCompletion(int status) {
                if (status == STATUS_ROLLED_BACK) delete(video);
            }
        });
    }

    private static String contentType(byte[] header) {
        if (header.length == 12 && header[4] == 'f' && header[5] == 't' && header[6] == 'y' && header[7] == 'p') {
            return "video/mp4";
        }
        if (header.length == 12 && header[0] == 0x1a && header[1] == 0x45
                && header[2] == (byte) 0xdf && header[3] == (byte) 0xa3) {
            return "video/webm";
        }
        throw new IllegalArgumentException("Chọn tệp video MP4 hoặc WebM hợp lệ.");
    }

    public void deleteAfterCommit(LessonVideo video) {
        if (video == null) return;
        TransactionSynchronizationManager.registerSynchronization(new TransactionSynchronization() {
            @Override
            public void afterCommit() {
                delete(video);
            }
        });
    }

    public void stream(LessonVideo video, long start, long count, OutputStream output) throws IOException {
        if (video.isCloudinary()) {
            cloudinary.stream(video, start, count, output);
            return;
        }
        try (var input = bucket().openDownloadStream(video.fileId())) {
            input.skipNBytes(start);
            byte[] buffer = new byte[64 * 1024];
            while (count > 0) {
                int read = input.read(buffer, 0, (int) Math.min(count, buffer.length));
                if (read < 0) throw new IOException("Incomplete lesson video");
                output.write(buffer, 0, read);
                count -= read;
            }
        }
    }

    private void delete(LessonVideo video) {
        if (video.isCloudinary()) {
            cloudinary.delete(video.cloudinaryPublicId());
            return;
        }
        try {
            bucket().delete(video.fileId());
        } catch (RuntimeException ex) {
            logger.warn("Could not remove lesson video {}", video.fileId(), ex);
        }
    }

    private GridFSBucket bucket() {
        return GridFSBuckets.create(database.getMongoDatabase(), "lessonVideo");
    }
}
