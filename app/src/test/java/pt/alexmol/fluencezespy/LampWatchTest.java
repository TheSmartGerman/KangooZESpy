package pt.alexmol.fluencezespy;

import org.junit.Test;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertTrue;

public class LampWatchTest {

    private final LampWatch lamp = new LampWatch(0L);

    //one character per second, 1 = lit. Returns the states, one digit each
    private String states(int firstSecond, String lit) {
        StringBuilder states = new StringBuilder();
        for (int i = 0; i < lit.length(); i++) {
            states.append(lamp.update(lit.charAt(i) == '1', (firstSecond + i) * 1000L, false));
        }
        return states.toString();
    }

    @Test
    public void steadyLampIsOn() {
        assertEquals("001111", states(1, "001111"));
        assertEquals("00", states(7, "00"));
    }

    @Test
    public void flashesAfterThreeChanges() {
        assertEquals("0102222", states(1, "0101010"));
    }

    //the test of the lamps with the key
    @Test
    public void onceOnAndOffIsNotFlashing() {
        assertEquals("01110000", states(1, "01110000"));
    }

    //read every ten seconds, the changes say nothing about flashing
    @Test
    public void rareChangesAreNotFlashing() {
        for (int i = 1; i <= 8; i++) assertEquals(i % 2, lamp.update(i % 2 == 1, i * 10000L, false));
    }

    //in the high speed mode, a flashing lamp is dark at some of the times
    @Test
    public void isHeldForAMinuteIfItIsReadRarely() {
        assertEquals(LampWatch.OFF, lamp.update(false, 10000L, true));
        assertEquals(LampWatch.ON, lamp.update(true, 20000L, true));
        assertEquals(LampWatch.HELD, lamp.update(false, 30000L, true));
        assertEquals(LampWatch.ON, lamp.update(true, 40000L, true));
        assertEquals(LampWatch.HELD, lamp.update(false, 50000L, true));
        assertEquals(LampWatch.HELD, lamp.update(false, 100000L, true));
        assertEquals(LampWatch.OFF, lamp.update(false, 100001L, true));
        assertEquals(LampWatch.OFF, lamp.update(false, 110000L, true));
    }

    @Test
    public void changingTheModeKeepsTheLamp() {
        //flashes, then the high speed mode
        assertEquals("0102", states(1, "0101"));
        assertEquals(LampWatch.HELD, lamp.update(false, 15000L, true));
        //back again, now it is read often enough
        assertEquals(LampWatch.OFF, lamp.update(false, 16000L, false));
        //it was already off before the high speed mode, although it was lit less than a minute ago
        assertEquals(LampWatch.OFF, lamp.update(false, 26000L, true));
    }

    @Test
    public void flashingEndsTenSecondsAfterTheLastChange() {
        assertEquals("0102", states(1, "0101"));
        assertEquals("22222222221", states(5, "11111111111"));
    }

    @Test
    public void isWatchedWhileItWasLitShortlyBefore() {
        assertFalse(lamp.isWatched(1000L));
        states(1, "10");
        assertTrue(lamp.isWatched(16000L));
        assertFalse(lamp.isWatched(16001L));
    }

    @Test
    public void isOutdatedWithoutAnAnswer() {
        assertFalse(lamp.isOutdated(30000L));
        assertTrue(lamp.isOutdated(30001L));
        states(20, "1");
        assertFalse(lamp.isOutdated(50000L));
    }
}
