package dev.crystalforge.config;

import java.util.List;

/** Vorgefertigte Profile fuer verschiedene Spielstile. "Balanced" entspricht den Standardwerten. */
public final class Presets {
    public static final List<String> NAMES = List.of("Legit", "Balanced", "Rage", "Defensive");

    private Presets() {
    }

    public static void apply(String name) {
        // Alles ausser Keybinds und Master-Schalter zuruecksetzen, dann Profil-Werte setzen.
        for (Setting s : Settings.all()) {
            if (s instanceof KeybindSetting || s == Settings.MASTER) {
                continue;
            }
            s.reset();
        }
        switch (name) {
            case "Legit" -> {
                Settings.OBS_DELAY.set(110);
                Settings.CRY_DELAY.set(120);
                Settings.BRK_DELAY.set(100);
                Settings.OBS_RANGE.set(4.0);
                Settings.CRY_RANGE.set(4.0);
                Settings.BRK_RANGE.set(3.0);
                Settings.OBS_SPEED.set(1);
                Settings.CRY_MULTI.set(false);
                Settings.BRK_MULTI.set(false);
                Settings.BRK_INSTANT.set(false);
                Settings.FAST_MODE.set(false);
                Settings.MAX_CPS.set(12);
                Settings.CPS_RANDOM.set(30);
                Settings.ROT_MODE.set("Client");
                Settings.ROT_JITTER.set(2.5);
                Settings.CRY_RETRY.set(250);
            }
            case "Rage" -> {
                Settings.OBS_DELAY.set(0);
                Settings.CRY_DELAY.set(0);
                Settings.BRK_DELAY.set(0);
                Settings.OBS_RANGE.set(5.0);
                Settings.CRY_RANGE.set(5.0);
                Settings.BRK_RANGE.set(4.5);
                Settings.OBS_SPEED.set(3);
                Settings.CRY_SPEED.set(3);
                Settings.BRK_SPEED.set(4);
                Settings.CRY_MULTI.set(true);
                Settings.BRK_MULTI.set(true);
                Settings.BRK_INSTANT.set(true);
                Settings.MAX_CPS.set(100);
                Settings.CPS_RANDOM.set(0);
                Settings.ROT_MODE.set("Off");
                Settings.CRY_MIN_DMG.set(2);
                Settings.CRY_MAX_SELF.set(14);
                Settings.BRK_MAX_SELF.set(14);
                Settings.CRY_RETRY.set(100);
            }
            case "Defensive" -> {
                Settings.CRY_MIN_DMG.set(7);
                Settings.CRY_MAX_SELF.set(3);
                Settings.BRK_MAX_SELF.set(3);
                Settings.BRK_PRIORITY.set("Lowest Self Damage");
                Settings.OBS_PRIORITY.set("Lowest Self Damage");
                Settings.OBS_SMART.set(true);
                Settings.ANTI_SUICIDE.set(true);
                Settings.BRK_ONLY_OWN.set(true);
            }
            default -> {
                // "Balanced": Standardwerte
            }
        }
        ConfigManager.markDirty();
    }
}
