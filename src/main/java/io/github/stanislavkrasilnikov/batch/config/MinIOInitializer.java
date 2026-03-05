package io.github.stanislavkrasilnikov.batch.config;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.ApplicationArguments;
import org.springframework.boot.ApplicationRunner;
import org.springframework.context.annotation.Profile;
import org.springframework.core.io.ClassPathResource;
import org.springframework.stereotype.Component;
import software.amazon.awssdk.core.sync.RequestBody;
import software.amazon.awssdk.services.s3.S3Client;
import software.amazon.awssdk.services.s3.model.HeadBucketRequest;
import software.amazon.awssdk.services.s3.model.NoSuchBucketException;

import java.io.InputStream;

@Component
@Profile("minio")
public class MinIOInitializer implements ApplicationRunner {

    private static final Logger log = LoggerFactory.getLogger(MinIOInitializer.class);
    private static final String CLASSPATH_CSV = "data/products.csv";

    private final S3Client s3Client;
    private final String bucket;
    private final String inputKey;

    public MinIOInitializer(S3Client s3Client,
                            @Value("${batch.s3.bucket}") String bucket,
                            @Value("${batch.s3.input-key}") String inputKey) {
        this.s3Client = s3Client;
        this.bucket = bucket;
        this.inputKey = inputKey;
    }

    private static final int MAX_ATTEMPTS = 15;
    private static final long DELAY_MS = 2_000;

    @Override
    public void run(ApplicationArguments args) {
        for (int attempt = 1; attempt <= MAX_ATTEMPTS; attempt++) {
            try {
                ensureBucketExists();
                ensureCsvExists();
                return;
            } catch (Exception e) {
                if (attempt == MAX_ATTEMPTS) {
                    throw new IllegalStateException("MinIO not ready after " + MAX_ATTEMPTS + " attempts", e);
                }
                log.warn("MinIO not ready (attempt {}/{}), retrying in {} ms: {}", attempt, MAX_ATTEMPTS, DELAY_MS, e.getMessage());
                try {
                    Thread.sleep(DELAY_MS);
                } catch (InterruptedException ie) {
                    Thread.currentThread().interrupt();
                    throw new IllegalStateException("Interrupted while waiting for MinIO", ie);
                }
            }
        }
    }

    private void ensureBucketExists() {
        try {
            s3Client.headBucket(HeadBucketRequest.builder().bucket(bucket).build());
            log.info("MinIO bucket '{}' already exists", bucket);
        } catch (NoSuchBucketException e) {
            s3Client.createBucket(b -> b.bucket(bucket));
            log.info("MinIO bucket '{}' created", bucket);
        }
    }

    private void ensureCsvExists() {
        try {
            s3Client.headObject(h -> h.bucket(bucket).key(inputKey));
            log.info("MinIO object s3://{}/{} already exists", bucket, inputKey);
        } catch (Exception e) {
            ClassPathResource resource = new ClassPathResource(CLASSPATH_CSV);
            try (InputStream is = resource.getInputStream()) {
                byte[] bytes = is.readAllBytes();
                s3Client.putObject(
                        p -> p.bucket(bucket).key(inputKey).contentLength((long) bytes.length),
                        RequestBody.fromBytes(bytes));
                log.info("Uploaded {} to s3://{}/{}", CLASSPATH_CSV, bucket, inputKey);
            } catch (Exception ex) {
                throw new IllegalStateException("Failed to upload " + CLASSPATH_CSV + " to MinIO", ex);
            }
        }
    }
}
