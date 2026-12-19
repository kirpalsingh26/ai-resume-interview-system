package com.estimateai.storage;

import com.estimateai.config.AppProperties;
import org.springframework.stereotype.Service;

import javax.crypto.Mac;
import javax.crypto.spec.SecretKeySpec;
import java.io.IOException;
import java.io.InputStream;
import java.nio.file.Files;
import java.nio.file.Path;
import java.security.MessageDigest;
import java.time.Instant;
import java.util.HexFormat;
import java.util.UUID;

@Service
public class LocalObjectStorage {

    private final Path root;
    private final String signingSecret;

    public LocalObjectStorage(AppProperties properties) {
        this.root = Path.of(properties.storage().localPath()).toAbsolutePath().normalize();
        this.signingSecret = properties.storage().signingSecret();
    }

    public StoredObject save(UUID userId, String originalName, InputStream input) throws IOException {
        Files.createDirectories(root);
        String key = userId + "/" + Instant.now().toEpochMilli() + "-" + UUID.randomUUID() + "-" + sanitize(originalName);
        Path target = root.resolve(key).normalize();
        if (!target.startsWith(root)) {
            throw new IOException("Invalid storage key");
        }
        Files.createDirectories(target.getParent());
        byte[] bytes = input.readAllBytes();
        Files.write(target, bytes);
        return new StoredObject(key, bytes.length, sha256(bytes), bytes);
    }

    public byte[] read(String key) throws IOException {
        Path target = root.resolve(key).normalize();
        if (!target.startsWith(root) || !Files.exists(target)) {
            throw new IOException("Object not found");
        }
        return Files.readAllBytes(target);
    }

    public String sign(String key, Instant expiresAt) {
        return hmac(key + "|" + expiresAt.getEpochSecond());
    }

    public boolean verify(String key, long expires, String signature) {
        if (Instant.now().getEpochSecond() > expires) {
            return false;
        }
        return hmac(key + "|" + expires).equals(signature);
    }

    private String hmac(String value) {
        try {
            Mac mac = Mac.getInstance("HmacSHA256");
            mac.init(new SecretKeySpec(signingSecret.getBytes(), "HmacSHA256"));
            return HexFormat.of().formatHex(mac.doFinal(value.getBytes()));
        } catch (Exception e) {
            throw new IllegalStateException(e);
        }
    }

    private static String sha256(byte[] bytes) {
        try {
            return HexFormat.of().formatHex(MessageDigest.getInstance("SHA-256").digest(bytes));
        } catch (Exception e) {
            throw new IllegalStateException(e);
        }
    }

    private static String sanitize(String name) {
        return Path.of(name).getFileName().toString().replaceAll("[^A-Za-z0-9._-]", "_");
    }

    public record StoredObject(String key, long size, String checksum, byte[] bytes) {}
}
