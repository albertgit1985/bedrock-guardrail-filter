package com.aws.guardrail.filter;

import com.fasterxml.jackson.annotation.JsonInclude;
import com.fasterxml.jackson.annotation.JsonProperty;

import java.util.List;
import java.util.Map;

/**
 * Structured log record for a Guardrail assessment.
 * Written as JSON to S3 for downstream analysis via Athena/QuickSight.
 *
 * Fields are flattened for easy Athena SQL queries.
 */
@JsonInclude(JsonInclude.Include.NON_NULL)
public class GuardrailLogRecord {

    @JsonProperty("timestamp")
    private long timestamp;

    @JsonProperty("date")
    private String date;

    @JsonProperty("hour")
    private String hour;

    @JsonProperty("guardrail_id")
    private String guardrailId;

    @JsonProperty("guardrail_version")
    private String guardrailVersion;

    @JsonProperty("source")
    private String source;

    @JsonProperty("input_text")
    private String inputText;

    @JsonProperty("action")
    private String action;

    @JsonProperty("action_reason")
    private String actionReason;

    @JsonProperty("output_text")
    private String outputText;

    @JsonProperty("latency_ms")
    private double latencyMs;

    @JsonProperty("assessments_json")
    private String assessmentsJson;

    @JsonProperty("content_policy_triggered")
    private boolean contentPolicyTriggered;

    @JsonProperty("content_policy_type")
    private String contentPolicyType;

    @JsonProperty("content_policy_confidence")
    private String contentPolicyConfidence;

    @JsonProperty("content_policy_strength")
    private String contentPolicyStrength;

    @JsonProperty("topic_policy_triggered")
    private boolean topicPolicyTriggered;

    @JsonProperty("topic_policy_name")
    private String topicPolicyName;

    @JsonProperty("word_policy_triggered")
    private boolean wordPolicyTriggered;

    @JsonProperty("word_policy_match")
    private String wordPolicyMatch;

    @JsonProperty("sensitive_info_triggered")
    private boolean sensitiveInfoTriggered;

    @JsonProperty("sensitive_info_type")
    private String sensitiveInfoType;

    @JsonProperty("contextual_grounding_triggered")
    private boolean contextualGroundingTriggered;

    @JsonProperty("contextual_grounding_score")
    private Double contextualGroundingScore;

    @JsonProperty("usage")
    private Map<String, Integer> usage;

    // Getters and Setters

    public long getTimestamp() {
        return timestamp;
    }

    public void setTimestamp(long timestamp) {
        this.timestamp = timestamp;
    }

    public String getDate() {
        return date;
    }

    public void setDate(String date) {
        this.date = date;
    }

    public String getHour() {
        return hour;
    }

    public void setHour(String hour) {
        this.hour = hour;
    }

    public String getGuardrailId() {
        return guardrailId;
    }

    public void setGuardrailId(String guardrailId) {
        this.guardrailId = guardrailId;
    }

    public String getGuardrailVersion() {
        return guardrailVersion;
    }

    public void setGuardrailVersion(String guardrailVersion) {
        this.guardrailVersion = guardrailVersion;
    }

    public String getSource() {
        return source;
    }

    public void setSource(String source) {
        this.source = source;
    }

    public String getInputText() {
        return inputText;
    }

    public void setInputText(String inputText) {
        this.inputText = inputText;
    }

    public String getAction() {
        return action;
    }

    public void setAction(String action) {
        this.action = action;
    }

    public String getActionReason() {
        return actionReason;
    }

    public void setActionReason(String actionReason) {
        this.actionReason = actionReason;
    }

    public String getOutputText() {
        return outputText;
    }

    public void setOutputText(String outputText) {
        this.outputText = outputText;
    }

    public double getLatencyMs() {
        return latencyMs;
    }

    public void setLatencyMs(double latencyMs) {
        this.latencyMs = latencyMs;
    }

    public String getAssessmentsJson() {
        return assessmentsJson;
    }

    public void setAssessmentsJson(String assessmentsJson) {
        this.assessmentsJson = assessmentsJson;
    }

    public boolean isContentPolicyTriggered() {
        return contentPolicyTriggered;
    }

    public void setContentPolicyTriggered(boolean contentPolicyTriggered) {
        this.contentPolicyTriggered = contentPolicyTriggered;
    }

    public String getContentPolicyType() {
        return contentPolicyType;
    }

    public void setContentPolicyType(String contentPolicyType) {
        this.contentPolicyType = contentPolicyType;
    }

    public String getContentPolicyConfidence() {
        return contentPolicyConfidence;
    }

    public void setContentPolicyConfidence(String contentPolicyConfidence) {
        this.contentPolicyConfidence = contentPolicyConfidence;
    }

    public String getContentPolicyStrength() {
        return contentPolicyStrength;
    }

    public void setContentPolicyStrength(String contentPolicyStrength) {
        this.contentPolicyStrength = contentPolicyStrength;
    }

    public boolean isTopicPolicyTriggered() {
        return topicPolicyTriggered;
    }

    public void setTopicPolicyTriggered(boolean topicPolicyTriggered) {
        this.topicPolicyTriggered = topicPolicyTriggered;
    }

    public String getTopicPolicyName() {
        return topicPolicyName;
    }

    public void setTopicPolicyName(String topicPolicyName) {
        this.topicPolicyName = topicPolicyName;
    }

    public boolean isWordPolicyTriggered() {
        return wordPolicyTriggered;
    }

    public void setWordPolicyTriggered(boolean wordPolicyTriggered) {
        this.wordPolicyTriggered = wordPolicyTriggered;
    }

    public String getWordPolicyMatch() {
        return wordPolicyMatch;
    }

    public void setWordPolicyMatch(String wordPolicyMatch) {
        this.wordPolicyMatch = wordPolicyMatch;
    }

    public boolean isSensitiveInfoTriggered() {
        return sensitiveInfoTriggered;
    }

    public void setSensitiveInfoTriggered(boolean sensitiveInfoTriggered) {
        this.sensitiveInfoTriggered = sensitiveInfoTriggered;
    }

    public String getSensitiveInfoType() {
        return sensitiveInfoType;
    }

    public void setSensitiveInfoType(String sensitiveInfoType) {
        this.sensitiveInfoType = sensitiveInfoType;
    }

    public boolean isContextualGroundingTriggered() {
        return contextualGroundingTriggered;
    }

    public void setContextualGroundingTriggered(boolean contextualGroundingTriggered) {
        this.contextualGroundingTriggered = contextualGroundingTriggered;
    }

    public Double getContextualGroundingScore() {
        return contextualGroundingScore;
    }

    public void setContextualGroundingScore(Double contextualGroundingScore) {
        this.contextualGroundingScore = contextualGroundingScore;
    }

    public Map<String, Integer> getUsage() {
        return usage;
    }

    public void setUsage(Map<String, Integer> usage) {
        this.usage = usage;
    }
}
