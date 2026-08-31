package com.aws.guardrail.filter.logging;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import software.amazon.awssdk.auth.credentials.AwsCredentialsProvider;
import software.amazon.awssdk.regions.Region;
import software.amazon.awssdk.services.cloudwatchlogs.CloudWatchLogsClient;
import software.amazon.awssdk.services.cloudwatchlogs.model.*;

import java.util.Collections;

/**
 * Writes structured guardrail assessment logs to CloudWatch Logs.
 *
 * <p>Automatically creates the log group and log stream if they don't exist.
 * Logs are written as JSON for easy querying with CloudWatch Logs Insights.</p>
 */
public class CloudWatchLogWriter implements AutoCloseable {

    private static final Logger log = LoggerFactory.getLogger(CloudWatchLogWriter.class);

    private final CloudWatchLogsClient logsClient;
    private final String logGroupName;
    private final String logStreamName;
    private final boolean ownsClient;
    private boolean initialized = false;

    public CloudWatchLogWriter(String logGroupName, String logStreamName,
                        Region region, AwsCredentialsProvider credentialsProvider) {
        this.logGroupName = logGroupName;
        this.logStreamName = logStreamName;
        this.logsClient = CloudWatchLogsClient.builder()
                .region(region)
                .credentialsProvider(credentialsProvider)
                .build();
        this.ownsClient = true;
    }

    public CloudWatchLogWriter(String logGroupName, String logStreamName,
                        CloudWatchLogsClient logsClient) {
        this.logGroupName = logGroupName;
        this.logStreamName = logStreamName;
        this.logsClient = logsClient;
        this.ownsClient = false;
    }

    /**
     * Ensure the log group and log stream exist (lazy init on first write).
     */
    private synchronized void ensureInitialized() {
        if (initialized) return;

        // Create log group
        try {
            logsClient.createLogGroup(CreateLogGroupRequest.builder()
                    .logGroupName(logGroupName)
                    .build());
            log.info("Created CloudWatch log group: {}", logGroupName);
        } catch (ResourceAlreadyExistsException e) {
            log.debug("Log group already exists: {}", logGroupName);
        }

        // Create log stream
        try {
            logsClient.createLogStream(CreateLogStreamRequest.builder()
                    .logGroupName(logGroupName)
                    .logStreamName(logStreamName)
                    .build());
            log.info("Created CloudWatch log stream: {}/{}", logGroupName, logStreamName);
        } catch (ResourceAlreadyExistsException e) {
            log.debug("Log stream already exists: {}/{}", logGroupName, logStreamName);
        }

        initialized = true;
    }

    /**
     * Write a JSON log event to CloudWatch Logs.
     *
     * @param json      JSON string to write
     * @param timestamp Unix epoch milliseconds
     */
    public void putLogEvent(String json, long timestamp) {
        ensureInitialized();

        InputLogEvent logEvent = InputLogEvent.builder()
                .timestamp(timestamp)
                .message(json)
                .build();

        PutLogEventsRequest request = PutLogEventsRequest.builder()
                .logGroupName(logGroupName)
                .logStreamName(logStreamName)
                .logEvents(Collections.singletonList(logEvent))
                .build();

        logsClient.putLogEvents(request);
        log.debug("Log event written to {}/{}", logGroupName, logStreamName);
    }

    String getLogGroupName() {
        return logGroupName;
    }

    String getLogStreamName() {
        return logStreamName;
    }

    @Override
    public void close() {
        if (ownsClient) {
            try {
                logsClient.close();
            } catch (Exception e) {
                log.debug("Error closing CloudWatch Logs client", e);
            }
        }
    }
}
