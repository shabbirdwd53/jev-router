# Jev Router: System 1 picks which LLM answers

`SecretGuard` checks every prompt on your laptop first, in forced mode too. A known secret pattern goes
straight to the local model: no Jev, no Claude. It can miss secrets it has no pattern for.

Every other prompt goes to TypeSafe **Jev** (forced modes skip routing). In one call it answers four typed questions:
`tier` (local / fast / frontier), `difficulty` (0–3), `sensitive` (p of secrets/PII), `task`.
`RoutePolicy` (plain Java) turns that into a tier. When Jev is unsure, the cheaper tier answers and Jev
**verifies** the answer; a weak answer is escalated one tier up.

| tier | model | price per 1M in / out |
|---|---|---|
| local | `qwen3.5:9b` on Ollama | free, private |
| fast | `claude-haiku-5-5` | $0.10 / $0.50 |
| frontier | `claude-opus-5-5` | $4 / $20 |

## Run

```bash
./mvnw package -DskipTests
TYPESAFE_API_KEY=... ANTHROPIC_API_KEY=... java -jar target/jev-router-1.0.0.jar
```

Open http://localhost:8086. No `TYPESAFE_API_KEY` → the local LLM does the routing (the header says so).
No `ANTHROPIC_API_KEY` → everything is answered locally.

- **Playground:** one prompt, the calls made, the routing card, the answer, cost vs All-Frontier.
- **Compare: Frontier vs Auto:** runs one prompt both ways with real calls (so it pays for Opus), side by side.
- **20 prompts, live:** spend, % saved, tier split, privacy locks, routing accuracy.
- **Router race:** Jev vs the local LLM doing the routing (accuracy, p50/p95, leaked secrets).

`./mvnw test` runs the policy, secret check and workflow tests (no model, no key).

| file | what |
|---|---|
| `jev/Jev.java`, `jev/JevClient.java` | Java client for `POST /v1/systemone` |
| `route/Questions.java` | route + verify questions |
| `route/SecretGuard.java` | local secret patterns, run before any cloud call |
| `route/RoutePolicy.java` | privacy lock, cascade, confident pass-through |
| `route/RouterService.java` | the workflow: route → answer → verify → escalate |
| `fleet/Fleet.java` | the three Spring AI ChatClients and their prices |
| `route/JevEngine.java`, `route/LlmEngine.java` | Jev vs LLM doing the routing |
| `route/Samples.java` | 20 labelled developer prompts |
