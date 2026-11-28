package com.DACN1.EngMaster.Services;

import org.junit.jupiter.api.Test;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpMethod;
import org.springframework.http.MediaType;
import org.springframework.mock.web.MockMultipartFile;
import org.springframework.test.web.client.MockRestServiceServer;
import org.springframework.web.client.RestClient;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.hamcrest.Matchers.containsString;
import static org.springframework.test.web.client.match.MockRestRequestMatchers.content;
import static org.springframework.test.web.client.match.MockRestRequestMatchers.header;
import static org.springframework.test.web.client.match.MockRestRequestMatchers.method;
import static org.springframework.test.web.client.match.MockRestRequestMatchers.requestTo;
import static org.springframework.test.web.client.response.MockRestResponseCreators.withSuccess;

class CourseCoverStorageTests {
    @Test
    void uploadsMultipartCoverAndRemovesItUsingTheReturnedPublicId() {
        var builder = RestClient.builder();
        var server = MockRestServiceServer.bindTo(builder).build();
        var storage = new CourseCoverStorage(builder.build(), "cloudinary://key:secret@demo");
        server.expect(requestTo("https://api.cloudinary.com/v1_1/demo/image/upload"))
                .andExpect(method(HttpMethod.POST))
                .andExpect(header(HttpHeaders.AUTHORIZATION, "Basic a2V5OnNlY3JldA=="))
                .andExpect(content().contentTypeCompatibleWith(MediaType.MULTIPART_FORM_DATA))
                .andExpect(content().string(containsString("filename=\"course-cover.png\"")))
                .andExpect(content().string(containsString("name=\"folder\"")))
                .andExpect(content().string(containsString("engmaster/course-covers")))
                .andRespond(withSuccess("""
                        {"secure_url":"https://res.cloudinary.com/demo/image/upload/engmaster/course-covers/cover.png","public_id":"engmaster/course-covers/cover"}
                        """, MediaType.APPLICATION_JSON));
        server.expect(requestTo("https://api.cloudinary.com/v1_1/demo/image/destroy"))
                .andExpect(method(HttpMethod.POST))
                .andExpect(content().string("public_id=engmaster%2Fcourse-covers%2Fcover"))
                .andRespond(withSuccess());

        var cover = storage.upload(new MockMultipartFile("courseImage", "cover.png", "image/png", new byte[]{1}));
        assertThat(cover.url()).isEqualTo("https://res.cloudinary.com/demo/image/upload/engmaster/course-covers/cover.png");
        storage.delete(cover.publicId());
        server.verify();
    }

    @Test
    void explainsMissingCloudinaryConfigurationWithoutSendingTheCover() {
        var builder = RestClient.builder();
        var server = MockRestServiceServer.bindTo(builder).build();
        var storage = new CourseCoverStorage(builder.build(), "");
        var image = new MockMultipartFile("courseImage", "cover.png", "image/png", new byte[]{1});
        assertThatThrownBy(() -> storage.upload(image)).hasMessageContaining("CLOUDINARY_URL");
        server.verify();
    }
}
