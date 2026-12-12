package dev.crystalforge.config;

import com.google.gson.JsonElement;

import java.util.function.BooleanSupplier;

/** Basisklasse aller Einstellungen. Aenderungen wirken sofort (live) und werden automatisch gespeichert. */
public abstract class Setting {
    public final String key;
    public final String name;
    public final String description;
    private BooleanSupplier active = () -> true;

    protected Setting(String key, String name, String description) {
        this.key = key;
        this.name = name;
        this.description = description;
    }

    /** Markiert die Einstellung in der GUI als "nicht relevant", solange die Bedingung false ist. */
    public Setting activeWhen(BooleanSupplier condition) {
        this.active = condition;
        return this;
    }

    public boolean isActive() {
        return active.getAsBoolean();
    }

    public abstract JsonElement toJson();

    public abstract void fromJson(JsonElement element);

    public abstract void reset();

    protected void changed() {
        ConfigManager.markDirty();
    }
}
