package com.aws.guardrail.filter;

import software.amazon.awssdk.auth.credentials.AwsCredentialsProvider;
import software.amazon.awssdk.regions.Region;

/**
 * Configuration for Bedrock Guardrail Filter.
 *
 * <p>Supports two logging destinations (can be enabled simultaneously):</p>
 * <ul>
 *   <li><b>S3</b> - For long-term storage and Athena/QuickSight analysis</li>
 *   <li><b>CloudWatch Logs</b> - For real-time monitoring and Logs Insights queries</li>
 * </ul>
 */
public class GuardrailConfig {

    private final String guardrailId;
    private final String guardrailVersion;
    private final Region region;
    private final AwsCredentialsProvider credentialsProvider;

    // S3 logging
    private final String s3Bucket;
    private final String s3Prefix;
    private final boolean enableS3Logging;

    // CloudWatch Logs
    private final String logGroupName;
    private final String logStreamName;
    private final boolean enableCloudWatchLogging;

    private final OutputScope outputScope;

    /**
     * Controls the detail level of guardrail assessments returned.
     */
    public enum OutputScope {
        INTERVENTIONS,
        FULL
    }

    private GuardrailConfig(Builder builder) {
        this.guardrailId = builder.guardrailId;
        this.guardrailVersion = builder.guardrailVersion;
        this.region = builder.region;
        this.credentialsProvider = builder.credentialsProvider;
        this.s3Bucket = builder.s3Bucket;
        this.s3Prefix = builder.s3Prefix;
        this.enableS3Logging = builder.enableS3Logging;
        this.logGroupName = builder.logGroupName;
        this.logStreamName = builder.logStreamName;
        this.enableCloudWatchLogging = builder.enableCloudWatchLogging;
        this.outputScope = builder.outputScope;
    }

    public String getGuardrailId() { return guardrailId; }
    public String getGuardrailVersion() { return guardrailVersion; }
    public Region getRegion() { return region; }
    public AwsCredentialsProvider getCredentialsProvider() { return credentialsProvider; }
    public String getS3Bucket() { return s3Bucket; }
    public String getS3Prefix() { return s3Prefix; }
    public boolean isEnableS3Logging() { return enableS3Logging; }
    public String getLogGroupName() { return logGroupName; }
    public String getLogStreamName() { return logStreamName; }
    public boolean isEnableCloudWatchLogging() { return enableCloudWatchLogging; }
    public OutputScope getOutputScope() { return outputScope; }

    /** @deprecated Use {@link #isEnableS3Logging()} instead. */
    @Deprecated
    public boolean isEnableLogging() { return enableS3Logging; }

    public static Builder builder() {
        return new Builder();
    }

    public static class Builder {
        private String guardrailId;
        private String guardrailVersion;
        private Region region;
        private AwsCredentialsProvider credentialsProvider;

        // S3
        private String s3Bucket;
        private String s3Prefix = "guardrail-logs";
        private boolean enableS3Logging = true;

        // CloudWatch Logs
        private String logGroupName = "/app/guardrail-assessments";
        private String logStreamName = "guardrail-assessments";
        private boolean enableCloudWatchLogging = false;

        private OutputScope outputScope = OutputScope.FULL;

        /** Required. Guardrail identifier (ID or ARN). */
        public Builder guardrailId(String guardrailId) {
            this.guardrailId = guardrailId;
            return this;
        }

        /** Required. Guardrail version number. */
        public Builder guardrailVersion(String guardrailVersion) {
            this.guardrailVersion = guardrailVersion;
            return this;
        }

        /** Required. AWS Region. */
        public Builder region(Region region) {
            this.region = region;
            return this;
        }

        /** Required. AWS credentials provider. */
        public Builder credentialsProvider(AwsCredentialsProvider credentialsProvider) {
            this.credentialsProvider = credentialsProvider;
            return this;
        }

        /** S3 bucket for assessment logs. Required when S3 logging is enabled. */
        public Builder s3Bucket(String s3Bucket) {
            this.s3Bucket = s3Bucket;
            return this;
        }

        /** S3 key prefix. Default: "guardrail-logs". */
        public Builder s3Prefix(String s3Prefix) {
            this.s3Prefix = s3Prefix;
            return this;
        }

        /** Enable/disable S3 logging. Default: true. */
        public Builder enableS3Logging(boolean enableS3Logging) {
            this.enableS3Logging = enableS3Logging;
            return this;
        }

        /** @deprecated Use {@link #enableS3Logging(boolean)} instead. */
        @Deprecated
        public Builder enableLogging(boolean enableLogging) {
            this.enableS3Logging = enableLogging;
            return this;
        }

        /**
         * CloudWatch Logs group name. Default: "/app/guardrail-assessments".
         * The log group will be created automatically if it doesn't exist.
         */
        public Builder logGroupName(String logGroupName) {
            this.logGroupName = logGroupName;
            return this;
        }

        /**
         * CloudWatch Logs stream name. Default: "guardrail-assessments".
         * The log stream will be created automatically if it doesn't exist.
         */
        public Builder logStreamName(String logStreamName) {
            this.logStreamName = logStreamName;
            return this;
        }

        /**
         * Enable CloudWatch Logs writing. Default: false.
         * When enabled, assessment logs are written to CloudWatch Logs for
         * real-time monitoring and Logs Insights queries.
         */
        public Builder enableCloudWatchLogging(boolean enableCloudWatchLogging) {
            this.enableCloudWatchLogging = enableCloudWatchLogging;
            return this;
        }

        /** Assessment output scope. Default: FULL. */
        public Builder outputScope(OutputScope outputScope) {
            this.outputScope = outputScope;
            return this;
        }

        public GuardrailConfig build() {
            if (guardrailId == null || guardrailId.isEmpty()) {
                throw new IllegalArgumentException("guardrailId is required");
            }
            if (guardrailVersion == null || guardrailVersion.isEmpty()) {
                throw new IllegalArgumentException("guardrailVersion is required");
            }
            if (region == null) {
                throw new IllegalArgumentException("region is required");
            }
            if (credentialsProvider == null) {
                throw new IllegalArgumentException("credentialsProvider is required");
            }
            if (enableS3Logging && (s3Bucket == null || s3Bucket.isEmpty())) {
                throw new IllegalArgumentException("s3Bucket is required when S3 logging is enabled");
            }
            if (enableCloudWatchLogging && (logGroupName == null || logGroupName.isEmpty())) {
                throw new IllegalArgumentException("logGroupName is required when CloudWatch logging is enabled");
            }
            return new GuardrailConfig(this);
        }
    }
}
