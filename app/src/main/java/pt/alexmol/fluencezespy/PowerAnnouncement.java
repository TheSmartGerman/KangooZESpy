package pt.alexmol.fluencezespy;

/**
 * Decides when to announce the power that the battery can give, without Android classes: with each clear change, while
 * the lamp for a low traction battery is on and the car moves. The step and the times are a choice of the app.
 */
final class PowerAnnouncement {

    private static final int STEP = 500;                //0.01 kW
    private static final int MEASUREMENTS = 2;
    private static final long PAUSE = 10000;            //ms between two announcements
    private static final long LAMP_HOLD = 60000;        //ms, the bit of the lamp changes all the time while it flashes

    private int highest = KangooValues.UNKNOWN;         //of this drive, 0.01 kW
    private int reference = KangooValues.UNKNOWN;       //announced last, or the highest one
    private int count = 0;                              //measurements in a row, negative if the power is lower
    private boolean everLit = false;
    private long litAt = 0;
    private boolean everAnnounced = false;
    private long announcedAt = 0;

    //the drive has ended
    void reset() {
        highest = KangooValues.UNKNOWN;
        reference = KangooValues.UNKNOWN;
        count = 0;
        everLit = false;
        everAnnounced = false;
    }

    void onLamp(boolean isOn, long millis) {
        if (!isOn) return;
        everLit = true;
        litAt = millis;
    }

    //A measurement of the output possible power in 0.01 kW. Returns -1 to announce it as reduced, 1 as increased, or 0.
    int update(int power, boolean moving, long millis) {
        if (!KangooValues.isPossiblePower(power)) return 0;
        if (highest == KangooValues.UNKNOWN || power > highest) highest = power;

        if (!everLit || millis - litAt > LAMP_HOLD) {
            reference = KangooValues.UNKNOWN;
            count = 0;
            return 0;
        }
        if (reference == KangooValues.UNKNOWN) reference = highest;

        int change = power - reference;
        if (!moving || Math.abs(change) < STEP) {
            count = 0;
            return 0;
        }
        int direction = change < 0 ? -1 : 1;
        count = count * direction > 0 ? count + direction : direction;
        if (Math.abs(count) < MEASUREMENTS || everAnnounced && millis - announcedAt < PAUSE) return 0;

        reference = power;
        count = 0;
        everAnnounced = true;
        announcedAt = millis;
        return direction;
    }

    //what the voice says. Values of the simulation and of a replay start with "Test".
    static String speech(int power, int direction, boolean german, boolean test) {
        long kilowatts = Math.round(power / 100.0);
        String text = german
                ? "Batterieleistung " + (direction < 0 ? "reduziert" : "erh\u00f6ht") + ": " + kilowatts + " Kilowatt."
                : "Battery power " + (direction < 0 ? "reduced" : "increased") + ": " + kilowatts
                        + (kilowatts == 1 ? " kilowatt." : " kilowatts.");
        return test ? "Test. " + text : text;
    }
}
