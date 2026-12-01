package com.dailycodebuffer.router;

import com.dailycodebuffer.router.fleet.Fleet;
import com.dailycodebuffer.router.jev.JevClient;
import com.dailycodebuffer.router.route.*;
import com.dailycodebuffer.router.route.Model.*;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;
import org.springframework.ai.chat.client.ChatClient;

import java.util.Map;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.within;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

/** What leaves the laptop, and what it costs. No model, no key. */
class RouterServiceTest {

    static final String SECRET = "why? spring.datasource.password=Pr0d#Orders!2026";

    final JevEngine jevEngine = mock(JevEngine.class);
    final LlmEngine llmEngine = mock(LlmEngine.class);
    final ChatClient local = mock(ChatClient.class, RETURNS_DEEP_STUBS);
    final ChatClient fast = mock(ChatClient.class, RETURNS_DEEP_STUBS);
    final ChatClient frontier = mock(ChatClient.class, RETURNS_DEEP_STUBS);
    RouterService service;

    @BeforeEach
    void setUp() {
        Fleet fleet = mock(Fleet.class);
        when(fleet.get("local")).thenReturn(new Fleet.Tier("local", "Local", "l", 0, 0, true, local));
        when(fleet.get("fast")).thenReturn(new Fleet.Tier("fast", "Fast", "f", 0.1, 0.5, true, fast));
        when(fleet.get("frontier")).thenReturn(new Fleet.Tier("frontier", "Frontier", "x", 4, 20, true, frontier));
        JevClient jev = mock(JevClient.class);
        when(jev.isConfigured()).thenReturn(true);
        service = new RouterService(fleet, jevEngine, llmEngine, new RoutePolicy(0.6, 0.5), jev, new SecretGuard(),
                "jev", 0.5, 0.042);
    }

    @ParameterizedTest
    @ValueSource(strings = {"auto", "local", "fast", "frontier"})
    void detectedSecretReachesOnlyTheLocalModel(String mode) {
        RouteResult r = service.ask(SECRET, mode, null);
        assertThat(r.finalTier()).isEqualTo("local");
        assertThat(r.decision().privacyLock()).isTrue();
        assertThat(r.decision().reason()).doesNotContain("Pr0d");
        verifyNoInteractions(jevEngine, llmEngine, fast, frontier);
    }

    @Test
    void routeOnlyDoesNotSendADetectedSecretToTheRouter() {
        assertThat(service.routeOnly(SECRET, "jev").engine()).isEqualTo("secret-guard");
        verifyNoInteractions(jevEngine, llmEngine);
    }

    @Test
    void forcedModeStillWorksForCleanPrompts() {
        assertThat(service.ask("design a saga", "frontier", null).finalTier()).isEqualTo("frontier");
    }

    @Test
    void routerCostCountsRouteAndVerifyCalls() {
        when(jevEngine.route(any())).thenReturn(new RouteSignals("jev", "fast", 0.5,
                Map.of("local", 0.45, "fast", 0.5), 1, 0, "code", 80, 1000, false));
        when(jevEngine.verify(any(), any())).thenReturn(new VerifySignals("jev", 0.1, 1, 80, 3000));
        RouteResult r = service.ask("clean prompt", "auto", null);
        assertThat(r.attempts()).hasSize(2);
        assertThat(r.finalTier()).isEqualTo("fast");
        assertThat(r.routerCostUsd()).isCloseTo(4000 * 0.042 / 1_000_000, within(1e-12));
    }
}
