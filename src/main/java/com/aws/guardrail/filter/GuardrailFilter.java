package com.aws.guardrail.filter;

import com.aws.guardrail.filter.logging.CloudWatchLogWriter;
import com.aws.guardrail.filter.logging.LogRecordBuilder;
import com.aws.guardrail.filter.logging.S3LogWriter;
import com.fasterxml.jackson.core.JsonProcessingException;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import software.amazon.awssdk.auth.credentials.AwsCredentialsProvider;
import software.amazon.awssdk.regions.Region;
import software.amazon.awssdk.services.bedrockruntime.BedrockRuntimeClient;
import software.amazon.awssdk.services.bedrockruntime.model.*;

import java.time.Instant;
import java.util.Objects;

/**
 * Core service that wraps Amazon Bedrock ApplyGuardrail API with automatic logging
 * to S3 and/or CloudWatch Logs.
 *
 * <p>Responsibilities:</p>
 * <ul>
 *   <li>Call ApplyGuardrail API</li>
 *   <li>Dispatch structured log to configured destinations (S3 / CloudWatch Logs)</li>
 * </ul>
 */
public class GuardrailFilter implements AutoCloseable {

    private static final Logger log = LoggerFactory.getLogger(GuardrailFilter.class);

    private final GuardrailConfig config;
    private final BedrockRuntimeClient bedrockClient;
    private final LogRecordBuilder logRecordBuilder;
    private final S3LogWriter s3LogWriter;
    private final CloudWatchLogWriter cwLogWriter;
    private final boolean ownsBedrockClient;

    /**
     * Creates a GuardrailFilter with auto-created AWS clients.
     */
    public static GuardrailFilter create(GuardrailConfig config) {
        Region region = config.getRegion();
        AwsCredentialsProvider creds = config.getCredentialsProvider();

        BedrockRuntimeClient bedrockClient = BedrockRuntimeClient.builder()
                .region(region).credentialsProvider(creds).build();

        S3LogWriter s3LogWriter = config.isEnableS3Logging()
                ? new S3LogWriter(config.getS3Bucket(), config.getS3Prefix(), region, creds)
                : null;

        CloudWatchLogWriter cwLogWriter = config.isEnableCloudWatchLogging()
                ? new CloudWatchLogWriter(config.getLogGroupName(), config.getLogStreamName(), region, creds)
                : null;

        return new GuardrailFilter(config, bedrockClient, s3LogWriter, cwLogWriter, true);
    }

    private GuardrailFilter(GuardrailConfig config,
                            BedrockRuntimeClient bedrockClient,
                            S3LogWriter s3LogWriter,
                            CloudWatchLogWriter cwLogWriter,
                            boolean ownsBedrockClient) {
        this.config = config;
        this.bedrockClient = bedrockClient;
        this.logRecordBuilder = new LogRecordBuilder(config);
        this.s3LogWriter = s3LogWriter;
        this.cwLogWriter = cwLogWriter;
        this.ownsBedrockClient = ownsBedrockClient;
    }

    public GuardrailResult filterInput(String text) {
        return applyGuardrail(text, GuardrailContentSource.INPUT);
    }

    public GuardrailResult filterOutput(String text) {
        return applyGuardrail(text, GuardrailContentSource.OUTPUT);
    }

    public GuardrailResult filter(String text, GuardrailContentSource source) {
        return applyGuardrail(text, source);
    }

    private GuardrailResult applyGuardrail(String text, GuardrailContentSource source) {
        Objects.requireNonNull(text, "text must not be null");
        Objects.requireNonNull(source, "source must not be null");

        // Build request
        ApplyGuardrailRequest.Builder requestBuilder = ApplyGuardrailRequest.builder()
                .guardrailIdentifier(config.getGuardrailId())
                .guardrailVersion(config.getGuardrailVersion())
                .source(source)
                .content(GuardrailContentBlock.builder()
                        .text(GuardrailTextBlock.builder().text(text).build())
                        .build());

        if (config.getOutputScope() == GuardrailConfig.OutputScope.FULL) {
            requestBuilder.outputScope(GuardrailOutputScope.FULL);
        }

        // Call API
        long startTime = System.nanoTime();
        ApplyGuardrailResponse response = bedrockClient.applyGuardrail(requestBuilder.build());
        double latencyMs = (System.nanoTime() - startTime) / 1_000_000.0;

        GuardrailResult result = new GuardrailResult(response, latencyMs);
        log.debug("ApplyGuardrail: action={}, latency={}ms", result.getAction(), latencyMs);

        // Build log record and dispatch
        dispatchLog(text, source, response, latencyMs);

        return result;
    }

    private void dispatchLog(String text, GuardrailContentSource source,
                             ApplyGuardrailResponse response, double latencyMs) {
        Instant now = Instant.now();
        GuardrailLogRecord record = logRecordBuilder.build(text, source, response, latencyMs, now);

        String json;
        try {
            json = logRecordBuilder.toJson(record);
        } catch (JsonProcessingException e) {
            log.error("Failed to serialize log record", e);
            return;
        }

        if (s3LogWriter != null) {
            try {
                s3LogWriter.putLog(json, now);
            } catch (Exception e) {
                log.warn("Failed to write log to S3: {}", e.getMessage(), e);
            }
        }

        if (cwLogWriter != null) {
            try {
                cwLogWriter.putLogEvent(json, now.toEpochMilli());
            } catch (Exception e) {
                log.warn("Failed to write log to CloudWatch: {}", e.getMessage(), e);
            }
        }
    }

    @Override
    public void close() {
        if (ownsBedrockClient) {
            try { bedrockClient.close(); } catch (Exception e) { log.debug("Error closing bedrock client", e); }
        }
        if (s3LogWriter != null) {
            try { s3LogWriter.close(); } catch (Exception e) { log.debug("Error closing S3 log writer", e); }
        }
        if (cwLogWriter != null) {
            try { cwLogWriter.close(); } catch (Exception e) { log.debug("Error closing CW log writer", e); }
        }
    }
}
