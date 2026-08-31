package com.aws.guardrail.filter.logging;

import com.aws.guardrail.filter.GuardrailConfig;
import com.aws.guardrail.filter.GuardrailLogRecord;
import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.fasterxml.jackson.databind.SerializationFeature;
import software.amazon.awssdk.services.bedrockruntime.model.*;

import java.time.Instant;
import java.time.ZoneOffset;
import java.time.format.DateTimeFormatter;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

/**
 * Builds a structured {@link GuardrailLogRecord} from an ApplyGuardrail API response.
 * Extracts and flattens policy trigger details for easy downstream querying.
 */
public class LogRecordBuilder {

    private static final ObjectMapper MAPPER = new ObjectMapper()
            .configure(SerializationFeature.FAIL_ON_EMPTY_BEANS, false);
    private static final DateTimeFormatter DATE_FMT = DateTimeFormatter.ofPattern("yyyy-MM-dd");
    private static final DateTimeFormatter HOUR_FMT = DateTimeFormatter.ofPattern("HH");

    private final GuardrailConfig config;

    public LogRecordBuilder(GuardrailConfig config) {
        this.config = config;
    }

    /**
     * Build a log record from an API response.
     */
    public GuardrailLogRecord build(String inputText, GuardrailContentSource source,
                                    ApplyGuardrailResponse response, double latencyMs,
                                    Instant now) {
        GuardrailLogRecord record = new GuardrailLogRecord();

        // Basic fields
        record.setTimestamp(now.getEpochSecond());
        record.setDate(DATE_FMT.format(now.atZone(ZoneOffset.UTC)));
        record.setHour(HOUR_FMT.format(now.atZone(ZoneOffset.UTC)));
        record.setGuardrailId(config.getGuardrailId());
        record.setGuardrailVersion(config.getGuardrailVersion());
        record.setSource(source.toString());
        record.setInputText(inputText);
        record.setAction(response.actionAsString());
        record.setActionReason(response.actionReason());
        record.setLatencyMs(latencyMs);

        // Output text
        if (response.outputs() != null && !response.outputs().isEmpty()) {
            record.setOutputText(response.outputs().get(0).text());
        }

        // Full assessments JSON
        try {
            record.setAssessmentsJson(MAPPER.writeValueAsString(response.assessments()));
        } catch (JsonProcessingException e) {
            record.setAssessmentsJson("[]");
        }

        // Usage
        if (response.usage() != null) {
            Map<String, Integer> usageMap = new HashMap<>();
            putIfNotNull(usageMap, "topicPolicyUnits", response.usage().topicPolicyUnits());
            putIfNotNull(usageMap, "contentPolicyUnits", response.usage().contentPolicyUnits());
            putIfNotNull(usageMap, "wordPolicyUnits", response.usage().wordPolicyUnits());
            putIfNotNull(usageMap, "sensitiveInformationPolicyUnits", response.usage().sensitiveInformationPolicyUnits());
            putIfNotNull(usageMap, "sensitiveInformationPolicyFreeUnits", response.usage().sensitiveInformationPolicyFreeUnits());
            putIfNotNull(usageMap, "contextualGroundingPolicyUnits", response.usage().contextualGroundingPolicyUnits());
            record.setUsage(usageMap);
        }

        // Extract flattened policy triggers
        if (response.assessments() != null) {
            for (GuardrailAssessment assessment : response.assessments()) {
                extractContentPolicy(assessment, record);
                extractTopicPolicy(assessment, record);
                extractWordPolicy(assessment, record);
                extractSensitiveInfoPolicy(assessment, record);
                extractContextualGrounding(assessment, record);
            }
        }

        return record;
    }

    /**
     * Serialize a log record to JSON.
     */
    public String toJson(GuardrailLogRecord record) throws JsonProcessingException {
        return MAPPER.writeValueAsString(record);
    }

    // ---- Policy extraction ----

    private void extractContentPolicy(GuardrailAssessment assessment, GuardrailLogRecord record) {
        if (assessment.contentPolicy() == null) return;
        List<GuardrailContentFilter> filters = assessment.contentPolicy().filters();
        if (filters == null) return;
        for (GuardrailContentFilter filter : filters) {
            if ("BLOCKED".equals(filter.actionAsString())) {
                record.setContentPolicyTriggered(true);
                record.setContentPolicyType(filter.typeAsString());
                record.setContentPolicyConfidence(filter.confidenceAsString());
                record.setContentPolicyStrength(filter.filterStrengthAsString());
                break;
            }
        }
    }

    private void extractTopicPolicy(GuardrailAssessment assessment, GuardrailLogRecord record) {
        if (assessment.topicPolicy() == null) return;
        List<GuardrailTopic> topics = assessment.topicPolicy().topics();
        if (topics == null) return;
        for (GuardrailTopic topic : topics) {
            if ("BLOCKED".equals(topic.actionAsString())) {
                record.setTopicPolicyTriggered(true);
                record.setTopicPolicyName(topic.name());
                break;
            }
        }
    }

    private void extractWordPolicy(GuardrailAssessment assessment, GuardrailLogRecord record) {
        if (assessment.wordPolicy() == null) return;
        List<GuardrailCustomWord> words = assessment.wordPolicy().customWords();
        if (words == null) return;
        for (GuardrailCustomWord word : words) {
            if ("BLOCKED".equals(word.actionAsString())) {
                record.setWordPolicyTriggered(true);
                record.setWordPolicyMatch(word.match());
                break;
            }
        }
    }

    private void extractSensitiveInfoPolicy(GuardrailAssessment assessment, GuardrailLogRecord record) {
        if (assessment.sensitiveInformationPolicy() == null) return;
        List<GuardrailPiiEntityFilter> entities = assessment.sensitiveInformationPolicy().piiEntities();
        if (entities == null) return;
        for (GuardrailPiiEntityFilter entity : entities) {
            if ("BLOCKED".equals(entity.actionAsString()) || "ANONYMIZED".equals(entity.actionAsString())) {
                record.setSensitiveInfoTriggered(true);
                record.setSensitiveInfoType(entity.typeAsString());
                break;
            }
        }
    }

    private void extractContextualGrounding(GuardrailAssessment assessment, GuardrailLogRecord record) {
        if (assessment.contextualGroundingPolicy() == null) return;
        List<GuardrailContextualGroundingFilter> filters = assessment.contextualGroundingPolicy().filters();
        if (filters == null) return;
        for (GuardrailContextualGroundingFilter filter : filters) {
            if ("BLOCKED".equals(filter.actionAsString())) {
                record.setContextualGroundingTriggered(true);
                record.setContextualGroundingScore(filter.score());
                break;
            }
        }
    }

    private void putIfNotNull(Map<String, Integer> map, String key, Integer value) {
        if (value != null) {
            map.put(key, value);
        }
    }
}
