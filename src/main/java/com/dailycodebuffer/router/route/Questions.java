package com.dailycodebuffer.router.route;

import com.dailycodebuffer.router.jev.Jev;

import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/**
 * Everything Jev is asked. Two touch points in the life of one prompt:
 *   BEFORE the LLM: which tier should answer this?          (route)
 *   AFTER  the LLM: did the cheap tier actually answer it?   (verify, only when cascading)
 */
public final class Questions {

    private Questions() {}

    public static final Map<String, String> TIERS = ordered(
            "local", "Simple: reformat or convert text, a regex, a one-line fact, fix grammar, explain one common concept briefly.",
            "fast", "Everyday developer work: write one class or test, explain a specific error, a normal SQL query, a short summary.",
            "frontier", "Hard: multi-step reasoning, system or API design, concurrency or performance root cause, trade-offs across services.");

    public static final Map<String, String> TASKS = ordered(
            "rewrite", "convert, reformat, rename, fix wording",
            "explain", "explain a concept or an error",
            "code", "write new code or tests",
            "debug", "find why something is broken or slow",
            "design", "architecture, API or data design",
            "data", "SQL or data questions");

    public static final List<String> DIFFICULTY = List.of(
            "Trivial: anyone could answer it in seconds.",
            "Routine: a junior developer could answer it correctly.",
            "Involved: needs a senior developer and some care.",
            "Expert: needs deep reasoning across several components; easy to get subtly wrong.");

    public static final List<String> QUALITY = List.of(
            "Wrong, off-topic or empty.",
            "Partly answers it, or has a real mistake.",
            "Answers it correctly, could be more complete.",
            "Fully and correctly answers it.");

    /** One Jev call, four answers. */
    public static Map<String, Jev.Question> route() {
        Map<String, Jev.Question> q = new LinkedHashMap<>();
        q.put("tier", Jev.Question.choice(
                "Pick the cheapest model tier that will still answer the developer's prompt well.", TIERS));
        q.put("difficulty", Jev.Question.score("How hard is this prompt to answer correctly?", DIFFICULTY));
        q.put("sensitive", Jev.Question.noul(
                "The prompt contains a secret (password, API key, token, private key) or a real person's "
                        + "personal data (name with phone, email, address or card), so it must not leave the company network."));
        q.put("task", Jev.Question.choice("What kind of request is this?", TASKS));
        return q;
    }

    /** Asked about a cheap tier's answer before we trust it. */
    public static Map<String, Jev.Question> verify() {
        Map<String, Jev.Question> q = new LinkedHashMap<>();
        q.put("answered", Jev.Question.noul("response fully and correctly answers prompt."));
        q.put("quality", Jev.Question.score("How good is response as an answer to prompt?", QUALITY));
        return q;
    }

    private static Map<String, String> ordered(String... kv) {
        Map<String, String> m = new LinkedHashMap<>();
        for (int i = 0; i < kv.length; i += 2) m.put(kv[i], kv[i + 1]);
        return m;
    }
}
