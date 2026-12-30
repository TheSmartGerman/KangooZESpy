package pt.alexmol.fluencezespy;

import android.graphics.Color;
import android.graphics.ColorMatrixColorFilter;
import android.view.View;
import android.widget.ImageView;

import java.time.LocalDate;

/**
 * The two round symbols at the edge of the moon in the dial: a wrench if the service that the user has
 * entered is overdue or the car reports it as due, and a turtle while the lamp for a low battery is on.
 */
final class DialSymbols {

    private static final int FLASHING_COLOUR = 0xFFE03C00;

    private final ImageView service;
    private final ImageView turtle;
    private final ServiceDates dates;
    private final boolean night;
    //0 = none, to set a picture only if it changes
    private int shownPicture = 0;
    private int shownLamp = LampWatch.OFF;

    DialSymbols(ImageView service, ImageView turtle, ServiceDates dates, boolean night) {
        this.service = service;
        this.turtle = turtle;
        this.dates = dates;
        this.night = night;
        service.setColorFilter(colours(steadyColour(), symbolColour()));
        service.setVisibility(View.INVISIBLE);
        turtle.setVisibility(View.INVISIBLE);
    }

    void show(KangooValues car) {
        showService(dates.isServiceDateOver(LocalDate.now()) || car.isServiceDueByDate(),
                dates.isServiceDistanceOver(car.odometer()) || car.isServiceDueByDistance());
        showLamp(car.lowBatteryLamp());
    }

    private void showService(boolean date, boolean distance) {
        int picture = date && distance ? R.drawable.dial_service_both : date ? R.drawable.dial_service_time
                : distance ? R.drawable.dial_service_distance : 0;
        if (picture == shownPicture) return;
        shownPicture = picture;
        service.setVisibility(picture == 0 ? View.INVISIBLE : View.VISIBLE);
        if (picture == 0) return;
        service.setImageResource(picture);
        service.setContentDescription(service.getResources().getString(date && distance ? R.string.dial_service_both
                : date ? R.string.dial_service_time : R.string.dial_service_distance));
    }

    private void showLamp(int lamp) {
        if (lamp == shownLamp) return;
        shownLamp = lamp;
        turtle.setVisibility(lamp == LampWatch.OFF ? View.INVISIBLE : View.VISIBLE);
        boolean flashing = lamp == LampWatch.FLASHING;
        turtle.setColorFilter(flashing ? colours(FLASHING_COLOUR, Color.WHITE) : colours(steadyColour(), symbolColour()));
        turtle.setContentDescription(turtle.getResources().getString(
                flashing ? R.string.dial_turtle_flashing : R.string.dial_turtle));
    }

    private int steadyColour() {
        return night ? Color.WHITE : Color.BLACK;
    }

    private int symbolColour() {
        return night ? Color.BLACK : Color.WHITE;
    }

    //the pictures are white on black: black becomes the first colour, white the second one
    private static ColorMatrixColorFilter colours(int black, int white) {
        return new ColorMatrixColorFilter(new float[]{
                (Color.red(white) - Color.red(black)) / 255f, 0f, 0f, 0f, Color.red(black),
                0f, (Color.green(white) - Color.green(black)) / 255f, 0f, 0f, Color.green(black),
                0f, 0f, (Color.blue(white) - Color.blue(black)) / 255f, 0f, Color.blue(black),
                0f, 0f, 0f, 1f, 0f});
    }
}
