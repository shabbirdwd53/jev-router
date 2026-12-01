package com.dailycodebuffer.router.route;

import com.dailycodebuffer.router.fleet.Fleet;
import com.dailycodebuffer.router.jev.JevClient;
import com.dailycodebuffer.router.route.Model.*;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.ai.chat.metadata.Usage;
import org.springframework.ai.chat.model.ChatResponse;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.UUID;

/**
 * The whole workflow for one prompt:
 *
 *   prompt ─▶ SecretGuard (local): a match goes straight to the local LLM, no Jev, no Claude
 *          ─▶ Jev: route (tier, difficulty, sensitive, task)        ~ms
 *          ─▶ RoutePolicy (plain Java)                              0 ms
 *          ─▶ chosen LLM answers                                    seconds
 *          ─▶ [only if cascading] Jev: verify the answer            ~ms
 *          ─▶ [only if weak] escalate one tier up and answer again
 */
@Service
public class RouterService {

    private static final Logger log = LoggerFactory.getLogger(RouterService.class);

    private final Fleet fleet;
    private final JevEngine jevEngine;
    private final LlmEngine llmEngine;
    private final RoutePolicy policy;
    private final JevClient jev;
    private final SecretGuard guard;
    private final String configuredEngine;
    private final double verifyPass;
    private final double jevInputPrice;

    public RouterService(Fleet fleet, JevEngine jevEngine, LlmEngine llmEngine, RoutePolicy policy, JevClient jev,
                         SecretGuard guard,
                         @Value("${router.engine}") String configuredEngine,
                         @Value("${router.policy.verify-pass}") double verifyPass,
                         @Value("${router.jev.input-price}") double jevInputPrice) {
        this.fleet = fleet;
        this.jevEngine = jevEngine;
        this.llmEngine = llmEngine;
        this.policy = policy;
        this.jev = jev;
        this.guard = guard;
        this.configuredEngine = configuredEngine;
        this.verifyPass = verifyPass;
        this.jevInputPrice = jevInputPrice;
        if ("jev".equals(configuredEngine) && !jev.isConfigured()) {
            log.warn("ROUTER_ENGINE=jev but TYPESAFE_API_KEY is not set. Routing with the local LLM stand-in.");
        }
    }

    public String activeEngine() {
        return "jev".equals(configuredEngine) && jev.isConfigured() ? "jev" : "llm";
    }

    public double jevInputPrice() {
        return jevInputPrice;
    }

    public boolean jevAvailable() {
        return jev.isConfigured();
    }

    private RouterEngine engine(String override) {
        String e = override == null || override.isBlank() ? activeEngine() : override;
        if ("jev".equals(e) && !jev.isConfigured()) throw new IllegalStateException("TYPESAFE_API_KEY is not set");
        return "jev".equals(e) ? jevEngine : llmEngine;
    }

    /** Only the routing decision, no LLM answer. Cheap; used by the router benchmark. */
    public RouteSignals routeOnly(String prompt, String engine) {
        RouterEngine e = engine(engine);
        long t = System.nanoTime();
        if (guard.find(prompt).isPresent()) {
            return new RouteSignals("secret-guard", "local", 1, Map.of("local", 1.0), 0, 1, "n/a",
                    (System.nanoTime() - t) / 1_000_000, null, false);
        }
        return e.route(prompt);
    }

    /**
     * @param mode "auto" to let the router decide, or a tier id to force it (the "send everything to X" baseline)
     */
    public RouteResult ask(String prompt, String mode, String engineOverride) {
        long start = System.currentTimeMillis();
        RouterEngine engine = engine(engineOverride);
        boolean auto = mode == null || mode.isBlank() || "auto".equals(mode);

        RouteSignals signals = null;
        Decision decision;
        // Before anything leaves the laptop, in auto AND forced mode.
        String secret = guard.find(prompt).orElse(null);
        if (secret != null) {
            decision = new Decision("local", false, true,
                    "Secret check (on this laptop) found: " + secret + ". Jev and Claude never see this prompt.");
        } else if (auto) {
            signals = engine.route(prompt);
            decision = policy.decide(signals);
        } else {
            decision = new Decision(mode, false, false, "Forced: everything goes to " + mode + ".");
        }

        String tier = decision.tier();
        if (!fleet.get(tier).available()) {
            decision = new Decision("local", false, decision.privacyLock(),
                    decision.reason() + " (" + tier + " needs ANTHROPIC_API_KEY, so local answered.)");
            tier = "local";
        }

        List<Attempt> attempts = new ArrayList<>();
        Attempt first = call(tier, prompt);
        attempts.add(first);

        if (decision.cascade() && first.error() == null) {
            VerifySignals v = engine.verify(prompt, first.answer());
            boolean ok = v.answered() >= verifyPass;
            attempts.set(0, with(first, v, ok));
            String up = Fleet.above(tier);
            if (!ok && up != null && fleet.get(up).available()) {
                attempts.add(call(up, prompt));
            }
        }

        Attempt last = attempts.get(attempts.size() - 1);
        double cost = attempts.stream().mapToDouble(Attempt::costUsd).sum();
        // Every Jev call: the route call, plus the verify call when there was one.
        long jevTokens = signals == null || signals.inputTokens() == null ? 0 : signals.inputTokens();
        for (Attempt a : attempts) {
            if (a.verify() != null && a.verify().inputTokens() != null) jevTokens += a.verify().inputTokens();
        }
        double routerCost = jevTokens * jevInputPrice / 1_000_000.0;
        // Estimate, clearly labelled in the UI: same token counts, priced at the frontier tier.
        double allFrontier = fleet.get("frontier").cost(last.inputTokens(), last.outputTokens());

        return new RouteResult(UUID.randomUUID().toString().substring(0, 8), prompt, auto ? "auto" : mode,
                signals, decision, attempts, last.tier(), last.answer(), cost, routerCost, allFrontier,
                System.currentTimeMillis() - start, secret);
    }

    private Attempt call(String tierId, String prompt) {
        Fleet.Tier tier = fleet.get(tierId);
        long t = System.nanoTime();
        try {
            ChatResponse r = tier.client().prompt().user(prompt).call().chatResponse();
            long ms = (System.nanoTime() - t) / 1_000_000;
            String text = r == null || r.getResult() == null ? "" : r.getResult().getOutput().getText();
            long in = 0, out = 0;
            if (r != null && r.getMetadata() != null && r.getMetadata().getUsage() != null) {
                Usage u = r.getMetadata().getUsage();
                in = u.getPromptTokens() == null ? 0 : u.getPromptTokens();
                out = u.getCompletionTokens() == null ? 0 : u.getCompletionTokens();
            }
            return new Attempt(tierId, tier.model(), text, ms, in, out, tier.cost(in, out), null, true, null);
        } catch (RuntimeException e) {
            long ms = (System.nanoTime() - t) / 1_000_000;
            return new Attempt(tierId, tier.model(), "", ms, 0, 0, 0, null, false, String.valueOf(e.getMessage()));
        }
    }

    private static Attempt with(Attempt a, VerifySignals v, boolean ok) {
        return new Attempt(a.tier(), a.model(), a.answer(), a.latencyMs(), a.inputTokens(), a.outputTokens(),
                a.costUsd(), v, ok, a.error());
    }
}
