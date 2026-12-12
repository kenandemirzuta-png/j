package dev.crystalforge.config;

import com.google.gson.JsonElement;
import com.google.gson.JsonPrimitive;
import org.lwjgl.glfw.GLFW;

public final class KeybindSetting extends Setting {
    private final int def;
    private int key;
    private boolean wasDown;

    public KeybindSetting(String id, String name, String description, int def) {
        super(id, name, description);
        this.def = def;
        this.key = def;
    }

    public int getKey() {
        return key;
    }

    public void setKey(int k) {
        if (k != key) {
            key = k;
            changed();
        }
    }

    /** true genau einmal beim Druecken der Taste (Flankenerkennung). */
    public boolean pressed(long window) {
        if (key < 0 || window == 0L) {
            wasDown = false;
            return false;
        }
        boolean down = GLFW.glfwGetKey(window, key) == GLFW.GLFW_PRESS;
        boolean edge = down && !wasDown;
        wasDown = down;
        return edge;
    }

    @Override
    public JsonElement toJson() {
        return new JsonPrimitive(key);
    }

    @Override
    public void fromJson(JsonElement e) {
        if (e.isJsonPrimitive() && e.getAsJsonPrimitive().isNumber()) {
            key = e.getAsInt();
        }
    }

    @Override
    public void reset() {
        setKey(def);
    }
}
