package com.mediconnect.document.storage;

import jakarta.servlet.MultipartConfigElement;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Bean;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Component;
import org.springframework.web.server.ResponseStatusException;
import software.amazon.awssdk.auth.credentials.*;
import software.amazon.awssdk.core.sync.RequestBody;
import software.amazon.awssdk.regions.Region;
import software.amazon.awssdk.services.s3.S3Client;
import software.amazon.awssdk.services.s3.model.ServerSideEncryption;

import javax.crypto.Cipher;
import javax.crypto.spec.GCMParameterSpec;
import javax.crypto.spec.SecretKeySpec;
import java.net.URI;
import java.nio.file.*;
import java.security.SecureRandom;
import java.util.Base64;
import java.util.UUID;
import static java.nio.charset.StandardCharsets.UTF_8;

@Component
public class PrivateStorage implements AutoCloseable {
    public static final int LIMIT = 5 * 1024 * 1024;
    private final Path directory;
    private final String bucket;
    private final S3Client client;
    private final SecretKeySpec key;
    private final SecureRandom random = new SecureRandom();

    @Bean
    MultipartConfigElement uploadLimits() {
        return new MultipartConfigElement("", LIMIT, LIMIT + 65536, LIMIT);
    }

    public PrivateStorage(@Value("${storage.directory:${user.home}/.mediconnect/documents}") Path directory,
                          @Value("${STORAGE_ENCRYPTION_KEY:}") String encodedKey,
                          @Value("${STORAGE_BUCKET:}") String bucket,
                          @Value("${STORAGE_REGION:}") String region,
                          @Value("${STORAGE_ENDPOINT:}") String endpoint,
                          @Value("${STORAGE_ACCESS_KEY:}") String access,
                          @Value("${STORAGE_SECRET_KEY:}") String secret) {
        this.directory = directory;
        this.bucket = bucket;
        byte[] bytes = Base64.getDecoder().decode(encodedKey);
        if (bytes.length != 0 && bytes.length != 32) throw new IllegalArgumentException("Expected 32 storage key bytes");
        key = bytes.length == 0 ? null : new SecretKeySpec(bytes, "AES");
        if (bucket.isBlank()) {
            if (!endpoint.isBlank()) throw new IllegalArgumentException("Missing STORAGE_BUCKET");
            client = null;
        } else {
            var builder = S3Client.builder().region(Region.of(region));
            if (!endpoint.isBlank()) {
                URI uri = URI.create(endpoint);
                if (!"https".equalsIgnoreCase(uri.getScheme())) throw new IllegalArgumentException("HTTPS required");
                builder.endpointOverride(uri).forcePathStyle(true);
            }
            if (!access.isBlank() || !secret.isBlank()) {
                builder.credentialsProvider(StaticCredentialsProvider.create(AwsBasicCredentials.create(access, secret)));
            }
            client = builder.build();
        }
    }

    // The UUID is generated on the server. Never resolve a submitted filename.
    private String objectName(String id) {
        return UUID.fromString(id).toString() + ".bin";
    }

    public void put(String id, byte[] plain) {
        try {
            byte[] nonce = new byte[12];
            random.nextBytes(nonce);
            var cipher = cipher(Cipher.ENCRYPT_MODE, id, nonce);
            byte[] data = new byte[nonce.length + cipher.getOutputSize(plain.length)];
            System.arraycopy(nonce, 0, data, 0, nonce.length);
            cipher.doFinal(plain, 0, plain.length, data, nonce.length);
            if (client != null) {
                client.putObject(b -> b.bucket(bucket).key(objectName(id))
                        .serverSideEncryption(ServerSideEncryption.AES256), RequestBody.fromBytes(data));
            } else {
                Files.createDirectories(directory);
                Files.write(directory.resolve(objectName(id)), data, StandardOpenOption.CREATE_NEW);
            }
        } catch (Exception ex) {
            throw new ResponseStatusException(HttpStatus.SERVICE_UNAVAILABLE, "Private storage unavailable");
        }
    }

    public byte[] read(String id) {
        try (var in = client == null ? Files.newInputStream(directory.resolve(objectName(id)))
                : client.getObject(b -> b.bucket(bucket).key(objectName(id)))) {
            byte[] nonce = in.readNBytes(12);
            byte[] data = in.readNBytes(LIMIT + 17);
            if (nonce.length != 12 || data.length > LIMIT + 16) throw new IllegalStateException();
            return cipher(Cipher.DECRYPT_MODE, id, nonce).doFinal(data);
        } catch (Exception ex) {
            throw new ResponseStatusException(HttpStatus.SERVICE_UNAVAILABLE, "Private storage unavailable");
        }
    }

    private Cipher cipher(int mode, String id, byte[] nonce) throws java.security.GeneralSecurityException {
        if (key == null) throw new IllegalStateException("Configure STORAGE_ENCRYPTION_KEY");
        Cipher cipher = Cipher.getInstance("AES/GCM/NoPadding");
        cipher.init(mode, key, new GCMParameterSpec(128, nonce));
        cipher.updateAAD(id.getBytes(UTF_8));
        return cipher;
    }

    public void discard(String id) {
        if (client != null) client.deleteObject(b -> b.bucket(bucket).key(objectName(id)));
        else {
            try {
                Files.deleteIfExists(directory.resolve(objectName(id)));
            } catch (java.io.IOException ex) {
                throw new IllegalStateException("Private storage cleanup failed", ex);
            }
        }
    }

    @Override public void close() {
        if (client != null) client.close();
    }
}
