package vn.iriaegis.enrollment;

import java.nio.ByteBuffer;
import java.nio.charset.StandardCharsets;
import java.security.GeneralSecurityException;
import java.security.SecureRandom;

import javax.crypto.Cipher;
import javax.crypto.Mac;
import javax.crypto.SecretKey;
import javax.crypto.spec.GCMParameterSpec;
import javax.crypto.spec.SecretKeySpec;

import org.springframework.stereotype.Component;

@Component
class CsvPayload {
    private static final int IV_LENGTH = 12;

    private final SecureRandom random = new SecureRandom();
    private final SecretKey key;

    CsvPayload(SecretKey jwtKey) throws GeneralSecurityException {
        Mac derivation = Mac.getInstance("HmacSHA256");
        derivation.init(jwtKey);
        this.key = new SecretKeySpec(derivation.doFinal("iriaegis:student-csv:v1".getBytes(StandardCharsets.UTF_8)), "AES");
    }

    byte[] encrypt(byte[] csv) throws GeneralSecurityException {
        byte[] iv = new byte[IV_LENGTH];
        random.nextBytes(iv);
        byte[] encrypted = cipher(Cipher.ENCRYPT_MODE, iv).doFinal(csv);
        return ByteBuffer.allocate(IV_LENGTH + encrypted.length).put(iv).put(encrypted).array();
    }

    byte[] decrypt(byte[] payload) throws GeneralSecurityException {
        var buffer = ByteBuffer.wrap(payload);
        byte[] iv = new byte[IV_LENGTH];
        buffer.get(iv);
        return cipher(Cipher.DECRYPT_MODE, iv).doFinal(payload, IV_LENGTH, buffer.remaining());
    }

    private Cipher cipher(int mode, byte[] iv) throws GeneralSecurityException {
        Cipher cipher = Cipher.getInstance("AES/GCM/NoPadding");
        cipher.init(mode, key, new GCMParameterSpec(128, iv));
        return cipher;
    }
}
