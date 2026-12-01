package com.dailycodebuffer.router.route;

import com.dailycodebuffer.router.jev.Jev;
import com.dailycodebuffer.router.jev.JevClient;
import com.dailycodebuffer.router.route.Model.RouteSignals;
import com.dailycodebuffer.router.route.Model.VerifySignals;
import org.springframework.stereotype.Component;

import java.util.Map;

/** System 1. One HTTP call per prompt, typed answers, probabilities, no text. */
@Component
public class JevEngine implements RouterEngine {

    private final JevClient jev;

    public JevEngine(JevClient jev) {
        this.jev = jev;
    }

    @Override
    public RouteSignals route(String prompt) {
        long t = System.nanoTime();
        Jev.Response r = jev.ask(Map.of("prompt", prompt), Questions.route());
        long ms = (System.nanoTime() - t) / 1_000_000;
        Map<String, Jev.Answer> a = r.answers();
        Jev.Answer tier = a.get("tier");
        return new RouteSignals(r.model(), tier.choice(), z(tier.confidence()), tier.probabilities(),
                z(a.get("difficulty").score()), z(a.get("sensitive").noul()), a.get("task").choice(),
                ms, r.usage() == null ? null : r.usage().input_tokens(), false);
    }

    @Override
    public VerifySignals verify(String prompt, String response) {
        long t = System.nanoTime();
        Jev.Response r = jev.ask(Map.of("prompt", prompt, "response", response), Questions.verify());
        long ms = (System.nanoTime() - t) / 1_000_000;
        return new VerifySignals(r.model(), z(r.answers().get("answered").noul()),
                z(r.answers().get("quality").score()), ms,
                r.usage() == null ? null : r.usage().input_tokens());
    }

    private static double z(Double d) {
        return d == null ? 0 : d;
    }
}
