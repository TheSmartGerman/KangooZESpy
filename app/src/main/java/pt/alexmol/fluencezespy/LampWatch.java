package pt.alexmol.fluencezespy;

/**
 * Tells whether a lamp of the instrument cluster is on or flashes. The cluster only says whether it is lit at the
 * moment, so it flashes if that changes often.
 *
 * Uses no Android classes, so that it can be tested on the JVM.
 */
final class LampWatch {

    static final int OFF = 0;
    static final int ON = 1;
    static final int FLASHING = 2;

    //One or two changes are not enough: with the key the cluster may light all of its lamps for a short time.
    private static final int CHANGES = 3;
    private static final long FLASHING_MILLIS = 10000L;
    //how long it is read more often after it was lit
    private static final long WATCH_MILLIS = 15000L;
    private static final long OUTDATED_MILLIS = 30000L;

    //ms of the last changes, the newest first
    private final long[] changes = new long[CHANGES];
    private int changeCount = 0;
    private boolean known = false;
    private boolean lit = false;
    private boolean wasLit = false;
    private long litAt;
    private long readAt;
    private boolean flashing = false;
    private long flashingAt;

    LampWatch(long now) {
        readAt = now;
    }

    //returns the state. The time is in ms, from any start
    int update(boolean isLit, long now) {
        if (known && isLit != lit) {
            System.arraycopy(changes, 0, changes, 1, CHANGES - 1);
            changes[0] = now;
            if (changeCount < CHANGES) changeCount++;
            if (changeCount == CHANGES && now - changes[CHANGES - 1] <= FLASHING_MILLIS) {
                flashing = true;
                flashingAt = now;
            }
        }
        if (flashing && now - flashingAt > FLASHING_MILLIS) flashing = false;
        known = true;
        lit = isLit;
        readAt = now;
        if (isLit) {
            wasLit = true;
            litAt = now;
        }
        return flashing ? FLASHING : isLit ? ON : OFF;
    }

    //whether it has to be read often, to see it flash
    boolean isWatched(long now) {
        return wasLit && now - litAt <= WATCH_MILLIS;
    }

    //there was no answer for a long time, so the state is no longer known
    boolean isOutdated(long now) {
        return now - readAt > OUTDATED_MILLIS;
    }
}
