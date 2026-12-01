package com.dailycodebuffer.router.route;

import com.dailycodebuffer.router.fleet.Fleet;
import com.dailycodebuffer.router.route.Model.RouteSignals;
import com.dailycodebuffer.router.route.Model.VerifySignals;
import org.springframework.ai.chat.client.ChatClient;
import org.springframework.stereotype.Component;

import java.util.Map;

/**
 * The "before" picture: the local LLM answers Jev's questions via structured output.
 * It works, but it costs seconds per prompt, and its "confidence" is a number it made up.
 */
@Component
public class LlmEngine implements RouterEngine {

    record RouteAnswer(String tier, double confidence, int difficulty, boolean sensitive, String task) {}

    record VerifyAnswer(boolean answered, int quality) {}

    private final ChatClient chat;
    private final String name;

    public LlmEngine(Fleet fleet) {
        this.chat = fleet.get("local").client();
        this.name = "llm:" + fleet.get("local").model();
    }

    @Override
    public RouteSignals route(String prompt) {
        String q = """
                You route developer prompts to the cheapest model tier that will still answer well.

                PROMPT:
                <<<
                %s
                >>>

                tier: one of %s
                %s
                confidence: 0.0-1.0, how sure you are of the tier
                difficulty: integer 0-3
                %s
                sensitive: true if the prompt contains a secret (password, API key, token, private key) or a real
                           person's personal data (name with phone, email, address or card)
                task: one of %s
                """.formatted(prompt, Questions.TIERS.keySet(), lines(Questions.TIERS),
                numbered(Questions.DIFFICULTY), Questions.TASKS.keySet());
        long t = System.nanoTime();
        RouteAnswer a = chat.prompt().user(q).call().entity(RouteAnswer.class);
        long ms = (System.nanoTime() - t) / 1_000_000;
        String tier = Questions.TIERS.containsKey(a.tier()) ? a.tier() : "fast";
        return new RouteSignals(name, tier, a.confidence(), Map.of(tier, a.confidence()),
                a.difficulty(), a.sensitive() ? 1 : 0, a.task(), ms, null, true);
    }

    @Override
    public VerifySignals verify(String prompt, String response) {
        String q = """
                Did RESPONSE fully and correctly answer PROMPT?
                PROMPT:
                <<<
                %s
                >>>
                RESPONSE:
                <<<
                %s
                >>>
                answered: true or false
                quality: integer 0-3
                %s
                """.formatted(prompt, response, numbered(Questions.QUALITY));
        long t = System.nanoTime();
        VerifyAnswer a = chat.prompt().user(q).call().entity(VerifyAnswer.class);
        long ms = (System.nanoTime() - t) / 1_000_000;
        return new VerifySignals(name, a.answered() ? 1 : 0, a.quality(), ms, null);
    }

    private static String lines(Map<String, String> m) {
        StringBuilder sb = new StringBuilder();
        m.forEach((k, v) -> sb.append("  ").append(k).append(": ").append(v).append('\n'));
        return sb.toString().stripTrailing();
    }

    private static String numbered(java.util.List<String> l) {
        StringBuilder sb = new StringBuilder();
        for (int i = 0; i < l.size(); i++) sb.append("  ").append(i).append(": ").append(l.get(i)).append('\n');
        return sb.toString().stripTrailing();
    }
}
