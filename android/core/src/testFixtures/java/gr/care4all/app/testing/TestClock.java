package gr.care4all.app.testing;

import java.time.Clock;
import java.time.Instant;
import java.time.LocalDateTime;
import java.time.ZoneId;

import gr.care4all.app.data.model.GreekTime;

/** Ρολόι που δείχνει όποια ώρα Ελλάδας ορίσει το test και προχωρά μόνο όταν του το ζητήσουμε. */
public class TestClock extends Clock {

    private LocalDateTime now;

    public TestClock(LocalDateTime now) {
        this.now = now;
    }

    public void set(LocalDateTime newTime) {
        now = newTime;
    }

    @Override
    public ZoneId getZone() {
        return GreekTime.ZONE;
    }

    @Override
    public Clock withZone(ZoneId zone) {
        return Clock.fixed(instant(), zone);
    }

    @Override
    public Instant instant() {
        return now.atZone(GreekTime.ZONE).toInstant();
    }
}
