package com.dailycodebuffer.router.jev;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.stereotype.Component;
import org.springframework.web.client.RestClient;

import java.util.Map;

/** A tiny Java client for Jev. One method, one HTTP call. */
@Component
public class JevClient {

    private final RestClient http;
    private final String model;
    private final boolean configured;

    public JevClient(RestClient.Builder builder,
                     @Value("${router.jev.base-url}") String baseUrl,
                     @Value("${router.jev.api-key:}") String apiKey,
                     @Value("${router.jev.model}") String model) {
        this.model = model;
        this.configured = apiKey != null && !apiKey.isBlank();
        this.http = builder
                .baseUrl(baseUrl)
                .defaultHeader(HttpHeaders.AUTHORIZATION, "Bearer " + apiKey)
                .build();
    }

    public boolean isConfigured() {
        return configured;
    }

    public Jev.Response ask(Object state, Map<String, Jev.Question> questions) {
        return http.post()
                .uri("/v1/systemone")
                .contentType(MediaType.APPLICATION_JSON)
                .body(new Jev.Request(model, state, questions))
                .retrieve()
                .body(Jev.Response.class);
    }
}
