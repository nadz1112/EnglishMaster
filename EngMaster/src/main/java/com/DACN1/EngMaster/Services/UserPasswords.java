package com.DACN1.EngMaster.Services;

import javax.crypto.SecretKeyFactory;
import javax.crypto.spec.PBEKeySpec;
import java.nio.charset.StandardCharsets;
import java.security.GeneralSecurityException;
import java.security.MessageDigest;
import java.security.SecureRandom;
import java.util.Base64;

final class UserPasswords {
    private static final String PREFIX = "{pbkdf2-sha256}";
    private static final SecureRandom RANDOM = new SecureRandom();

    private UserPasswords() {}

    static String encode(String password) {
        byte[] salt = new byte[16];
        RANDOM.nextBytes(salt);
        var encoder = Base64.getEncoder();
        return PREFIX + encoder.encodeToString(salt) + "$" + encoder.encodeToString(derive(password, salt));
    }

    static boolean matches(String password, String saved) {
        if (password == null || saved == null) return false;
        if (!saved.startsWith(PREFIX)) {
            return MessageDigest.isEqual(saved.getBytes(StandardCharsets.UTF_8), password.getBytes(StandardCharsets.UTF_8));
        }
        String[] parts = saved.substring(PREFIX.length()).split("\\$", 2);
        if (parts.length != 2) return false;
        try {
            var decoder = Base64.getDecoder();
            return MessageDigest.isEqual(decoder.decode(parts[1]), derive(password, decoder.decode(parts[0])));
        } catch (IllegalArgumentException invalidEncoding) {
            return false;
        }
    }

    private static byte[] derive(String password, byte[] salt) {
        var key = new PBEKeySpec(password.toCharArray(), salt, 600_000, 256);
        try {
            return SecretKeyFactory.getInstance("PBKDF2WithHmacSHA256").generateSecret(key).getEncoded();
        } catch (GeneralSecurityException failure) {
            throw new IllegalStateException("Password hashing unavailable", failure);
        } finally {
            key.clearPassword();
        }
    }
}
