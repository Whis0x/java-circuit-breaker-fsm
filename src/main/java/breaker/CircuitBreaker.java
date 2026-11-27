package breaker;

import java.time.Clock;
import java.time.Duration;
import java.time.Instant;
import java.util.Objects;

public class CircuitBreaker {

    public enum State {
        CLOSED,
        OPEN,
        HALF_OPEN
    }

    private final int failureThreshold;
    private final Duration openTimeout;
    private final Clock clock;

    private State state = State.CLOSED;
    private int consecutiveFailures = 0;
    private Instant openedAt = null;
    private boolean halfOpenProbeInFlight = false;

    public CircuitBreaker(int failureThreshold, Duration openTimeout, Clock clock) {
        if (failureThreshold <= 0) {
            throw new IllegalArgumentException("failureThreshold must be positive");
        }
        this.failureThreshold = failureThreshold;
        this.openTimeout = Objects.requireNonNull(openTimeout, "openTimeout must not be null");
        this.clock = Objects.requireNonNull(clock, "clock must not be null");
    }

    public synchronized State getState() {
        if (state == State.OPEN && openedAt != null) {
            if (!clock.instant().isBefore(openedAt.plus(openTimeout))) {
                state = State.HALF_OPEN;
                halfOpenProbeInFlight = false;
            }
        }
        return state;
    }

    public synchronized boolean allowRequest() {
        State current = getState();
        if (current == State.CLOSED) {
            return true;
        }
        if (current == State.HALF_OPEN && !halfOpenProbeInFlight) {
            halfOpenProbeInFlight = true;
            return true;
        }
        return false;
    }

    public synchronized void recordSuccess() {
        consecutiveFailures = 0;
        openedAt = null;
        halfOpenProbeInFlight = false;
        state = State.CLOSED;
    }

    public synchronized void recordFailure() {
        State current = getState();
        if (current == State.HALF_OPEN) {
            state = State.OPEN;
            openedAt = clock.instant();
            halfOpenProbeInFlight = false;
            return;
        }
        consecutiveFailures++;
        if (consecutiveFailures >= failureThreshold) {
            state = State.OPEN;
            openedAt = clock.instant();
        }
    }
}
