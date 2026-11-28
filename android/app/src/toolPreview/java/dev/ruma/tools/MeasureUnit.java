package dev.ruma.tools;

import java.text.NumberFormat;

enum MeasureUnit {
    MM("mm", "Millimeters", .001),
    CM("cm", "Centimeters", .01),
    M("m", "Meters", 1),
    IN("in", "Inches", .0254),
    FT("ft", "Feet", .3048),
    YD("yd", "Yards", .9144);
    final String symbol, label;
    final double metres;

    MeasureUnit(String symbol, String label, double metres) {
        this.symbol = symbol;
        this.label = label;
        this.metres = metres;
    }

    static MeasureUnit from(String symbol) {
        for (MeasureUnit unit : values()) if (unit.symbol.equals(symbol)) return unit;
        return CM;
    }

    String format(double value, boolean area) {
        double n = area ? value / (metres * metres) : value / metres;
        NumberFormat format = NumberFormat.getNumberInstance();
        format.setMaximumFractionDigits(n != 0 && Math.abs(n) < .01 ? 6 : 2);
        return format.format(n) + " " + symbol + (area ? "²" : "");
    }
}
