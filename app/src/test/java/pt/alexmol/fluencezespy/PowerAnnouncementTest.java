package pt.alexmol.fluencezespy;

import org.junit.Test;

import static org.junit.Assert.assertEquals;

public class PowerAnnouncementTest {

    private final PowerAnnouncement power = new PowerAnnouncement();
    private long time = 1000000;

    //one measurement every six seconds, in kW
    private int drive(double kilowatts) {
        time += 6000;
        return power.update((int) Math.round(kilowatts * 100.0), true, time);
    }

    private void lamp(boolean isOn) {
        power.onLamp(isOn, time);
    }

    @Test
    public void saysNothingWithoutTheLamp() {
        drive(87.5);
        for (int i = 0; i < 5; i++) assertEquals(0, drive(50));
        lamp(false);
        for (int i = 0; i < 5; i++) assertEquals(0, drive(30));
    }

    @Test
    public void announcesEachClearChange() {
        drive(87.5);
        lamp(true);
        assertEquals(0, drive(82.51));
        assertEquals(0, drive(82.51));
        assertEquals(0, drive(82.5));
        assertEquals(-1, drive(82.5));
        assertEquals(0, drive(78));
        assertEquals(0, drive(77.5));
        assertEquals(-1, drive(77));
        //up again
        assertEquals(0, drive(82));
        assertEquals(1, drive(83));
        assertEquals(0, drive(83));
    }

    @Test
    public void needsTwoMeasurementsInTheSameDirection() {
        drive(60);
        lamp(true);
        assertEquals(0, drive(50));
        assertEquals(0, drive(60));
        assertEquals(0, drive(50));
        assertEquals(-1, drive(50));
        assertEquals(0, drive(40));
        assertEquals(0, drive(60));
        assertEquals(0, drive(40));
        assertEquals(-1, drive(40));
    }

    @Test
    public void comparesWithTheHighestValueOfTheDriveAtFirst() {
        drive(87.5);
        drive(70);
        lamp(true);
        assertEquals(0, drive(70));
        assertEquals(-1, drive(70));
    }

    @Test
    public void waitsTenSecondsAndThenTakesTheLatestValue() {
        power.onLamp(true, 0);
        power.update(8000, true, 0);
        power.update(7000, true, 1000);
        assertEquals(-1, power.update(7000, true, 2000));
        for (int second = 3; second < 12; second++) assertEquals(0, power.update(6000, true, second * 1000L));
        assertEquals(-1, power.update(4000, true, 12000));
        for (int second = 13; second < 30; second++) assertEquals(0, power.update(4000, true, second * 1000L));
    }

    @Test
    public void aFlashingLampCountsAsOnForAMinute() {
        power.onLamp(true, 0);
        power.update(8000, true, 0);
        power.onLamp(false, 10000);
        power.update(7000, true, 59000);
        assertEquals(-1, power.update(7000, true, 60000));
        for (int second = 61; second < 90; second++) assertEquals(0, power.update(5000, true, second * 1000L));
    }

    @Test
    public void onlySpeaksWhileTheCarMoves() {
        drive(80);
        lamp(true);
        for (int i = 0; i < 5; i++) assertEquals(0, power.update(5000, false, time += 1000));
        assertEquals(0, drive(50));
        assertEquals(-1, drive(50));
    }

    @Test
    public void ignoresValuesThatAreNotPlausible() {
        drive(80);
        lamp(true);
        for (int value : new int[]{KangooValues.UNKNOWN, -1, 10001, 65535}) {
            for (int i = 0; i < 3; i++) assertEquals(0, power.update(value, true, time += 1000));
        }
        assertEquals(0, drive(80));
    }

    @Test
    public void startsAgainWithTheNextDrive() {
        drive(80);
        lamp(true);
        power.reset();
        for (int i = 0; i < 3; i++) assertEquals(0, drive(50));
        lamp(true);
        for (int i = 0; i < 3; i++) assertEquals(0, drive(50));
        drive(40);
        assertEquals(-1, drive(40));
    }

    @Test
    public void speaksGermanAndEnglish() {
        assertEquals("Batterieleistung reduziert: 55 Kilowatt.", PowerAnnouncement.speech(5480, -1, true, false));
        assertEquals("Test. Batterieleistung erh\u00f6ht: 60 Kilowatt.", PowerAnnouncement.speech(5996, 1, true, true));
        assertEquals("Battery power reduced: 1 kilowatt.", PowerAnnouncement.speech(100, -1, false, false));
        assertEquals("Test. Battery power increased: 60 kilowatts.", PowerAnnouncement.speech(5996, 1, false, true));
    }
}
