package dev.crystalforge.config;

import org.lwjgl.glfw.GLFW;

import java.util.ArrayList;
import java.util.Collection;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/** Zentrale Registry aller Einstellungen + Aufbau der GUI-Kategorien. */
public final class Settings {
    private static final Map<String, Setting> BY_KEY = new LinkedHashMap<>();

    private static <T extends Setting> T reg(T s) {
        BY_KEY.put(s.key, s);
        return s;
    }

    public enum Action { OBSIDIAN, CRYSTAL, BREAK }

    public record Section(String name, List<Setting> settings) { }

    public record Category(String name, List<Section> sections) { }

    // ---------------------------------------------------------------- Obsidian
    public static final BoolSetting OBS_ENABLED = reg(new BoolSetting("obs.enabled", "Obsidian Placement",
            "Platziert automatisch Obsidian als Basis fuer Crystals.", true));
    public static final NumberSetting OBS_DELAY = reg(new NumberSetting("obs.delay", "Place Delay (ms)",
            "Mindestabstand zwischen zwei Obsidian-Platzierungen.", 20, 0, 500, 5, " ms"));
    public static final NumberSetting OBS_RANGE = reg(new NumberSetting("obs.range", "Place Range",
            "Maximale Reichweite fuer Obsidian (Server erlaubt meist ~4.5).", 4.5, 1, 6, 0.1, " b"));
    public static final NumberSetting OBS_SPEED = reg(new NumberSetting("obs.speed", "Place Speed",
            "Maximale Anzahl Obsidian-Bloecke pro Durchlauf (Tick).", 1, 1, 10, 1, "x"));
    public static final BoolSetting OBS_SMART = reg(new BoolSetting("obs.smart", "Smart Placement",
            "An: nur Positionen, auf denen ein Crystal genug Schaden macht. Aus: einfach nah am Ziel.", true));
    public static final ModeSetting OBS_PRIORITY = reg(new ModeSetting("obs.priority", "Placement Priority",
            "Welche Position zuerst gewaehlt wird.", "Highest Damage",
            "Highest Damage", "Closest To Target", "Closest To Self", "Lowest Self Damage"));
    public static final BoolSetting OBS_ONLY_IF_NEEDED = reg(new BoolSetting("obs.onlyIfNeeded", "Only If No Base",
            "Obsidian nur, wenn keine passende Obsidian/Bedrock-Basis fuer einen Crystal existiert.", true));

    // ---------------------------------------------------------------- Crystal
    public static final BoolSetting CRY_ENABLED = reg(new BoolSetting("cry.enabled", "Crystal Placement",
            "Platziert automatisch End Crystals auf Obsidian/Bedrock.", true));
    public static final NumberSetting CRY_DELAY = reg(new NumberSetting("cry.delay", "Crystal Place Delay (ms)",
            "Mindestabstand zwischen zwei Crystal-Platzierungen.", 30, 0, 500, 5, " ms"));
    public static final NumberSetting CRY_RANGE = reg(new NumberSetting("cry.range", "Crystal Range",
            "Maximale Reichweite fuer das Platzieren.", 4.5, 1, 6, 0.1, " b"));
    public static final NumberSetting CRY_SPEED = reg(new NumberSetting("cry.speed", "Placement Speed",
            "Max. Crystals pro Durchlauf. Wirkt zusammen mit Multi Place.", 2, 1, 10, 1, "x"));
    public static final BoolSetting CRY_MULTI = reg(new BoolSetting("cry.multi", "Multi Place",
            "Platziert mehrere Crystals gleichzeitig (bis Placement Speed).", false));
    public static final BoolSetting CRY_OPTIMIZED = reg(new BoolSetting("cry.optimized", "Optimized Placement",
            "An: Schadensberechnung (Min/Max-Schaden, beste Basis). Aus: naechste Basis am Ziel.", true));
    public static final NumberSetting CRY_MIN_DMG = reg(new NumberSetting("cry.minDamage", "Min Target Damage",
            "Mindestschaden am Ziel (Herzen x2) fuer eine Platzierung.", 4, 0, 36, 0.5, ""));
    public static final NumberSetting CRY_MAX_SELF = reg(new NumberSetting("cry.maxSelf", "Max Self Damage",
            "Maximaler Schaden, den du selbst nehmen darfst.", 8, 0, 36, 0.5, ""));
    public static final NumberSetting CRY_RETRY = reg(new NumberSetting("cry.retry", "Retry Window (ms)",
            "So lange wird dieselbe Basis nach einer Platzierung nicht erneut belegt (Ping-Puffer).", 150, 0, 500, 10, " ms"));

    // ---------------------------------------------------------------- Break
    public static final BoolSetting BRK_ENABLED = reg(new BoolSetting("brk.enabled", "Auto Break",
            "Zerstoert End Crystals automatisch.", true));
    public static final NumberSetting BRK_DELAY = reg(new NumberSetting("brk.delay", "Break Delay (ms)",
            "Mindestabstand zwischen zwei Break-Durchlaeufen.", 0, 0, 500, 5, " ms"));
    public static final NumberSetting BRK_RANGE = reg(new NumberSetting("brk.range", "Break Range",
            "Maximale Reichweite zum Zerstoeren (Server erlaubt meist ~3-4).", 3.0, 1, 6, 0.1, " b"));
    public static final NumberSetting BRK_SPEED = reg(new NumberSetting("brk.speed", "Break Speed",
            "Max. Crystals pro Durchlauf. Wirkt zusammen mit Multi Break.", 2, 1, 10, 1, "x"));
    public static final BoolSetting BRK_MULTI = reg(new BoolSetting("brk.multi", "Multi Break",
            "Zerstoert mehrere Crystals in einem Durchlauf.", true));
    public static final BoolSetting BRK_INSTANT = reg(new BoolSetting("brk.instant", "Instant Break",
            "Schlaegt einen Crystal im selben Moment, in dem er beim Client erscheint (ignoriert Delay).", true));
    public static final ModeSetting BRK_PRIORITY = reg(new ModeSetting("brk.priority", "Break Priority",
            "Reihenfolge, in der Crystals zerstoert werden.", "Highest Damage",
            "Highest Damage", "Closest To Self", "Lowest Self Damage", "Closest To Target"));
    public static final NumberSetting BRK_MIN_DMG = reg(new NumberSetting("brk.minDamage", "Min Target Damage",
            "Crystal wird nur zerstoert, wenn er dem Ziel mindestens so viel Schaden macht (0 = immer).", 0, 0, 36, 0.5, ""));
    public static final NumberSetting BRK_MAX_SELF = reg(new NumberSetting("brk.maxSelf", "Max Self Damage",
            "Crystal wird nicht zerstoert, wenn er dir mehr Schaden macht.", 10, 0, 36, 0.5, ""));
    public static final BoolSetting BRK_ONLY_OWN = reg(new BoolSetting("brk.onlyOwn", "Only Own Crystals",
            "Nur Crystals zerstoeren, die dieses Modul selbst platziert hat.", false));

    // ---------------------------------------------------------------- Allgemein
    public static final BoolSetting MASTER = reg(new BoolSetting("gen.master", "Master Toggle",
            "Schaltet das gesamte Modul an/aus.", true));
    public static final BoolSetting SEPARATE_DELAYS = reg(new BoolSetting("gen.separateDelays", "Separate Delays",
            "An: jede Aktion nutzt ihren eigenen Delay. Aus: alle nutzen den Global Delay.", true));
    public static final NumberSetting GLOBAL_DELAY = reg(new NumberSetting("gen.globalDelay", "Global Delay (ms)",
            "Gemeinsamer Delay, wenn Separate Delays aus ist.", 25, 0, 500, 5, " ms"));
    public static final NumberSetting MAX_CPS = reg(new NumberSetting("gen.maxCps", "Max CPS",
            "Obergrenze fuer alle Aktionen (Platzieren + Schlagen) pro Sekunde.", 40, 1, 100, 1, " cps"));
    public static final NumberSetting CPS_RANDOM = reg(new NumberSetting("gen.cpsRandom", "CPS Randomization",
            "Zufaellige Schwankung der CPS in Prozent.", 10, 0, 50, 1, " %"));
    public static final BoolSetting FAST_MODE = reg(new BoolSetting("gen.fastMode", "Fast Mode (2x / Tick)",
            "Fuehrt die Logik am Tick-Anfang UND -Ende aus (statt nur am Ende).", true));
    public static final BoolSetting AUTO_SWITCH = reg(new BoolSetting("gen.autoSwitch", "Auto Switch",
            "Wechselt automatisch zu Obsidian/Crystals in der Hotbar.", true));
    public static final BoolSetting SWITCH_BACK = reg(new BoolSetting("gen.switchBack", "Switch Back",
            "Wechselt nach der Aktion zum vorherigen Slot zurueck.", true));
    public static final BoolSetting SWING = reg(new BoolSetting("gen.swing", "Swing Hand",
            "Zeigt die Schwing-Animation bei Aktionen.", true));
    public static final BoolSetting PAUSE_EATING = reg(new BoolSetting("gen.pauseEating", "Pause While Using Item",
            "Pausiert, waehrend du isst/trinkst/blockst.", true));
    public static final BoolSetting ANTI_SUICIDE = reg(new BoolSetting("gen.antiSuicide", "Anti Suicide",
            "Keine Aktion, die dich toeten wuerde.", true));

    // ---------------------------------------------------------------- Rotation
    public static final ModeSetting ROT_MODE = reg(new ModeSetting("rot.mode", "Rotation Mode",
            "Off = keine, Packet = nur serverseitig (silent), Client = sichtbar.", "Packet",
            "Off", "Packet", "Client"));
    public static final BoolSetting ROT_PLACE = reg(new BoolSetting("rot.place", "Rotate On Place",
            "Rotation beim Platzieren.", true));
    public static final BoolSetting ROT_BREAK = reg(new BoolSetting("rot.break", "Rotate On Break",
            "Rotation beim Schlagen.", true));
    public static final NumberSetting ROT_JITTER = reg(new NumberSetting("rot.jitter", "Rotation Jitter",
            "Zufaellige Abweichung der Blickrichtung in Grad.", 0.5, 0, 5, 0.1, " deg"));

    // ---------------------------------------------------------------- Targeting
    public static final NumberSetting TGT_RANGE = reg(new NumberSetting("tgt.range", "Target Range",
            "Maximale Entfernung, in der Ziele gesucht werden.", 12, 3, 20, 0.5, " b"));
    public static final BoolSetting TGT_PLAYERS = reg(new BoolSetting("tgt.players", "Target Players",
            "Spieler als Ziel.", true));
    public static final BoolSetting TGT_MOBS = reg(new BoolSetting("tgt.mobs", "Target Hostile Mobs",
            "Feindliche Mobs als Ziel.", false));
    public static final ModeSetting TGT_SORT = reg(new ModeSetting("tgt.sort", "Target Priority",
            "Welches Ziel zuerst gewaehlt wird.", "Closest", "Closest", "Lowest Health"));

    // ---------------------------------------------------------------- Keybinds
    public static final KeybindSetting KEY_GUI = reg(new KeybindSetting("key.gui", "Open GUI",
            "Oeffnet/schliesst das ClickGUI.", GLFW.GLFW_KEY_RIGHT_SHIFT));
    public static final KeybindSetting KEY_MASTER = reg(new KeybindSetting("key.master", "Toggle Master",
            "Schaltet das ganze Modul an/aus.", -1));
    public static final KeybindSetting KEY_OBS = reg(new KeybindSetting("key.obs", "Toggle Obsidian",
            "Schaltet Obsidian Placement an/aus.", -1));
    public static final KeybindSetting KEY_CRY = reg(new KeybindSetting("key.cry", "Toggle Crystal",
            "Schaltet Crystal Placement an/aus.", -1));
    public static final KeybindSetting KEY_BRK = reg(new KeybindSetting("key.brk", "Toggle Break",
            "Schaltet Auto Break an/aus.", -1));

    static {
        OBS_SPEED.activeWhen(OBS_ENABLED::get);
        OBS_DELAY.activeWhen(() -> OBS_ENABLED.get() && SEPARATE_DELAYS.get());
        CRY_DELAY.activeWhen(() -> CRY_ENABLED.get() && SEPARATE_DELAYS.get());
        BRK_DELAY.activeWhen(() -> BRK_ENABLED.get() && SEPARATE_DELAYS.get());
        GLOBAL_DELAY.activeWhen(() -> !SEPARATE_DELAYS.get());
        CRY_SPEED.activeWhen(CRY_MULTI::get);
        BRK_SPEED.activeWhen(BRK_MULTI::get);
        CRY_MIN_DMG.activeWhen(CRY_OPTIMIZED::get);
        CRY_MAX_SELF.activeWhen(CRY_OPTIMIZED::get);
        ROT_PLACE.activeWhen(() -> !ROT_MODE.is("Off"));
        ROT_BREAK.activeWhen(() -> !ROT_MODE.is("Off"));
        ROT_JITTER.activeWhen(() -> !ROT_MODE.is("Off"));
        SWITCH_BACK.activeWhen(AUTO_SWITCH::get);
        BRK_INSTANT.activeWhen(BRK_ENABLED::get);
    }

    public static final List<Category> CATEGORIES = List.of(
            new Category("Placement", List.of(
                    new Section("Obsidian Placement", List.of(OBS_ENABLED, OBS_DELAY, OBS_RANGE, OBS_SPEED,
                            OBS_SMART, OBS_PRIORITY, OBS_ONLY_IF_NEEDED)),
                    new Section("Crystal Placement", List.of(CRY_ENABLED, CRY_DELAY, CRY_RANGE, CRY_SPEED,
                            CRY_MULTI, CRY_OPTIMIZED, CRY_MIN_DMG, CRY_MAX_SELF, CRY_RETRY)))),
            new Category("Breaking", List.of(
                    new Section("Crystal Breaking", List.of(BRK_ENABLED, BRK_DELAY, BRK_RANGE, BRK_SPEED,
                            BRK_MULTI, BRK_INSTANT, BRK_PRIORITY, BRK_MIN_DMG, BRK_MAX_SELF, BRK_ONLY_OWN)))),
            new Category("Settings", List.of(
                    new Section("General", List.of(MASTER, SEPARATE_DELAYS, GLOBAL_DELAY, MAX_CPS, CPS_RANDOM,
                            FAST_MODE, AUTO_SWITCH, SWITCH_BACK, SWING, PAUSE_EATING, ANTI_SUICIDE)),
                    new Section("Rotation", List.of(ROT_MODE, ROT_PLACE, ROT_BREAK, ROT_JITTER)),
                    new Section("Targeting", List.of(TGT_RANGE, TGT_PLAYERS, TGT_MOBS, TGT_SORT)),
                    new Section("Keybinds", List.of(KEY_GUI, KEY_MASTER, KEY_OBS, KEY_CRY, KEY_BRK)))));

    private Settings() {
    }

    public static Collection<Setting> all() {
        return new ArrayList<>(BY_KEY.values());
    }

    public static double delay(Action action) {
        if (!SEPARATE_DELAYS.get()) {
            return GLOBAL_DELAY.get();
        }
        return switch (action) {
            case OBSIDIAN -> OBS_DELAY.get();
            case CRYSTAL -> CRY_DELAY.get();
            case BREAK -> BRK_DELAY.get();
        };
    }

    public static Setting byKey(String key) {
        return BY_KEY.get(key);
    }
}
