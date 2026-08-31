package com.aws.guardrail.filter;

import software.amazon.awssdk.auth.credentials.AwsCredentialsProvider;
import software.amazon.awssdk.regions.Region;
import software.amazon.awssdk.services.bedrockruntime.model.GuardrailContentSource;

/**
 * Simplified entry point for Bedrock Guardrail filtering with automatic logging.
 *
 * <p>Supports two logging destinations (can be enabled simultaneously):</p>
 * <ul>
 *   <li><b>S3</b> (default on) - Long-term storage, Athena/QuickSight analysis</li>
 *   <li><b>CloudWatch Logs</b> (default off) - Real-time monitoring, Dashboard, Logs Insights</li>
 * </ul>
 *
 * <p>Example with both S3 and CloudWatch Logs:</p>
 * <pre>
 * try (BedrockGuardrail guardrail = BedrockGuardrail.builder()
 *         .guardrailId("abc123")
 *         .guardrailVersion("1")
 *         .region(Region.EU_WEST_2)
 *         .credentialsProvider(ProfileCredentialsProvider.create("guardrails"))
 *         .s3Bucket("my-guardrail-logs")
 *         .enableCloudWatchLogging(true)
 *         .logGroupName("/app/guardrail-assessments")
 *         .build()) {
 *
 *     GuardrailResult result = guardrail.filterInput("user text");
 * }
 * </pre>
 */
public class BedrockGuardrail implements AutoCloseable {

    private final GuardrailFilter filter;

    private BedrockGuardrail(GuardrailFilter filter) {
        this.filter = filter;
    }

    public GuardrailResult filterInput(String text) {
        return filter.filterInput(text);
    }

    public GuardrailResult filterOutput(String text) {
        return filter.filterOutput(text);
    }

    public GuardrailResult filter(String text, GuardrailContentSource source) {
        return filter.filter(text, source);
    }

    @Override
    public void close() {
        filter.close();
    }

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

        private GuardrailConfig.OutputScope outputScope = GuardrailConfig.OutputScope.FULL;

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

        // ---- S3 logging ----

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

        // ---- CloudWatch Logs ----

        /**
         * Enable CloudWatch Logs writing. Default: false.
         * When enabled, logs are written to CloudWatch for real-time Dashboard and Logs Insights.
         */
        public Builder enableCloudWatchLogging(boolean enableCloudWatchLogging) {
            this.enableCloudWatchLogging = enableCloudWatchLogging;
            return this;
        }

        /**
         * CloudWatch Logs group name. Default: "/app/guardrail-assessments".
         * Created automatically if it doesn't exist.
         */
        public Builder logGroupName(String logGroupName) {
            this.logGroupName = logGroupName;
            return this;
        }

        /**
         * CloudWatch Logs stream name. Default: "guardrail-assessments".
         * Created automatically if it doesn't exist.
         */
        public Builder logStreamName(String logStreamName) {
            this.logStreamName = logStreamName;
            return this;
        }

        // ---- Other ----

        /** Assessment output scope. Default: FULL. */
        public Builder outputScope(GuardrailConfig.OutputScope outputScope) {
            this.outputScope = outputScope;
            return this;
        }

        public BedrockGuardrail build() {
            GuardrailConfig config = GuardrailConfig.builder()
                    .guardrailId(guardrailId)
                    .guardrailVersion(guardrailVersion)
                    .region(region)
                    .credentialsProvider(credentialsProvider)
                    .s3Bucket(s3Bucket)
                    .s3Prefix(s3Prefix)
                    .enableS3Logging(enableS3Logging)
                    .logGroupName(logGroupName)
                    .logStreamName(logStreamName)
                    .enableCloudWatchLogging(enableCloudWatchLogging)
                    .outputScope(outputScope)
                    .build();

            GuardrailFilter filter = GuardrailFilter.create(config);
            return new BedrockGuardrail(filter);
        }
    }
}
