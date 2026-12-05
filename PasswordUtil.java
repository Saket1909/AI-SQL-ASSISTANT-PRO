package com.aisqlassistant.utils;

import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.security.SecureRandom;
import java.util.Base64;

/**
 * Handles password hashing and verification.
 *
 * Uses a per-user random salt combined with SHA-256, stretched over multiple
 * rounds to slow down brute-force attempts. This avoids pulling in an extra
 * external dependency (e.g. BCrypt) while still never storing plaintext
 * passwords anywhere in the database.
 */
public final class PasswordUtil {

    private static final int SALT_LENGTH_BYTES = 16;
    private static final int HASH_ROUNDS = 10_000;
    private static final SecureRandom RANDOM = new SecureRandom();

    private PasswordUtil() { }

    public static String generateSalt() {
        byte[] salt = new byte[SALT_LENGTH_BYTES];
        RANDOM.nextBytes(salt);
        return Base64.getEncoder().encodeToString(salt);
    }

    public static String hash(String password, String salt) {
        try {
            MessageDigest digest = MessageDigest.getInstance("SHA-256");
            byte[] result = (salt + password).getBytes();
            for (int i = 0; i < HASH_ROUNDS; i++) {
                digest.reset();
                result = digest.digest(result);
            }
            return Base64.getEncoder().encodeToString(result);
        } catch (NoSuchAlgorithmException e) {
            throw new IllegalStateException("SHA-256 algorithm not available", e);
        }
    }

    public static boolean verify(String password, String salt, String expectedHash) {
        String actualHash = hash(password, salt);
        return constantTimeEquals(actualHash, expectedHash);
    }

    /** Avoids timing attacks when comparing hashes. */
    private static boolean constantTimeEquals(String a, String b) {
        if (a == null || b == null || a.length() != b.length()) return false;
        int result = 0;
        for (int i = 0; i < a.length(); i++) {
            result |= a.charAt(i) ^ b.charAt(i);
        }
        return result == 0;
    }

    /**
     * Basic password strength validation:
     * at least 8 characters, one digit, one letter.
     */
    public static String validateStrength(String password) {
        if (password == null || password.length() < 8) {
            return "Password must be at least 8 characters long.";
        }
        if (!password.matches(".*[A-Za-z].*")) {
            return "Password must contain at least one letter.";
        }
        if (!password.matches(".*\\d.*")) {
            return "Password must contain at least one digit.";
        }
        return null; // valid
    }
}
