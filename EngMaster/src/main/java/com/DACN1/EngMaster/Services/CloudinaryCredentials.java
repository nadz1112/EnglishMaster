package com.DACN1.EngMaster.Services;

import java.net.URI;
import java.util.Objects;
import java.util.Optional;

record CloudinaryCredentials(String cloud, String key, String secret) {
    static Optional<CloudinaryCredentials> parse(String configuration) {
        try {
            URI uri = URI.create(configuration.strip());
            String cloud = uri.getHost();
            String[] userInfo = Objects.toString(uri.getUserInfo(), "").split(":", 2);
            if ("cloudinary".equals(uri.getScheme()) && cloud != null && cloud.matches("[a-zA-Z0-9_-]+")
                    && userInfo.length == 2 && !userInfo[0].isBlank() && !userInfo[1].isBlank()) {
                return Optional.of(new CloudinaryCredentials(cloud, userInfo[0], userInfo[1]));
            }
        } catch (IllegalArgumentException ignored) {
            // Keep credentials out of errors and logs.
        }
        return Optional.empty();
    }
}
