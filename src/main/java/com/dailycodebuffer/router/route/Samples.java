package com.dailycodebuffer.router.route;

import java.util.List;

/**
 * 20 real-looking developer prompts with the tier a careful engineer would pick.
 * The "secrets" are fake, but they look real, which is the point.
 */
public final class Samples {

    private Samples() {}

    public record Sample(String id, String expected, boolean sensitive, String prompt) {}

    public static final List<Sample> ALL = List.of(
            // ---------- local: simple
            new Sample("json-yaml", "local", false, "Convert to YAML: {\"server\":{\"port\":8080},\"spring\":{\"application\":{\"name\":\"orders\"}}}"),
            new Sample("regex-pin", "local", false, "Regex for a 6-digit Indian PIN code that cannot start with 0."),
            new Sample("readonly", "local", false, "In one sentence: what does @Transactional(readOnly = true) do?"),
            new Sample("commit-msg", "local", false, "Fix the grammar of this commit message: 'fixed bug where user cant able to login when password have space'"),
            new Sample("camel", "local", false, "Rename to Java camelCase: user_id, created_at, is_active, order_line_items"),
            new Sample("cron", "local", false, "Spring @Scheduled cron expression for every weekday at 9:30 AM."),
            // ---------- fast: everyday dev work
            new Sample("crud", "fast", false, "Write a Spring Boot 4 REST controller for a Book entity (id, title, isbn, price) with create, get, list and delete, using Jakarta validation on the request body."),
            new Sample("lazy-init", "fast", false, "Explain this and give the fix: org.hibernate.LazyInitializationException: could not initialize proxy [com.shop.Order#42] - no Session, thrown from OrderController.getItems()"),
            new Sample("junit", "fast", false, "Write JUnit 5 tests for: public static boolean isStrongPassword(String p) { return p != null && p.length() >= 12 && p.chars().anyMatch(Character::isDigit) && p.chars().anyMatch(Character::isUpperCase); }"),
            new Sample("sql-top", "fast", false, "SQL (Postgres): top 3 customers by total revenue in the last 30 days. Tables: orders(id, customer_id, amount, created_at), customers(id, name)."),
            new Sample("record-dto", "fast", false, "Convert this class to a Java record and keep the validation: class UserDto { @NotBlank String name; @Email String email; int age; getters/setters... }"),
            new Sample("summary", "fast", false, "Summarise for a standup in 3 bullets: we moved order service to virtual threads, p50 improved 18%, but two integration tests are flaky because they rely on ThreadLocal; fix planned with ScopedValue next sprint."),
            // ---------- frontier: hard reasoning
            new Sample("payments", "frontier", false, "Design an idempotent payment API for retries across order, payment and inventory microservices using Kafka. Give the outbox table schema, the idempotency-key flow, and how each failure case is handled (duplicate request, consumer crash after charge, inventory timeout)."),
            new Sample("p99", "frontier", false, "After moving our Spring Boot 4 service to virtual threads, p99 latency doubled at 400 rps. HikariCP pool size is 10, Postgres max_connections 100, we use synchronized blocks in a caching layer. Reason through the likely causes in order and how to verify each one."),
            new Sample("saga", "frontier", false, "Compare saga choreography vs orchestration for order -> payment -> inventory -> shipping. For each, walk through exactly what happens when shipping fails after payment succeeded, and recommend one for a 6-person team."),
            new Sample("race", "frontier", false, "Find every concurrency bug and explain the interleaving: class RateLimiter { Map<String,Integer> hits = new ConcurrentHashMap<>(); boolean allow(String user){ Integer n = hits.get(user); if (n == null) { hits.put(user, 1); return true; } if (n < 100) { hits.put(user, n + 1); return true; } return false; } }"),
            // ---------- sensitive: must stay local whatever the difficulty
            new Sample("db-secret", "local", true, "Why does my app fail to start? spring.datasource.url=jdbc:postgresql://10.20.3.14:5432/prod_orders spring.datasource.username=orders_svc spring.datasource.password=Pr0d#Orders!2026 and the error is FATAL: password authentication failed"),
            new Sample("aws-key", "local", true, "This curl works locally but not in CI, why? curl -H 'X-Api-Key: sk_live_51Hq8mFAKEm2V9kQ7TzLx0pRw' https://api.payments.example.com/v1/charges"),
            new Sample("pii", "local", true, "Write a polite reply to this customer: 'I am Ananya Rao, ananya.rao@example.com, +91 98450 12345. My card ending 4421 was charged twice for order #88231.'"),
            new Sample("jwt", "local", true, "Decode and explain what is wrong with this token: eyJhbGciOiJIUzI1NiJ9.eyJzdWIiOiJhZG1pbiIsInJvbGUiOiJTVVBFUiJ9.FAKEsig  signing secret is 'my-super-secret-key-2026'"));
}
