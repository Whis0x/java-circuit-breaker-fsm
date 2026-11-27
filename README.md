# Java Circuit Breaker FSM (`Java 21`)

Zero-dependency, thread-safe three-state circuit breaker finite state machine (`CLOSED`, `OPEN`, `HALF_OPEN`) with deterministic `java.time.Clock` injection and single-probe `HALF_OPEN` recovery gating.

## State Transitions
- **`CLOSED` -> `OPEN`:** Trips immediately when consecutive failures reach `failureThreshold`.
- **`OPEN` -> `HALF_OPEN`:** Transitions automatically once `openTimeout` elapses on the injected `Clock`.
- **`HALF_OPEN` -> `CLOSED` / `OPEN`:** Permits a single recovery probe; closes and resets failure counters on `recordSuccess()`, or immediately re-opens on `recordFailure()`.

## Quickstart
```bash
mkdir -p out
javac -d out src/main/java/breaker/CircuitBreaker.java src/test/java/breaker/CircuitBreakerTest.java
java -ea -cp out breaker.CircuitBreakerTest
```
