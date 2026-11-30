package it.giovaganzerli.planning;

import java.util.HashSet;
import java.util.Set;

/** UI-thread state; late completions from a previous screen cannot hide a newer load. */
final class LoadingTracker {
    private final Set<Long> pending = new HashSet<>();
    private long next, started;
    long begin(long now) {
        if (pending.isEmpty()) started = now;
        long ticket = ++next; pending.add(ticket); return ticket;
    }
    void finish(long ticket) { pending.remove(ticket); }
    void reset() { pending.clear(); }
    boolean active() { return !pending.isEmpty(); }
    long elapsedSeconds(long now) { return active() ? Math.max(0, (now - started) / 1000) : 0; }
}
