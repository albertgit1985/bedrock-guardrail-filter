package com.aws.guardrail.filter;

import software.amazon.awssdk.services.bedrockruntime.model.ApplyGuardrailResponse;

/**
 * Result of a Guardrail filter operation.
 * Provides easy access to the action taken and output text.
 */
public class GuardrailResult {

    private final String action;
    private final String actionReason;
    private final String outputText;
    private final boolean intervened;
    private final ApplyGuardrailResponse rawResponse;
    private final double latencyMs;

    public GuardrailResult(ApplyGuardrailResponse response, double latencyMs) {
        this.rawResponse = response;
        this.action = response.actionAsString();
        this.actionReason = response.actionReason();
        this.latencyMs = latencyMs;
        this.intervened = "GUARDRAIL_INTERVENED".equals(this.action);

        // Extract output text
        if (response.outputs() != null && !response.outputs().isEmpty()) {
            this.outputText = response.outputs().get(0).text();
        } else {
            this.outputText = null;
        }
    }

    /**
     * The action taken by the guardrail: "NONE" or "GUARDRAIL_INTERVENED".
     */
    public String getAction() {
        return action;
    }

    /**
     * Reason for intervention (null if no intervention).
     */
    public String getActionReason() {
        return actionReason;
    }

    /**
     * The output text (modified/blocked message if intervened, or original if passed).
     */
    public String getOutputText() {
        return outputText;
    }

    /**
     * Whether the guardrail intervened (blocked or modified the content).
     */
    public boolean isIntervened() {
        return intervened;
    }

    /**
     * The raw AWS SDK response for advanced inspection.
     */
    public ApplyGuardrailResponse getRawResponse() {
        return rawResponse;
    }

    /**
     * Latency of the ApplyGuardrail API call in milliseconds.
     */
    public double getLatencyMs() {
        return latencyMs;
    }

    @Override
    public String toString() {
        return "GuardrailResult{" +
                "action='" + action + '\'' +
                ", intervened=" + intervened +
                ", outputText='" + (outputText != null ? outputText.substring(0, Math.min(100, outputText.length())) : "null") + '\'' +
                ", latencyMs=" + latencyMs +
                '}';
    }
}
