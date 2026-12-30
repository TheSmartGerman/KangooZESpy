package pt.alexmol.fluencezespy;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Map;
import java.util.SortedMap;

/**
 * When eco mode, kick down, lights, cruise control, speed limiter and the lamp for a low battery were on in a recorded
 * drive, and when the battery could give less power than usual, as four lines over its time. A time in which a value
 * was not read, for example in the high speed mode, has no section.
 *
 * Uses no Android classes, so that it also runs in the unit tests.
 */
final class DriveTimeline {

    static final int LINES = 4;

    enum State {
        OFF, ECO, KICK_DOWN, LOW_BEAM, HIGH_BEAM, CRUISE_CONTROL, SPEED_LIMITER, BATTERY_LAMP, REDUCED_POWER
    }

    //0.01 kW. Below it the battery cannot give the power of the motor, a choice of the app. It is usually 87.5 kW.
    private static final int REDUCED_POWER = 4400;
    //a higher value is not plausible
    private static final int HIGHEST_POWER = 10000;
    //the lamp may flash, and is often read only every ten seconds
    private static final long LAMP_HOLD = 60000;

    static final class Section {
        final int line;
        final State state;
        final long start;       //ms
        long end;

        private Section(int line, State state, long start, long end) {
            this.line = line;
            this.state = state;
            this.start = start;
            this.end = end;
        }
    }

    //null if the answer does not have the value
    private interface Decoder {
        State state(long time, String frames);
    }

    final long duration;        //ms
    //in the order in which they are drawn, a later one can cover an earlier one
    final List<Section> sections;

    /**
     * @param answers position in ms and frames by request header and request, as in RecordedDrive
     */
    DriveTimeline(Map<String, ? extends SortedMap<Long, String>> answers, long duration) {
        this.duration = duration;
        List<Section> all = new ArrayList<>();
        //usually every second, longer while everything is read once a minute
        add(all, 0, answers.get("7E4223452"), 1000, 15000, (time, frames) -> choose(value(frames, "223452", 4, 4, 7, 1), 1, State.ECO));
        //over the eco mode, which stays on during a kick down
        for (Section section : sections(0, answers.get("7E4222C2C"), 1000, 5000,
                (time, frames) -> choose(value(frames, "222C2C", 4, 4, 7, 1), 1, State.KICK_DOWN))) {
            if (section.state != State.OFF) all.add(section);
        }
        //every ten seconds, and only if the traffic is logged
        add(all, 1, answers.get("7432110"), 10000, 30000, (time, frames) -> {
            int beams = value(frames, "2110", 19, 7, 6, 2);
            return beams < 0 ? null : (beams & 1) == 1 ? State.HIGH_BEAM : beams == 2 ? State.LOW_BEAM : State.OFF;
        });
        //standby is not shown
        add(all, 2, answers.get("7E422204C"), 1000, 15000, (time, frames) -> {
            int cruise = value(frames, "22204C", 4, 4, 5, 3);
            return cruise == 1 ? State.SPEED_LIMITER : choose(cruise, 4, State.CRUISE_CONTROL);
        });
        //as long as the lamp flashes it counts as on
        long[] litAt = {-1};
        add(all, 3, answers.get("7432110"), 10000, 30000, (time, frames) -> {
            int lamp = value(frames, "2110", 19, 4, 2, 1);
            if (lamp < 0) return null;
            if (lamp == 1) litAt[0] = time;
            return litAt[0] >= 0 && time - litAt[0] <= LAMP_HOLD ? State.BATTERY_LAMP : State.OFF;
        });
        //over the lamp, which is usually on at the same time
        for (Section section : sections(3, answers.get("79B2101"), 3000, 15000, (time, frames) -> {
            int power = value(frames, "2101", 28, 27, 0, 16);
            return power < 0 || power > HIGHEST_POWER ? null : power < REDUCED_POWER ? State.REDUCED_POWER : State.OFF;
        })) {
            if (section.state != State.OFF) all.add(section);
        }
        sections = Collections.unmodifiableList(all);
    }

    private static State choose(int value, int on, State state) {
        return value < 0 ? null : value == on ? state : State.OFF;
    }

    //-1 if the car refused the request
    private static int value(String frames, String request, int minLength, int firstByte, int bitOffset, int bitCount) {
        UdsResponse response = UdsResponse.parse(frames.replace("\r", ""), request, minLength);
        return response == null ? -1 : (int) response.unsigned(firstByte, bitOffset, bitCount);
    }

    private void add(List<Section> all, int line, SortedMap<Long, String> answers, long period, long longest, Decoder decoder) {
        all.addAll(sections(line, answers, period, longest, decoder));
    }

    /**
     * An answer counts until the next one.
     *
     * @param period  how long it counts if there is no next one, or only a much later one
     * @param longest the time to the next answer that is still accepted
     */
    private List<Section> sections(int line, SortedMap<Long, String> answers, long period, long longest, Decoder decoder) {
        List<Section> result = new ArrayList<>();
        if (answers == null) return result;
        Section last = null;
        long before = 0;        //time of the last answer
        for (Map.Entry<Long, String> answer : answers.entrySet()) {
            long time = answer.getKey();
            State state = decoder.state(time, answer.getValue());
            if (state == null) continue;
            boolean connected = last != null && time - before <= longest;
            if (connected) last.end = time;
            if (!connected || last.state != state) {
                last = new Section(line, state, time, time);
                result.add(last);
            }
            last.end = Math.min(duration, time + period);
            before = time;
        }
        return result;
    }
}
