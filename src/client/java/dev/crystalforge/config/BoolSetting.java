package dev.crystalforge.config;

import com.google.gson.JsonElement;
import com.google.gson.JsonPrimitive;

public final class BoolSetting extends Setting {
    private final boolean def;
    private boolean value;

    public BoolSetting(String key, String name, String description, boolean def) {
        super(key, name, description);
        this.def = def;
        this.value = def;
    }

    public boolean get() {
        return value;
    }

    public void set(boolean v) {
        if (value != v) {
            value = v;
            changed();
        }
    }

    public void toggle() {
        set(!value);
    }

    @Override
    public JsonElement toJson() {
        return new JsonPrimitive(value);
    }

    @Override
    public void fromJson(JsonElement e) {
        if (e.isJsonPrimitive() && e.getAsJsonPrimitive().isBoolean()) {
            value = e.getAsBoolean();
        }
    }

    @Override
    public void reset() {
        set(def);
    }
}
