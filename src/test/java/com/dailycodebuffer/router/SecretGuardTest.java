package com.dailycodebuffer.router;

import com.dailycodebuffer.router.route.Samples;
import com.dailycodebuffer.router.route.SecretGuard;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;

import static org.assertj.core.api.Assertions.assertThat;

class SecretGuardTest {

    private final SecretGuard guard = new SecretGuard();

    @Test
    void catchesEverySensitiveSampleAndNoOther() {
        for (Samples.Sample s : Samples.ALL) {
            assertThat(guard.find(s.prompt()).isPresent()).as(s.id()).isEqualTo(s.sensitive());
        }
    }

    @ParameterizedTest
    @ValueSource(strings = {
            "DB_PASSWORD=hunter2x", "{\"password\": \"a(b c\"}", "password: letmein", "the secret is 'my-key-1'",
            "AWS AKIAABCDEFGHIJKLMNOP", "postgres://app:pw@db:5432/x", "-----BEGIN RSA PRIVATE KEY-----",
            "Authorization: Bearer abcdefghij1234567890", "mail a@b.co", "call +91 98450 12345",
            "card 4111 1111 1111 1111", "OPENAI_API_KEY=sk-abcdefghijklmnop1234"})
    void catches(String prompt) {
        assertThat(guard.find(prompt)).isPresent();
    }

    @ParameterizedTest
    @ValueSource(strings = {
            "password=${DB_PASSWORD}", "password: string", "password is incorrect", "String password = user.getPassword();",
            "How do I rotate an API key?", "order 1234567890123456", "@Email String email"})
    void ignores(String prompt) {
        assertThat(guard.find(prompt)).isEmpty();
    }
}
