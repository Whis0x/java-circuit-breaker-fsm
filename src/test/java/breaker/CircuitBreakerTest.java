package breaker;

import breaker.CircuitBreaker.State;
import java.time.Clock;
import java.time.Duration;
import java.time.Instant;
import java.time.ZoneId;
import java.time.ZoneOffset;

public class CircuitBreakerTest {

    static class MutableClock extends Clock {
        private Instant current;

        MutableClock(Instant initial) {
            this.current = initial;
        }

        void advance(Duration delta) {
            this.current = this.current.plus(delta);
        }

        @Override
        public ZoneId getZone() {
            return ZoneOffset.UTC;
        }

        @Override
        public Clock withZone(ZoneId zone) {
            return this;
        }

        @Override
        public Instant instant() {
            return current;
        }
    }

    public static void main(String[] args) {
        MutableClock clock = new MutableClock(Instant.parse("2026-11-27T12:00:00Z"));
        CircuitBreaker cb = new CircuitBreaker(3, Duration.ofSeconds(10), clock);

        assert cb.getState() == State.CLOSED : "Initial state must be CLOSED";
        assert cb.allowRequest() : "CLOSED state must allow requests";

        cb.recordFailure();
        cb.recordFailure();
        assert cb.getState() == State.CLOSED : "2 failures below threshold 3 must stay CLOSED";

        cb.recordFailure();
        assert cb.getState() == State.OPEN : "3rd failure must trip breaker to OPEN";
        assert !cb.allowRequest() : "OPEN breaker must block requests";

        clock.advance(Duration.ofSeconds(10));
        assert cb.getState() == State.HALF_OPEN : "Elapsed timeout must transition to HALF_OPEN";
        assert cb.allowRequest() : "First HALF_OPEN probe must be allowed";
        assert !cb.allowRequest() : "Concurrent second HALF_OPEN probe must be blocked";

        cb.recordFailure();
        assert cb.getState() == State.OPEN : "Failed probe must re-open breaker";

        clock.advance(Duration.ofSeconds(10));
        assert cb.allowRequest() : "Second recovery probe allowed after timeout";
        cb.recordSuccess();
        assert cb.getState() == State.CLOSED : "Successful probe must close breaker";
        assert cb.allowRequest() : "CLOSED breaker allows normal traffic";

        System.out.println("All Java CircuitBreaker FSM tests passed.");
    }
}
