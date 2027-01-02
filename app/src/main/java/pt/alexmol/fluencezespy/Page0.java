package pt.alexmol.fluencezespy;

/**
 * Created by alexandre.moleiro on 15-10-2015.
 */

import android.content.Intent;
import android.graphics.Color;
import android.graphics.RectF;
import android.graphics.drawable.ShapeDrawable;
import android.graphics.drawable.shapes.OvalShape;
import android.graphics.drawable.shapes.RoundRectShape;
import android.os.Bundle;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.ImageView;
import android.widget.ProgressBar;
import android.widget.TextView;

import pt.alexmol.fluencezespy.KangooSignals.Index;

/**
 * The page "Battery"
 */
public class Page0 extends PageFragment {

    //smaller power is shown as none, kW
    private static final double MIN_POWER = 0.05;

    private static final int NOT_MEASURED = -12345;

    //middle of the flat lid in the picture of the battery, as a part of its width and height
    private static final float LID_X = 0.53f;
    private static final float LID_Y = 0.245f;

    //width of the area with the arrow for the power
    private int arrowAreaWidth = NOT_MEASURED;

    //NaN as long as nothing was drawn
    private double drawnTemperature = Double.NaN;

    public Page0(){

    }

    @Override
    public View onCreateView(LayoutInflater inflater, ViewGroup container,
                             Bundle savedInstanceState) {

        View v = inflate(inflater, R.layout.section0, R.layout.section0_land,
                R.layout.section0_noite, R.layout.section0_land_noite);

        //they are close together at the symbol of the health
        int[] texts = {R.id.batkm_0, R.id.totalkwh_0, R.id.health_0, R.id.ah_0};
        for (int id : texts) limitTextSize(v.findViewById(id));

        //two groups stand side by side in the table, larger texts push the values out of the screen
        ViewGroup table = v.findViewById(R.id.battery_grid_0);
        for (int i = 0; i < table.getChildCount(); i++) {
            View cell = table.getChildAt(i);
            if (cell instanceof TextView) limitTextSize((TextView) cell);
        }

        //opens the cell voltages
        v.findViewById(R.id.buttonbatterycell).setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View va) {
                startActivity(new Intent(getActivity(), BatteryVoltages.class));
            }
        });
        placeTapInfo((ImageView) v.findViewById(R.id.buttonbatterycell), v.findViewById(R.id.tapinfo_0));

        return v;
    }

    //Moves the badge from the middle of the button to the lid of the battery. The size of the picture in the button
    //depends on the screen.
    private static void placeTapInfo(final ImageView button, final View badge) {
        button.addOnLayoutChangeListener(new View.OnLayoutChangeListener() {
            @Override
            public void onLayoutChange(View view, int left, int top, int right, int bottom,
                                       int oldLeft, int oldTop, int oldRight, int oldBottom) {
                float[] lid = {LID_X * button.getDrawable().getIntrinsicWidth(),
                        LID_Y * button.getDrawable().getIntrinsicHeight()};
                button.getImageMatrix().mapPoints(lid);
                badge.setTranslationX(button.getPaddingLeft() + lid[0] - button.getWidth() / 2f);
                badge.setTranslationY(button.getPaddingTop() + lid[1] - button.getHeight() / 2f);
            }
        });
    }

    @Override
    public void onResume() {
        super.onResume();
        drawnTemperature = Double.NaN;
        actpag0(MainActivity.valoresmemorizados);

        //the layout has no size before
        arrowAreaWidth = NOT_MEASURED;
    }


    //shows the values, see KangooSignals.Index
    public void actpag0(int[] values) {

        if (getView() == null) return;
        KangooValues car = new KangooValues(values);

        //state of charge
        setText(R.id.soc_0, KangooValues.text(car.soc(), 2, "%"));
        ProgressBar bar = view(R.id.pb_soc_0);
        bar.setProgress((int) Math.min(100.0, car.soc()));
        setText(R.id.dashsoc_0, "Dashboard SoC: " + KangooValues.text(car.dashboardSoc(), 0, "%"));
        setText(R.id.kwhleft_0, KangooValues.text(car.availableEnergy(), 1, "kWh"));

        double fullEnergy = car.estimatedFullEnergy();
        setText(R.id.totalkwh_0, (KangooValues.isKnown(fullEnergy) && car.isEstimatedFromCapacity() ? "\u2248" : "")
                + KangooValues.text(fullEnergy, 1, "kWh"));

        //state of health
        setText(R.id.health_0, KangooValues.text(car.stateOfHealth(), 1, "%"));
        setLevel(R.id.health_0, car.stateOfHealth() < 72.0, car.stateOfHealth() < 70.0);
        setText(R.id.ah_0, KangooValues.text(car.capacity(), 3, "Ah"));
        setText(R.id.batkm_0, KangooValues.distanceText(car.batteryMileage(), 0, MainActivity.MilesModeMain));

        showCells(car);
        showPower(car);
        showTemperatures(car);
        showList(car);
    }

    private void showCells(KangooValues car) {
        setText(R.id.packvoltage_0, KangooValues.text(car.packVoltage(), 2, "V"));
        setText(R.id.cellmax_0, KangooValues.text(car.highestCell(), 3, ""));
        setText(R.id.cellmed_0, KangooValues.text(car.meanCell(), 3, ""));
        setText(R.id.cellmin_0, KangooValues.text(car.lowestCell(), 3, ""));
        setText(R.id.dif_0, "Dif:" + KangooValues.text(car.cellDifference(), 0, "mV"));
        setLevel(R.id.cellmin_0, false, CellAlarm.isActive(CellWarning.Kind.LOW_CELL));
        setLevel(R.id.dif_0, false, CellAlarm.isActive(CellWarning.Kind.DIFFERENCE));

        //only useful if the highest cell is below 3.71 V
        setText(R.id.jv_0, "JV:" + KangooValues.text(car.judgementVoltage(), 3, ""));
        setVisible(R.id.jv_0, KangooValues.isKnown(car.judgementVoltage()) && car.highestCell() < 3.71);
    }

    //charging cable, current and power of the battery
    private void showPower(KangooValues car) {

        setVisible(R.id.plug_0, car.isCharging());
        setText(R.id.evsepilot_0, KangooValues.text(car.evseCurrent(), 0, "A"));
        setVisible(R.id.evsepilot_0, KangooValues.isKnown(car.evseCurrent()));

        setText(R.id.maxchargingpower_0, "Max:" + KangooValues.text(car.maxChargePower(), 1, ""));
        setVisible(R.id.maxchargingpower_0, car.isCharging() && car.maxChargePower() > 0.0);

        double power = car.batteryPower();
        boolean visible = car.isActive() && Math.abs(power) >= MIN_POWER;
        setText(R.id.batcurrent_0, KangooValues.text(Math.abs(car.batteryCurrent()), 2, "A"));
        setText(R.id.kwbat_0, KangooValues.text(Math.abs(power), 1, "kW"));
        setVisible(R.id.batcurrent_0, visible);
        setVisible(R.id.kwbat_0, visible);
        setVisible(R.id.seta_0, visible);
        if (!visible) return;

        //0 as long as the page has no size yet, measured again with the next value
        if (arrowAreaWidth <= 0) {
            View area = view(R.id.esqbateria);
            area.requestLayout();
            arrowAreaWidth = area.getWidth();
        }

        //the arrow points into the battery while charging, its length depends on the power
        double length = 0.3;
        if (power < -5.0) length += (-power - 5.0) / 50.0;
        if (power > 5.0) length += (power - 5.0) / 125.0;
        ImageView arrow = view(R.id.seta_0);
        arrow.getLayoutParams().width = (int) (length * arrowAreaWidth);
        arrow.setScaleX(power < 0.0 ? 1.0f : -1.0f);
    }

    private void showTemperatures(KangooValues car) {

        double temperature = car.batteryTemperature();
        setText(R.id.battempmin_0, KangooValues.text(temperature, 1, "C"));

        //bulb and column of the thermometer
        boolean known = KangooValues.isKnown(temperature);
        setVisible(R.id.contembola, known);
        setVisible(R.id.contemrisco, known);
        if (!known || temperature == drawnTemperature) return;
        drawnTemperature = temperature;

        int color = Color.BLUE;
        if (temperature >= 15.0) color = Color.GREEN;
        if (temperature >= 26.0) color = getResources().getColor(R.color.amarelo);
        if (temperature >= KangooValues.BATTERY_WARM) color = Color.rgb(255, 128, 0);
        if (temperature >= KangooValues.BATTERY_HOT) color = Color.RED;

        ShapeDrawable bulb = new ShapeDrawable(new OvalShape());
        bulb.setIntrinsicHeight(18);
        bulb.setIntrinsicWidth(18);
        bulb.getPaint().setColor(color);
        view(R.id.contembola).setBackgroundDrawable(bulb);

        ShapeDrawable column = new ShapeDrawable(new RoundRectShape(new float[8], new RectF(), new float[8]));
        column.setIntrinsicHeight(52);
        column.setIntrinsicWidth(6);
        column.getPaint().setColor(color);
        View columnView = view(R.id.contemrisco);
        columnView.setBackgroundDrawable(column);
        //the full height is 40 degC
        columnView.getLayoutParams().height = (int) (Math.max(0.0, Math.min(1.0, temperature / 40.0)) * 52.0);
        columnView.requestLayout();
    }

    //the scrolled text
    private void showList(KangooValues car) {

        setText(R.id.battemp_0, "T1: " + KangooValues.text(car.batterySensor(Index.BATTERY_TEMPERATURE_1), 0, "")
                + ", T2: " + KangooValues.text(car.batterySensor(Index.BATTERY_TEMPERATURE_2), 0, "")
                + ", T3: " + KangooValues.text(car.batterySensor(Index.BATTERY_TEMPERATURE_3), 0, "")
                + ", T4: " + KangooValues.text(car.batterySensor(Index.BATTERY_TEMPERATURE_4), 0, "")
                + ", Min: " + KangooValues.text(car.batterySensor(Index.MIN_BATTERY_TEMPERATURE), 0, ""));
        setText(R.id.maxinputpower_0, "Max Input Power: " + KangooValues.text(car.inputPossiblePower(), 1, "kW"));
        setText(R.id.maxoutputpower_0, "Max Output Power: " + KangooValues.text(car.outputPossiblePower(), 1, "kW"));

        String average = KangooValues.consumptionText(car.lifetimeConsumption(), MainActivity.tipounidades, 1);
        if (KangooValues.isKnown(car.lifetimeConsumption())) {
            average += getResources().getStringArray(R.array.units_array)[MainActivity.tipounidades];
        }
        //one view per value, the labels are in the layout, see battery_grid_0
        setText(R.id.batlife_0, car.count(Index.LIFETIME_ENERGY, "kWh"));
        setText(R.id.batavg_0, average);
        setText(R.id.batir_0, car.count(Index.INTERNAL_RESISTANCE, "m\u2126"));
        setText(R.id.batahdeg_0, KangooValues.text(car.percent(Index.DEGRADATION_CAPACITY), 2, "%"));
        setText(R.id.batirdeg_0, KangooValues.text(car.percent(Index.DEGRADATION_RESISTANCE), 2, "%"));
        setText(R.id.batins_0, KangooValues.text(car.insulationResistance(), 2, "M\u2126"));
        setText(R.id.chgslow_0, car.count(Index.NORMAL_CHARGES));
        setText(R.id.chgquick_0, car.count(Index.QUICK_CHARGES));
        setText(R.id.chgfull_0, car.count(Index.FULL_CHARGES));
        setText(R.id.chgpart_0, car.count(Index.PARTIAL_CHARGES));

        int level = car.insulationFailureLevel();
        String alarms = "";
        if (level == 1 || level == 2) alarms = "Insulation Failure Level: " + level;
        if (car.isBatteryFailure()) alarms += (alarms.isEmpty() ? "" : "\n") + "Battery Fail Alarm";
        setText(R.id.hvbatfail_0, alarms);
        view(R.id.hvbatfail_0).setVisibility(alarms.isEmpty() ? View.GONE : View.VISIBLE);

        setText(R.id.quickdrops_0, "Battery Swaps: " + car.quickDrops());

        setText(R.id.lbc_0, "LBC: "
                + car.characters(Index.LBC_PART_NUMBER, 4) + car.characters(Index.LBC_PART_NUMBER_END, 1) + " "
                + car.count(Index.LBC_DIAGNOSTIC_VERSION) + " "
                + car.characters(Index.LBC_SUPPLIER, 3) + " "
                + car.characters(Index.LBC_HARDWARE, 2) + car.characters(Index.LBC_HARDWARE_END, 3) + "\n"
                + "SW: " + car.count(Index.LBC_SOFTWARE) + " Ed: " + car.count(Index.LBC_EDITION)
                + " Cal: " + car.count(Index.LBC_CALIBRATION));

        setText(R.id.capacitymeter_0, "Capacity Meter: " + KangooValues.text(car.percent(Index.DEGRADATION_METER), 2, "%"));
        setText(R.id.kcapl_0, "KCAPL: " + KangooValues.text(car.percent(Index.KCAPL_TO_BE_UPDATED), 2, "%"));
    }
}
