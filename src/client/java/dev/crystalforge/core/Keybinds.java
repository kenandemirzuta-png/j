package dev.crystalforge.core;

import dev.crystalforge.config.BoolSetting;
import dev.crystalforge.config.Settings;
import dev.crystalforge.gui.ClickGuiScreen;
import net.minecraft.client.Minecraft;
import net.minecraft.network.chat.Component;
import org.lwjgl.glfw.GLFW;

/** Eigene Keybinds (per GLFW-Polling, daher unabhaengig von Vanilla-Keybind-Kategorien). */
public final class Keybinds {
    private Keybinds() {
    }

    public static void poll(Minecraft mc) {
        if (mc.player == null || mc.screen != null) {
            return;
        }
        long window = GLFW.glfwGetCurrentContext();
        if (Settings.KEY_GUI.pressed(window)) {
            mc.setScreen(new ClickGuiScreen());
            return;
        }
        toggleOn(mc, window, Settings.KEY_MASTER.pressed(window), Settings.MASTER);
        toggleOn(mc, window, Settings.KEY_OBS.pressed(window), Settings.OBS_ENABLED);
        toggleOn(mc, window, Settings.KEY_CRY.pressed(window), Settings.CRY_ENABLED);
        toggleOn(mc, window, Settings.KEY_BRK.pressed(window), Settings.BRK_ENABLED);
    }

    private static void toggleOn(Minecraft mc, long window, boolean pressed, BoolSetting setting) {
        if (!pressed) {
            return;
        }
        setting.toggle();
        mc.player.displayClientMessage(Component.literal(
                "\u00a78[\u00a75CF\u00a78] \u00a7f" + setting.name + ": "
                        + (setting.get() ? "\u00a7aON" : "\u00a7cOFF")), true);
    }
}
