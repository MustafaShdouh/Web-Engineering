package edu.se432.lrs.security;

import at.favre.lib.crypto.bcrypt.BCrypt;
import at.favre.lib.crypto.bcrypt.LongPasswordStrategies;
import at.favre.lib.crypto.bcrypt.LongPasswordStrategy;

import java.nio.charset.StandardCharsets;

/** Password hashing with BCrypt. The raw password is never stored or logged. */
public final class Passwords {

    private static final int COST = 12;
    private static final BCrypt.Version VERSION = BCrypt.Version.VERSION_2A;

    /**
     * BCrypt reads at most 71 bytes, but A.11 allows 72 characters (more bytes if not ASCII).
     * Only such long passwords are first shortened with SHA-512; all others are hashed as they are.
     */
    private static final LongPasswordStrategy LONG = LongPasswordStrategies.hashSha512(VERSION);

    private Passwords() {
    }

    public static String hash(String raw) {
        return BCrypt.with(LONG).hashToString(COST, raw.toCharArray());
    }

    /** False for a wrong password and also for a null or malformed hash; never throws. */
    public static boolean verify(String raw, String hash) {
        if (raw == null || hash == null) {
            return false;
        }
        try {
            return BCrypt.verifyer(VERSION, LONG)
                    .verify(raw.getBytes(StandardCharsets.UTF_8), hash.getBytes(StandardCharsets.UTF_8)).verified;
        } catch (RuntimeException e) {
            return false;
        }
    }
}
