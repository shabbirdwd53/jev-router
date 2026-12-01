package com.dailycodebuffer.router.route;

import java.util.List;
import java.util.Map;

/** Value types for one routed request. */
public final class Model {

    private Model() {}

    /** What the router engine (Jev or the LLM stand-in) said about a prompt. */
    public record RouteSignals(String engine, String tier, double tierConfidence, Map<String, Double> tierProbabilities,
                               double difficulty, double sensitive, String task, long latencyMs, Integer inputTokens,
                               boolean selfReported) {}

    /** What the engine said about an answer. */
    public record VerifySignals(String engine, double answered, double quality, long latencyMs,
                                Integer inputTokens) {}

    /** What the policy (plain Java) decided. */
    public record Decision(String tier, boolean cascade, boolean privacyLock, String reason) {}

    /** One LLM call. A request has 1 attempt, or 2 when a cascaded answer is escalated. */
    public record Attempt(String tier, String model, String answer, long latencyMs, long inputTokens, long outputTokens,
                          double costUsd, VerifySignals verify, boolean accepted, String error) {}

    public record RouteResult(String id, String prompt, String mode, RouteSignals signals, Decision decision,
                              List<Attempt> attempts, String finalTier, String answer, double costUsd,
                              double routerCostUsd, double allFrontierEstimateUsd, long totalMs,
                              String secretFound) {}
}
