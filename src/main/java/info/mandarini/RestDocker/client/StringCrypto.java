package info.mandarini.RestDocker.client;

import javax.crypto.Cipher;
import javax.crypto.SecretKey;
import javax.crypto.SecretKeyFactory;
import javax.crypto.spec.GCMParameterSpec;
import javax.crypto.spec.PBEKeySpec;
import javax.crypto.spec.SecretKeySpec;
import java.nio.ByteBuffer;
import java.nio.charset.StandardCharsets;
import java.security.GeneralSecurityException;
import java.security.SecureRandom;
import java.util.Base64;

public final class StringCrypto {

    private static final int SALT_LEN = 16;
    private static final int IV_LEN = 12;
    private static final int KEY_LEN_BITS = 256;
    private static final int TAG_LEN_BITS = 128;
    private static final int PBKDF2_ITER = 150_000;
    private static final byte VERSION = 1;

    private static final SecureRandom RNG = new SecureRandom();

    private StringCrypto() {}

    public static String encryptToBase64(String plaintext, String passphrase) {
        if (plaintext == null) throw new IllegalArgumentException("plaintext is null");
        
        if (passphrase == null || passphrase.isBlank()) throw new IllegalArgumentException("passphrase is blank");

        byte[] salt = randomBytes(SALT_LEN);
        byte[] iv = randomBytes(IV_LEN);

        try {
            SecretKey key = deriveKey(passphrase, salt);

            Cipher cipher = Cipher.getInstance("AES/GCM/NoPadding");
            cipher.init(Cipher.ENCRYPT_MODE, key, new GCMParameterSpec(TAG_LEN_BITS, iv));

            byte[] ct = cipher.doFinal(plaintext.getBytes(StandardCharsets.UTF_8));

            ByteBuffer bb = ByteBuffer.allocate(1 + SALT_LEN + IV_LEN + ct.length);
            bb.put(VERSION).put(salt).put(iv).put(ct);

            return Base64.getEncoder().encodeToString(bb.array());
        } catch (GeneralSecurityException e) {
            throw new IllegalStateException("Encryption failed", e);
        }
    }

    public static String decryptFromBase64(String b64Payload, String passphrase) {
        if (b64Payload == null) throw new IllegalArgumentException("b64Payload is null");
        
        if (passphrase == null || passphrase.isBlank()) throw new IllegalArgumentException("passphrase is blank");

        byte[] payload;
        try {
            payload = Base64.getDecoder().decode(b64Payload);
        } catch (IllegalArgumentException e) {
            throw new IllegalArgumentException("Invalid Base64 payload", e);
        }

        if (payload.length < 1 + SALT_LEN + IV_LEN + 1) {
            throw new IllegalArgumentException("Payload too short");
        }

        ByteBuffer bb = ByteBuffer.wrap(payload);
        byte version = bb.get();
        if (version != VERSION) {
            throw new IllegalArgumentException("Unsupported version: " + version);
        }

        byte[] salt = new byte[SALT_LEN];
        byte[] iv = new byte[IV_LEN];
        bb.get(salt);
        bb.get(iv);

        byte[] ct = new byte[bb.remaining()];
        bb.get(ct);

        try {
            SecretKey key = deriveKey(passphrase, salt);

            Cipher cipher = Cipher.getInstance("AES/GCM/NoPadding");
            cipher.init(Cipher.DECRYPT_MODE, key, new GCMParameterSpec(TAG_LEN_BITS, iv));

            byte[] pt = cipher.doFinal(ct);
            return new String(pt, StandardCharsets.UTF_8);
        } catch (GeneralSecurityException e) {
            throw new IllegalArgumentException("Decryption failed (wrong key or tampered data)", e);
        }
    }

    private static SecretKey deriveKey(String passphrase, byte[] salt) throws GeneralSecurityException {
        PBEKeySpec spec = new PBEKeySpec(passphrase.toCharArray(), salt, PBKDF2_ITER, KEY_LEN_BITS);
        SecretKeyFactory skf = SecretKeyFactory.getInstance("PBKDF2WithHmacSHA256");
        byte[] keyBytes = skf.generateSecret(spec).getEncoded();
        return new SecretKeySpec(keyBytes, "AES");
    }

    private static byte[] randomBytes(int len) {
        byte[] b = new byte[len];
        RNG.nextBytes(b);
        return b;
    }
}