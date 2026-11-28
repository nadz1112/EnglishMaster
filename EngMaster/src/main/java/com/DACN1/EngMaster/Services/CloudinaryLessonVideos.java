package com.DACN1.EngMaster.Services;

import com.DACN1.EngMaster.Models.LessonVideo;
import com.fasterxml.jackson.databind.JsonNode;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.core.io.AbstractResource;
import org.springframework.http.HttpEntity;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.http.client.SimpleClientHttpRequestFactory;
import org.springframework.stereotype.Service;
import org.springframework.util.LinkedMultiValueMap;
import org.springframework.web.client.RestClient;
import org.springframework.web.client.RestClientException;
import org.springframework.web.multipart.MultipartFile;

import java.io.IOException;
import java.io.InputStream;
import java.io.OutputStream;
import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.time.Duration;
import java.util.Base64;
import java.util.UUID;

@Service
public class CloudinaryLessonVideos {
    private static final Logger LOG = LoggerFactory.getLogger(CloudinaryLessonVideos.class);
    private final RestClient client;
    private final String configuration;

    @Autowired
    public CloudinaryLessonVideos(RestClient.Builder client, @Value("${CLOUDINARY_URL:}") String configuration) {
        this(client.requestFactory(requestFactory()).build(), configuration);
    }

    CloudinaryLessonVideos(RestClient client, String configuration) {
        this.client = client;
        this.configuration = configuration;
    }

    private static SimpleClientHttpRequestFactory requestFactory() {
        var factory = new SimpleClientHttpRequestFactory();
        factory.setConnectTimeout(Duration.ofSeconds(5));
        factory.setReadTimeout(Duration.ofMinutes(3));
        return factory;
    }

    public LessonVideo upload(Long lessonId, MultipartFile file, String contentType) {
        var credentials = credentials();
        String extension = extension(contentType);
        String publicId = "engmaster/lesson-videos/lesson-" + lessonId + "-" + UUID.randomUUID();
        var fileResource = new AbstractResource() {
            @Override public String getDescription() { return "Lesson video"; }
            @Override public String getFilename() { return "lesson-video." + extension; }
            @Override public long contentLength() { return file.getSize(); }
            @Override public InputStream getInputStream() throws IOException { return file.getInputStream(); }
        };
        var headers = new HttpHeaders();
        headers.setContentType(MediaType.parseMediaType(contentType));
        var parts = new LinkedMultiValueMap<String, Object>();
        parts.add("file", new HttpEntity<>(fileResource, headers));
        parts.add("public_id", publicId);
        parts.add("type", "authenticated");
        parts.add("overwrite", "false");
        try {
            JsonNode response = request(credentials, "upload").contentType(MediaType.MULTIPART_FORM_DATA)
                    .body(parts).retrieve().body(JsonNode.class);
            if (response != null && publicId.equals(response.path("public_id").asText())
                    && extension.equals(response.path("format").asText())
                    && "authenticated".equals(response.path("type").asText())
                    && response.path("version").asLong() > 0 && response.path("bytes").asLong() > 0) {
                return new LessonVideo(null, contentType, response.path("bytes").asLong(), publicId,
                        response.path("version").asLong());
            }
        } catch (RestClientException failure) {
            LOG.warn("Cloudinary lesson video upload failed ({})", failure.getClass().getSimpleName());
        }
        delete(publicId);
        throw new UploadFailure("Không tải được video lên Cloudinary. Hãy thử lại.");
    }

    public void stream(LessonVideo video, long start, long count, OutputStream output) throws IOException {
        var credentials = credentials();
        String source = video.cloudinaryPublicId() + "." + extension(video.contentType());
        // The Cloudinary SDK signs the source and places the version after the signature.
        String url = "https://res.cloudinary.com/" + credentials.cloud() + "/video/authenticated/s--"
                + signature(source, credentials.secret()) + "--/v" + video.cloudinaryVersion() + "/" + source;
        boolean partial = start != 0 || count != video.length();
        String range = start + "-" + (start + count - 1);
        try {
            client.get().uri(url).headers(headers -> {
                if (partial) headers.set(HttpHeaders.RANGE, "bytes=" + range);
            }).exchange((request, response) -> {
                if (partial ? response.getStatusCode() != HttpStatus.PARTIAL_CONTENT
                        || !("bytes " + range + "/" + video.length()).equals(response.getHeaders().getFirst(HttpHeaders.CONTENT_RANGE))
                        : response.getStatusCode() != HttpStatus.OK) {
                    throw new IOException("Cloudinary returned an unexpected response for lesson video");
                }
                if (response.getBody().transferTo(output) != count) {
                    throw new IOException("Cloudinary returned incomplete lesson video data");
                }
                return null;
            });
        } catch (RestClientException failure) {
            throw new IOException("Could not stream lesson video from Cloudinary");
        }
    }

    public void delete(String publicId) {
        var fields = new LinkedMultiValueMap<String, String>();
        fields.add("public_id", publicId);
        fields.add("type", "authenticated");
        fields.add("invalidate", "true");
        try {
            request(credentials(), "destroy").contentType(MediaType.APPLICATION_FORM_URLENCODED)
                    .body(fields).retrieve().toBodilessEntity();
        } catch (UploadFailure | RestClientException failure) {
            LOG.warn("Could not remove lesson video from Cloudinary ({})", failure.getClass().getSimpleName());
        }
    }

    private RestClient.RequestBodySpec request(CloudinaryCredentials credentials, String action) {
        return client.post().uri("https://api.cloudinary.com/v1_1/{cloud}/video/{action}", credentials.cloud(), action)
                .headers(headers -> headers.setBasicAuth(credentials.key(), credentials.secret()));
    }

    private CloudinaryCredentials credentials() {
        return CloudinaryCredentials.parse(configuration)
                .orElseThrow(() -> new UploadFailure("Cần cấu hình CLOUDINARY_URL để tải video bài giảng."));
    }

    private static String extension(String contentType) {
        return "video/webm".equals(contentType) ? "webm" : "mp4";
    }

    private static String signature(String path, String secret) {
        try {
            byte[] digest = MessageDigest.getInstance("SHA-256")
                    .digest((path + secret).getBytes(StandardCharsets.UTF_8));
            return Base64.getUrlEncoder().withoutPadding().encodeToString(digest).substring(0, 8);
        } catch (NoSuchAlgorithmException ex) {
            throw new IllegalStateException(ex);
        }
    }

    public static final class UploadFailure extends RuntimeException {
        UploadFailure(String message) {
            super(message);
        }
    }
}
