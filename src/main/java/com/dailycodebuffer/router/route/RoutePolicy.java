package com.dailycodebuffer.router.route;

import com.dailycodebuffer.router.fleet.Fleet;
import com.dailycodebuffer.router.route.Model.Decision;
import com.dailycodebuffer.router.route.Model.RouteSignals;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Component;

import java.util.Comparator;
import java.util.Map;

/**
 * Plain Java. Jev hands back probabilities; this class decides what they mean for YOUR business.
 * Rules run top to bottom, first match wins.
 */
@Component
public class RoutePolicy {

    private final double cascadeBelow;
    private final double privacyLock;

    public RoutePolicy(@Value("${router.policy.cascade-below}") double cascadeBelow,
                       @Value("${router.policy.privacy-lock}") double privacyLock) {
        this.cascadeBelow = cascadeBelow;
        this.privacyLock = privacyLock;
    }

    public Decision decide(RouteSignals s) {
        // 1. Second layer. SecretGuard already ran locally; this catches what it missed. Jev has seen the prompt
        //    by now, but Claude will not.
        if (s.sensitive() > privacyLock) {
            return new Decision("local", false, true,
                    "Privacy lock: p(sensitive)=%.2f. Not sent to Claude.".formatted(s.sensitive()));
        }
        // 2. Unsure between tiers: try the cheaper of the top two, then let Jev check the answer.
        if (s.tierConfidence() < cascadeBelow) {
            String cheaper = cheaperOfTopTwo(s.tierProbabilities(), s.tier());
            if (!"frontier".equals(cheaper)) {
                return new Decision(cheaper, true, false,
                        "Unsure (confidence %.2f < %.2f). Try %s first, verify, escalate if weak."
                                .formatted(s.tierConfidence(), cascadeBelow, cheaper));
            }
        }
        // 3. Confident: go straight to the tier Jev picked.
        return new Decision(s.tier(), false, false,
                "Confident: %s (%.2f).".formatted(s.tier(), s.tierConfidence()));
    }

    static String cheaperOfTopTwo(Map<String, Double> probs, String fallback) {
        if (probs == null || probs.size() < 2) return fallback;
        return probs.entrySet().stream()
                .sorted(Map.Entry.<String, Double>comparingByValue().reversed())
                .limit(2)
                .map(Map.Entry::getKey)
                .min(Comparator.comparingInt(Fleet.TIERS::indexOf))
                .orElse(fallback);
    }

    public double cascadeBelow() {
        return cascadeBelow;
    }
}
