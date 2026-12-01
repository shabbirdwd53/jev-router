package com.dailycodebuffer.router.fleet;

import org.springframework.ai.anthropic.AnthropicChatModel;
import org.springframework.ai.anthropic.AnthropicChatOptions;
import org.springframework.ai.chat.client.ChatClient;
import org.springframework.ai.chat.model.ChatModel;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Component;

import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/**
 * The three brains the router can send a prompt to. Spring AI makes them all look the same: a ChatClient.
 *
 *   local    : qwen on Ollama. Free, private, slower on hard stuff.
 *   fast     : Claude Haiku 5.5. Cheap and quick.
 *   frontier : Claude Opus 5.5. The best answer, the highest price.
 */
@Component
public class Fleet {

    public static final List<String> TIERS = List.of("local", "fast", "frontier");

    public record Tier(String id, String label, String model, double inputPrice, double outputPrice,
                       boolean available, ChatClient client) {

        /** USD for one call, from real token counts. Prices are per 1M tokens. */
        public double cost(long in, long out) {
            return (in * inputPrice + out * outputPrice) / 1_000_000.0;
        }
    }

    private final Map<String, Tier> tiers = new LinkedHashMap<>();

    public Fleet(ChatModel ollama,
                 @Value("${router.tiers.local.label}") String localLabel,
                 @Value("${router.tiers.local.model}") String localModel,
                 @Value("${router.tiers.fast.label}") String fastLabel,
                 @Value("${router.tiers.fast.model}") String fastModel,
                 @Value("${router.tiers.fast.input-price}") double fastIn,
                 @Value("${router.tiers.fast.output-price}") double fastOut,
                 @Value("${router.tiers.frontier.label}") String frontierLabel,
                 @Value("${router.tiers.frontier.model}") String frontierModel,
                 @Value("${router.tiers.frontier.input-price}") double frontierIn,
                 @Value("${router.tiers.frontier.output-price}") double frontierOut) {

        tiers.put("local", new Tier("local", localLabel, localModel, 0, 0, true, ChatClient.builder(ollama).build()));

        String key = System.getenv("ANTHROPIC_API_KEY");
        boolean claude = key != null && !key.isBlank();
        tiers.put("fast", new Tier("fast", fastLabel, fastModel, fastIn, fastOut, claude, claude ? anthropic(key, fastModel) : null));
        tiers.put("frontier", new Tier("frontier", frontierLabel, frontierModel, frontierIn, frontierOut, claude, claude ? anthropic(key, frontierModel) : null));
    }

    private static ChatClient anthropic(String apiKey, String model) {
        var options = AnthropicChatOptions.builder()
                .apiKey(apiKey)
                .model(model)
                // No temperature: current Claude models reject it
                .maxTokens(4096)
                .build();
        return ChatClient.builder(AnthropicChatModel.builder().options(options).build()).build();
    }

    public Tier get(String id) {
        Tier t = tiers.get(id);
        if (t == null) throw new IllegalArgumentException("unknown tier " + id);
        return t;
    }

    public Map<String, Tier> all() {
        return tiers;
    }

    /** One step up the ladder, or null at the top. */
    public static String above(String tier) {
        int i = TIERS.indexOf(tier);
        return i < 0 || i >= TIERS.size() - 1 ? null : TIERS.get(i + 1);
    }
}
