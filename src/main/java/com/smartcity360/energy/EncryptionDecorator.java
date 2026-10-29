package com.smartcity360.energy;

import javax.crypto.Cipher;
import javax.crypto.spec.SecretKeySpec;
import java.nio.charset.StandardCharsets;
import java.util.Base64;

/**
 * Concrete Decorator: EncryptionDecorator
 * Encrypts telemetry data strings during writeStream operations
 * and decrypts telemetry data strings during readStream operations using AES-128.
 */
public class EncryptionDecorator extends DataStreamDecorator {

    private static final String ALGORITHM = "AES";
    private static final String TRANSFORMATION = "AES/ECB/PKCS5Padding";
    private static final String DEFAULT_KEY = "SmartCity360Key!"; // 16-byte AES key
    private static final String PREFIX = "ENC:";

    private final byte[] keyBytes;

    public EncryptionDecorator(DataStream wrappedStream) {
        this(wrappedStream, DEFAULT_KEY);
    }

    public EncryptionDecorator(DataStream wrappedStream, String key) {
        super(wrappedStream);
        if (key == null || key.length() != 16) {
            this.keyBytes = DEFAULT_KEY.getBytes(StandardCharsets.UTF_8);
        } else {
            this.keyBytes = key.getBytes(StandardCharsets.UTF_8);
        }
    }

    @Override
    public void writeStream(String data) {
        if (data == null || data.isEmpty()) {
            super.writeStream(data);
            return;
        }
        String encrypted = encrypt(data);
        super.writeStream(encrypted);
    }

    @Override
    public String readStream() {
        String data = super.readStream();
        if (data == null || !data.startsWith(PREFIX)) {
            return data;
        }
        return decrypt(data);
    }

    private String encrypt(String plainText) {
        try {
            SecretKeySpec secretKey = new SecretKeySpec(keyBytes, ALGORITHM);
            Cipher cipher = Cipher.getInstance(TRANSFORMATION);
            cipher.init(Cipher.ENCRYPT_MODE, secretKey);
            byte[] encryptedBytes = cipher.doFinal(plainText.getBytes(StandardCharsets.UTF_8));
            return PREFIX + Base64.getEncoder().encodeToString(encryptedBytes);
        } catch (Exception e) {
            throw new RuntimeException("Encryption failed in telemetry stream", e);
        }
    }

    private String decrypt(String cipherTextWithPrefix) {
        try {
            String base64Cipher = cipherTextWithPrefix.substring(PREFIX.length());
            byte[] cipherBytes = Base64.getDecoder().decode(base64Cipher);
            SecretKeySpec secretKey = new SecretKeySpec(keyBytes, ALGORITHM);
            Cipher cipher = Cipher.getInstance(TRANSFORMATION);
            cipher.init(Cipher.DECRYPT_MODE, secretKey);
            byte[] decryptedBytes = cipher.doFinal(cipherBytes);
            return new String(decryptedBytes, StandardCharsets.UTF_8);
        } catch (Exception e) {
            throw new RuntimeException("Decryption failed in telemetry stream", e);
        }
    }
}
