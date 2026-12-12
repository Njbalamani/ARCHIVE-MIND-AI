package com.archivemind.storage;

import jakarta.annotation.PostConstruct;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;

import java.io.IOException;
import java.io.InputStream;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardCopyOption;
import java.security.DigestInputStream;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.util.HexFormat;

/**
 * Object-storage-compatible local store. Keys are content-addressed
 * (ab/abcdef...) so the same abstraction can be swapped for S3/MinIO
 * without storing binaries in relational columns.
 */
@Service
public class StorageService {

    private final Path root;

    public StorageService(@Value("${archivemind.storage.root}") String root) {
        this.root = Path.of(root).toAbsolutePath().normalize();
    }

    @PostConstruct
    void init() throws IOException {
        Files.createDirectories(root);
    }

    public record StoredObject(String storageKey, String sha256, long size) {}

    public StoredObject store(InputStream input, String originalName) throws IOException {
        Path tmp = Files.createTempFile(root, "upload-", ".tmp");
        MessageDigest digest = sha256Digest();
        long size;
        try (InputStream in = new DigestInputStream(input, digest)) {
            size = Files.copy(in, tmp, StandardCopyOption.REPLACE_EXISTING);
        }
        String hash = HexFormat.of().formatHex(digest.digest());
        String key = hash.substring(0, 2) + "/" + hash;
        Path target = resolve(key);
        Files.createDirectories(target.getParent());
        Files.move(tmp, target, StandardCopyOption.REPLACE_EXISTING);
        return new StoredObject(key, hash, size);
    }

    public byte[] readAllBytes(String key) throws IOException {
        return Files.readAllBytes(resolve(key));
    }

    public StoredObject copy(String key) throws IOException {
        try (InputStream in = Files.newInputStream(resolve(key))) {
            return store(in, key);
        }
    }

    public boolean exists(String key) {
        return Files.exists(resolve(key));
    }

    public long size(String key) throws IOException {
        return Files.size(resolve(key));
    }

    public String sha256(String key) throws IOException {
        MessageDigest digest = sha256Digest();
        try (InputStream in = new DigestInputStream(Files.newInputStream(resolve(key)), digest)) {
            byte[] buffer = new byte[8192];
            while (in.read(buffer) != -1) {
                // digest updated by stream
            }
        }
        return HexFormat.of().formatHex(digest.digest());
    }

    public Path resolve(String key) {
        Path p = root.resolve(key).normalize();
        if (!p.startsWith(root)) {
            throw new IllegalArgumentException("Invalid storage key");
        }
        return p;
    }

    public Path root() {
        return root;
    }

    private MessageDigest sha256Digest() {
        try {
            return MessageDigest.getInstance("SHA-256");
        } catch (NoSuchAlgorithmException e) {
            throw new IllegalStateException("SHA-256 unavailable", e);
        }
    }
}
