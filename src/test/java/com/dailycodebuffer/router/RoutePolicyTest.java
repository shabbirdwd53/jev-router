package com.dailycodebuffer.router;

import com.dailycodebuffer.router.route.Model.Decision;
import com.dailycodebuffer.router.route.Model.RouteSignals;
import com.dailycodebuffer.router.route.RoutePolicy;
import org.junit.jupiter.api.Test;

import java.util.Map;

import static org.assertj.core.api.Assertions.assertThat;

/** The deterministic half. No model, no key. */
class RoutePolicyTest {

    private final RoutePolicy policy = new RoutePolicy(0.6, 0.5);

    private RouteSignals s(String tier, double conf, Map<String, Double> probs, double sensitive) {
        return new RouteSignals("test", tier, conf, probs, 1.5, sensitive, "code", 90, 200, false);
    }

    @Test
    void secretsStayLocalEvenForHardPrompts() {
        Decision d = policy.decide(s("frontier", 0.95, Map.of("frontier", 0.95), 0.9));
        assertThat(d.tier()).isEqualTo("local");
        assertThat(d.privacyLock()).isTrue();
    }

    @Test
    void confidentGoesStraightThrough() {
        Decision d = policy.decide(s("frontier", 0.88, Map.of("local", 0.02, "fast", 0.10, "frontier", 0.88), 0.01));
        assertThat(d.tier()).isEqualTo("frontier");
        assertThat(d.cascade()).isFalse();
    }

    @Test
    void unsureTriesTheCheaperOfTopTwoAndVerifies() {
        Decision d = policy.decide(s("frontier", 0.48, Map.of("local", 0.10, "fast", 0.42, "frontier", 0.48), 0.01));
        assertThat(d.tier()).isEqualTo("fast");
        assertThat(d.cascade()).isTrue();
    }
}
