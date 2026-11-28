package com.DACN1.EngMaster.Services;

import com.fasterxml.jackson.databind.JsonNode;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.core.io.ByteArrayResource;
import org.springframework.http.MediaType;
import org.springframework.http.client.SimpleClientHttpRequestFactory;
import org.springframework.stereotype.Service;
import org.springframework.transaction.support.TransactionSynchronization;
import org.springframework.transaction.support.TransactionSynchronizationManager;
import org.springframework.util.LinkedMultiValueMap;
import org.springframework.web.client.RestClient;
import org.springframework.web.client.RestClientException;
import org.springframework.web.multipart.MultipartFile;

import java.io.IOException;
import java.time.Duration;
import java.util.Map;
import java.util.Objects;

@Service
public class CourseCoverStorage {
    private static final Logger LOG = LoggerFactory.getLogger(CourseCoverStorage.class);
    private static final String COVER_FOLDER = "engmaster/course-covers";
    private static final Map<String, String> FORMATS = Map.of(
            "image/png", "png", "image/jpeg", "jpg", "image/webp", "webp", "image/gif", "gif");
    private final RestClient client;
    private final String configuration;

    @Autowired
    public CourseCoverStorage(RestClient.Builder client, @Value("${CLOUDINARY_URL:}") String configuration) {
        this(client.requestFactory(requestFactory()).build(), configuration);
    }

    CourseCoverStorage(RestClient client, String configuration) {
        this.client = client;
        this.configuration = configuration;
    }

    private static SimpleClientHttpRequestFactory requestFactory() {
        var requests = new SimpleClientHttpRequestFactory();
        requests.setConnectTimeout(Duration.ofSeconds(5));
        requests.setReadTimeout(Duration.ofSeconds(20));
        return requests;
    }

    public Cover upload(MultipartFile image) {
        String type = Objects.toString(image.getContentType(), "");
        String extension = FORMATS.get(type);
        if (extension == null) {
            throw new UploadFailure("Chọn ảnh PNG, JPEG, WebP hoặc GIF.");
        }
        if (image.getSize() > 10 * 1024 * 1024) {
            throw new UploadFailure("Ảnh bìa tối đa 10 MB.");
        }
        CloudinaryCredentials credentials = credentials();
        try {
            var parts = new LinkedMultiValueMap<String, Object>();
            var file = new ByteArrayResource(image.getBytes()) {
                @Override
                public String getFilename() {
                    return "course-cover." + extension;
                }
            };
            parts.add("file", file);
            parts.add("folder", COVER_FOLDER);
            JsonNode response = request(credentials, "upload")
                    .contentType(MediaType.MULTIPART_FORM_DATA)
                    .body(parts).retrieve().body(JsonNode.class);
            if (response != null) {
                String url = response.path("secure_url").asText("");
                String publicId = response.path("public_id").asText("");
                if (url.startsWith("https://") && !publicId.isBlank()) {
                    return new Cover(url, publicId);
                }
            }
        } catch (IOException | RestClientException failure) {
            LOG.warn("Cloudinary course cover upload failed ({})", failure.getClass().getSimpleName());
        }
        throw new UploadFailure("Không tải được ảnh bìa lên Cloudinary. Hãy thử lại.");
    }

    public void deleteAfterCommit(String publicId) {
        if (publicId != null && !publicId.isBlank()) {
            TransactionSynchronizationManager.registerSynchronization(new TransactionSynchronization() {
                @Override
                public void afterCommit() {
                    delete(publicId);
                }
            });
        }
    }

    public void deleteOnRollback(Cover cover) {
        TransactionSynchronizationManager.registerSynchronization(new TransactionSynchronization() {
            @Override
            public void afterCompletion(int status) {
                if (status == STATUS_ROLLED_BACK) {
                    delete(cover.publicId());
                }
            }
        });
    }

    public void delete(String publicId) {
        if (publicId == null || publicId.isBlank()) {
            return;
        }
        try {
            var fields = new LinkedMultiValueMap<String, String>();
            fields.add("public_id", publicId);
            request(credentials(), "destroy").contentType(MediaType.APPLICATION_FORM_URLENCODED)
                    .body(fields).retrieve().toBodilessEntity();
        } catch (UploadFailure | RestClientException failure) {
            LOG.warn("Could not remove old course cover from Cloudinary ({})", failure.getClass().getSimpleName());
        }
    }

    private RestClient.RequestBodySpec request(CloudinaryCredentials credentials, String action) {
        return client.post().uri("https://api.cloudinary.com/v1_1/{cloud}/image/{action}", credentials.cloud(), action)
                .headers(headers -> headers.setBasicAuth(credentials.key(), credentials.secret()));
    }

    private CloudinaryCredentials credentials() {
        return CloudinaryCredentials.parse(configuration)
                .orElseThrow(() -> new UploadFailure("Cần cấu hình CLOUDINARY_URL để tải ảnh bìa."));
    }

    public record Cover(String url, String publicId) {}

    public static final class UploadFailure extends RuntimeException {
        public UploadFailure(String message) {
            super(message);
        }
    }

}
