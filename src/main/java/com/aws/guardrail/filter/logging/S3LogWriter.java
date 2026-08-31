package com.aws.guardrail.filter.logging;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import software.amazon.awssdk.auth.credentials.AwsCredentialsProvider;
import software.amazon.awssdk.core.sync.RequestBody;
import software.amazon.awssdk.regions.Region;
import software.amazon.awssdk.services.s3.S3Client;
import software.amazon.awssdk.services.s3.model.PutObjectRequest;

import java.time.Instant;
import java.time.ZoneOffset;
import java.time.format.DateTimeFormatter;

/**
 * Writes guardrail assessment logs to S3 in Hive-partitioned JSON format.
 *
 * <p>S3 key structure:</p>
 * <pre>
 * {prefix}/year=YYYY/month=MM/day=DD/hour=HH/{timestamp}.json
 * </pre>
 */
public class S3LogWriter implements AutoCloseable {

    private static final Logger log = LoggerFactory.getLogger(S3LogWriter.class);
    private static final DateTimeFormatter DATE_FMT = DateTimeFormatter.ofPattern("yyyy-MM-dd");
    private static final DateTimeFormatter HOUR_FMT = DateTimeFormatter.ofPattern("HH");

    private final S3Client s3Client;
    private final String bucket;
    private final String prefix;
    private final boolean ownsClient;

    public S3LogWriter(String bucket, String prefix, Region region, AwsCredentialsProvider credentialsProvider) {
        this.bucket = bucket;
        this.prefix = prefix;
        this.s3Client = S3Client.builder()
                .region(region)
                .credentialsProvider(credentialsProvider)
                .build();
        this.ownsClient = true;
    }

    public S3LogWriter(String bucket, String prefix, S3Client s3Client) {
        this.bucket = bucket;
        this.prefix = prefix;
        this.s3Client = s3Client;
        this.ownsClient = false;
    }

    /**
     * Write a JSON log to S3 with Hive-style partitioning.
     */
    public void putLog(String json, Instant now) {
        String dateStr = DATE_FMT.format(now.atZone(ZoneOffset.UTC));
        String[] dateParts = dateStr.split("-");
        String hourStr = HOUR_FMT.format(now.atZone(ZoneOffset.UTC));

        String key = String.format("%s/year=%s/month=%s/day=%s/hour=%s/%s_%d.json",
                prefix, dateParts[0], dateParts[1], dateParts[2],
                hourStr, dateStr.replace("-", ""), now.toEpochMilli());

        s3Client.putObject(
                PutObjectRequest.builder()
                        .bucket(bucket)
                        .key(key)
                        .contentType("application/json")
                        .build(),
                RequestBody.fromString(json));

        log.debug("Log written to s3://{}/{}", bucket, key);
    }

    @Override
    public void close() {
        if (ownsClient) {
            try {
                s3Client.close();
            } catch (Exception e) {
                log.debug("Error closing S3 client", e);
            }
        }
    }
}
