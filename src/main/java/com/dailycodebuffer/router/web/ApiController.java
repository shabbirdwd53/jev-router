package com.dailycodebuffer.router.web;

import com.dailycodebuffer.router.fleet.Fleet;
import com.dailycodebuffer.router.route.Model.RouteResult;
import com.dailycodebuffer.router.route.Model.RouteSignals;
import com.dailycodebuffer.router.route.Questions;
import com.dailycodebuffer.router.route.RoutePolicy;
import com.dailycodebuffer.router.route.RouterService;
import com.dailycodebuffer.router.route.Samples;
import org.springframework.web.bind.annotation.*;

import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

@RestController
@RequestMapping("/api")
public class ApiController {

    public record AskRequest(String prompt, String mode, String engine) {}

    private final RouterService router;
    private final RoutePolicy policy;
    private final Fleet fleet;

    public ApiController(RouterService router, RoutePolicy policy, Fleet fleet) {
        this.router = router;
        this.policy = policy;
        this.fleet = fleet;
    }

    @GetMapping("/info")
    public Map<String, Object> info() {
        Map<String, Object> tiers = new LinkedHashMap<>();
        fleet.all().forEach((k, t) -> tiers.put(k, Map.of("label", t.label(), "model", t.model(),
                "inputPrice", t.inputPrice(), "outputPrice", t.outputPrice(), "available", t.available())));
        return Map.of("engine", router.activeEngine(), "jevAvailable", router.jevAvailable(),
                "cascadeBelow", policy.cascadeBelow(), "jevInputPrice", router.jevInputPrice(), "tiers", tiers, "questions", Questions.route());
    }

    @GetMapping("/samples")
    public List<Samples.Sample> samples() {
        return Samples.ALL;
    }

    @PostMapping("/ask")
    public RouteResult ask(@RequestBody AskRequest req) {
        return router.ask(req.prompt(), req.mode(), req.engine());
    }

    /** Routing only, no LLM answer: how fast and how right is the router itself? */
    @PostMapping("/route")
    public RouteSignals route(@RequestBody AskRequest req) {
        return router.routeOnly(req.prompt(), req.engine());
    }
}
