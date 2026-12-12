package dev.crystalforge.config;

import com.google.gson.JsonElement;
import com.google.gson.JsonPrimitive;

public final class NumberSetting extends Setting {
    public final double min;
    public final double max;
    public final double step;
    public final String suffix;
    private final double def;
    private double value;

    public NumberSetting(String key, String name, String description,
                         double def, double min, double max, double step, String suffix) {
        super(key, name, description);
        this.def = def;
        this.min = min;
        this.max = max;
        this.step = step;
        this.suffix = suffix;
        this.value = normalize(def);
    }

    private double normalize(double v) {
        double snapped = Math.round((v - min) / step) * step + min;
        snapped = Math.max(min, Math.min(max, snapped));
        return Math.round(snapped * 10000.0) / 10000.0;
    }

    public double get() {
        return value;
    }

    public int getInt() {
        return (int) Math.round(value);
    }

    public float getFloat() {
        return (float) value;
    }

    public void set(double v) {
        double n = normalize(v);
        if (n != value) {
            value = n;
            changed();
        }
    }

    public double getDefault() {
        return def;
    }

    @Override
    public JsonElement toJson() {
        return new JsonPrimitive(value);
    }

    @Override
    public void fromJson(JsonElement e) {
        if (e.isJsonPrimitive() && e.getAsJsonPrimitive().isNumber()) {
            value = normalize(e.getAsDouble());
        }
    }

    @Override
    public void reset() {
        set(def);
    }
}
