package hmgapi.mods.projection.carplay;

/** Distinguishes wireless bridge transport churn from actual CarPlay finalization. */
final class CpSessionLifecycle {
    private boolean active, wireless, tracked;
    private int generation;
    private long restartEpoch;
    synchronized void start(boolean wireless, boolean tracked) {
        generation++;
        active = true;
        this.wireless = wireless;
        this.tracked = tracked;
    }
    synchronized void end() { active = false; wireless = false; generation++; }
    synchronized boolean active() { return active; }
    synchronized boolean wireless() { return active && tracked && wireless; }
    synchronized int generation() { return generation; }
    synchronized boolean current(int token) { return active && generation == token; }
    /** Generation zero is the established pre-start/legacy callback fallback. */
    synchronized boolean accepts(int token) { return generation == token && (active || generation == 0); }
    synchronized long newRestart() { return ++restartEpoch; }
    synchronized void cancelRestart() { restartEpoch++; }
    synchronized boolean restartCurrent(int token, long epoch) { return accepts(token) && restartEpoch == epoch; }
    synchronized boolean ignoreDisconnect(int component) {
        return component == 2 || (wireless() && (component == 4 || component == 5));
    }
}
