package com.DACN1.EngMaster.Services;

import com.DACN1.EngMaster.Models.LessonVideo;
import org.junit.jupiter.api.Test;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpMethod;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.mock.http.client.MockClientHttpRequest;
import org.springframework.mock.web.MockMultipartFile;
import org.springframework.test.web.client.MockRestServiceServer;
import org.springframework.web.client.RestClient;

import java.io.ByteArrayOutputStream;
import java.util.regex.Pattern;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.hamcrest.Matchers.containsString;
import static org.springframework.test.web.client.match.MockRestRequestMatchers.content;
import static org.springframework.test.web.client.match.MockRestRequestMatchers.header;
import static org.springframework.test.web.client.match.MockRestRequestMatchers.method;
import static org.springframework.test.web.client.match.MockRestRequestMatchers.requestTo;
import static org.springframework.test.web.client.response.MockRestResponseCreators.withStatus;
import static org.springframework.test.web.client.response.MockRestResponseCreators.withSuccess;

class CloudinaryLessonVideosTests {
    private final RestClient.Builder builder = RestClient.builder();
    private final MockRestServiceServer server = MockRestServiceServer.bindTo(builder).build();
    private final CloudinaryLessonVideos videos = new CloudinaryLessonVideos(builder.build(), "cloudinary://key:secret@demo");

    @Test
    void uploadsAuthenticatedVideoWithItsOwnPublicId() {
        server.expect(requestTo("https://api.cloudinary.com/v1_1/demo/video/upload"))
                .andExpect(method(HttpMethod.POST))
                .andExpect(header(HttpHeaders.AUTHORIZATION, "Basic a2V5OnNlY3JldA=="))
                .andExpect(content().contentTypeCompatibleWith(MediaType.MULTIPART_FORM_DATA))
                .andExpect(content().string(containsString("filename=\"lesson-video.webm\"")))
                .andExpect(content().string(containsString("name=\"type\"")))
                .andExpect(content().string(containsString("authenticated")))
                .andRespond(request -> {
                    var body = ((MockClientHttpRequest) request).getBodyAsString();
                    var id = Pattern.compile("engmaster/lesson-videos/lesson-42-[0-9a-f-]+").matcher(body);
                    assertThat(id.find()).isTrue();
                    return withSuccess("""
                            {"public_id":"%s","format":"webm","type":"authenticated","version":123,"bytes":24}
                            """.formatted(id.group()), MediaType.APPLICATION_JSON).createResponse(request);
                });
        var file = new MockMultipartFile("videoFile", "lesson.webm", "video/webm", new byte[24]);
        var stored = videos.upload(42L, file, "video/webm");
        assertThat(stored.isCloudinary()).isTrue();
        assertThat(stored.fileId()).isNull();
        assertThat(stored.cloudinaryPublicId()).startsWith("engmaster/lesson-videos/lesson-42-");
        assertThat(stored.length()).isEqualTo(24);
        server.verify();
    }

    @Test
    void readsRangesFromSignedVideoUrlAndInvalidatesDeletedVideo() throws Exception {
        var video = new LessonVideo(null, "video/mp4", 24, "engmaster/lesson-videos/sample", 123L);
        String url = "https://res.cloudinary.com/demo/video/authenticated/s--JLqeMqQ9--/v123/engmaster/lesson-videos/sample.mp4";
        server.expect(requestTo(url)).andExpect(header(HttpHeaders.RANGE, "bytes=4-7"))
                .andRespond(withStatus(HttpStatus.PARTIAL_CONTENT).header(HttpHeaders.CONTENT_RANGE, "bytes 4-7/24").body("ftyp"));
        server.expect(requestTo("https://api.cloudinary.com/v1_1/demo/video/destroy"))
                .andExpect(content().string("public_id=engmaster%2Flesson-videos%2Fsample&type=authenticated&invalidate=true"))
                .andRespond(withSuccess());

        var output = new ByteArrayOutputStream();
        videos.stream(video, 4, 4, output);
        assertThat(output.toString()).isEqualTo("ftyp");
        videos.delete(video.cloudinaryPublicId());
        server.verify();
    }

    @Test
    void reportsMissingConfigurationBeforeUploading() {
        var unconfigured = new CloudinaryLessonVideos(builder.build(), "");
        var file = new MockMultipartFile("videoFile", "lesson.webm", "video/webm", new byte[24]);
        assertThatThrownBy(() -> unconfigured.upload(42L, file, "video/webm")).hasMessageContaining("CLOUDINARY_URL");
        server.verify();
    }
}
