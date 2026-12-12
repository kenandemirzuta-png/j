package dev.crystalforge.config;

import com.google.gson.JsonElement;
import com.google.gson.JsonPrimitive;

public final class ModeSetting extends Setting {
    public final String[] modes;
    private final int def;
    private int index;

    public ModeSetting(String key, String name, String description, String def, String... modes) {
        super(key, name, description);
        this.modes = modes;
        int d = 0;
        for (int i = 0; i < modes.length; i++) {
            if (modes[i].equals(def)) {
                d = i;
            }
        }
        this.def = d;
        this.index = d;
    }

    public String get() {
        return modes[index];
    }

    public boolean is(String mode) {
        return modes[index].equals(mode);
    }

    public void set(String mode) {
        for (int i = 0; i < modes.length; i++) {
            if (modes[i].equals(mode) && i != index) {
                index = i;
                changed();
                return;
            }
        }
    }

    public void cycle(int dir) {
        index = Math.floorMod(index + dir, modes.length);
        changed();
    }

    @Override
    public JsonElement toJson() {
        return new JsonPrimitive(get());
    }

    @Override
    public void fromJson(JsonElement e) {
        if (e.isJsonPrimitive() && e.getAsJsonPrimitive().isString()) {
            String s = e.getAsString();
            for (int i = 0; i < modes.length; i++) {
                if (modes[i].equals(s)) {
                    index = i;
                }
            }
        }
    }

    @Override
    public void reset() {
        if (index != def) {
            index = def;
            changed();
        }
    }
}
