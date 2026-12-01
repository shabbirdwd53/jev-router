package com.dailycodebuffer.router.jev;

import com.fasterxml.jackson.annotation.JsonIgnoreProperties;
import com.fasterxml.jackson.annotation.JsonInclude;

import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/**
 * Wire types for TypeSafe's System One endpoint: POST /v1/systemone.
 *
 * You send a {@code state} plus named, typed questions. Jev answers every question in one pass
 * with probabilities, never with free text. There is no official Java SDK, so these records are it.
 */
public final class Jev {

    private Jev() {}

    // ---------- request ----------

    @JsonInclude(JsonInclude.Include.NON_NULL)
    public record Request(String model, Object state, Map<String, Question> questions) {}

    /**
     * type is one of noul | choice | score | box.
     * criteria: choice -> map of option name to description; score -> ordered list of level descriptions
     * (level number = index from 0); noul -> optional map with "true"/"false" descriptions.
     */
    @JsonInclude(JsonInclude.Include.NON_NULL)
    public record Question(String type, Object instructions, Object criteria) {

        public static Question noul(String instructions) {
            return new Question("noul", instructions, null);
        }

        public static Question choice(String instructions, Map<String, String> options) {
            return new Question("choice", instructions, new LinkedHashMap<>(options));
        }

        public static Question score(String instructions, List<String> levels) {
            return new Question("score", instructions, levels);
        }
    }

    // ---------- response ----------

    @JsonIgnoreProperties(ignoreUnknown = true)
    public record Response(String model, Map<String, Answer> answers, Usage usage) {}

    /** One answer. Which fields are set depends on {@code type}. */
    @JsonIgnoreProperties(ignoreUnknown = true)
    public record Answer(
            String type,
            Double noul,                       // noul: probability the statement is true (0..1)
            String choice,                     // choice: the selected option name
            Double score,                      // score: probability-weighted mean level (can be fractional)
            Double confidence,                 // choice/score: 0..1
            Map<String, Double> probabilities, // choice/score: full distribution
            Map<String, String> legend) {}     // score: level number -> description

    @JsonIgnoreProperties(ignoreUnknown = true)
    public record Usage(Integer input_tokens, Integer output_tokens) {}
}
