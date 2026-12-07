
package com.mathan.nimbusvault.integration;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.io.ByteArrayInputStream;
import java.io.InputStream;
import java.nio.charset.StandardCharsets;

import org.junit.jupiter.api.Test;
import org.testcontainers.containers.GenericContainer;
import org.testcontainers.junit.jupiter.Container;
import org.testcontainers.junit.jupiter.Testcontainers;
import org.testcontainers.utility.DockerImageName;
import org.testcontainers.containers.wait.strategy.Wait;

import io.minio.BucketExistsArgs;
import io.minio.GetObjectArgs;
import io.minio.MakeBucketArgs;
import io.minio.MinioClient;
import io.minio.PutObjectArgs;

@Testcontainers
class MinioContainerTest {

    private static final String ACCESS_KEY = "testaccesskey";
    private static final String SECRET_KEY = "testsecretkey123";
   
    @Container
    static final GenericContainer<?> MINIO =
            new GenericContainer<>(
                    DockerImageName.parse(
                            "pgsty/silo:RELEASE.2026-11-12T00-00-00Z"
                    )
            )
                    .withCommand("server /data --console-address :9001")
                    .withEnv("MINIO_ROOT_USER", ACCESS_KEY)
                    .withEnv("MINIO_ROOT_PASSWORD", SECRET_KEY)
                    .withExposedPorts(9000, 9001)
                    .waitingFor(
                            Wait.forHttp("/minio/health/ready")
                                    .forPort(9000)
                                    .forStatusCode(200)
                    );
    @Test
    void shouldCreateBucketUploadAndDownloadFile() throws Exception {

        MinioClient minioClient = MinioClient.builder()
                .endpoint(
                        "http://" + MINIO.getHost() + ":"
                                + MINIO.getMappedPort(9000)
                )
                .credentials(ACCESS_KEY, SECRET_KEY)
                .build();

        String bucketName = "nimbusvault-test";
        String objectName = "integration-test.txt";
        String originalContent = "NimbusVault MinIO integration test";

        boolean bucketExists = minioClient.bucketExists(
                BucketExistsArgs.builder()
                        .bucket(bucketName)
                        .build()
        );

        if (!bucketExists) {
            minioClient.makeBucket(
                    MakeBucketArgs.builder()
                            .bucket(bucketName)
                            .build()
            );
        }

        assertTrue(minioClient.bucketExists(
                BucketExistsArgs.builder()
                        .bucket(bucketName)
                        .build()
        ));

        byte[] fileBytes = originalContent.getBytes(StandardCharsets.UTF_8);

        minioClient.putObject(
                PutObjectArgs.builder()
                        .bucket(bucketName)
                        .object(objectName)
                        .stream(
                                new ByteArrayInputStream(fileBytes),
                                fileBytes.length,
                                -1
                        )
                        .contentType("text/plain")
                        .build()
        );

        try (InputStream inputStream = minioClient.getObject(
                GetObjectArgs.builder()
                        .bucket(bucketName)
                        .object(objectName)
                        .build()
        )) {
            String downloadedContent = new String(
                    inputStream.readAllBytes(),
                    StandardCharsets.UTF_8
            );

            assertEquals(originalContent, downloadedContent);
        }
    }
}
