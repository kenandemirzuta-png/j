package dev.crystalforge.config;

import com.google.gson.Gson;
import com.google.gson.GsonBuilder;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import net.fabricmc.loader.api.FabricLoader;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.AtomicMoveNotSupportedException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardCopyOption;

/** Laedt/speichert alle Einstellungen als JSON (config/crystalforge.json). */
public final class ConfigManager {
    private static final Logger LOG = LoggerFactory.getLogger("CrystalForge");
    private static final Gson GSON = new GsonBuilder().setPrettyPrinting().create();
    private static final long SAVE_INTERVAL_MS = 1500L;

    private static volatile boolean dirty;
    private static long lastSave;

    private ConfigManager() {
    }

    private static Path file() {
        return FabricLoader.getInstance().getConfigDir().resolve("crystalforge.json");
    }

    public static void markDirty() {
        dirty = true;
    }

    public static void load() {
        Path f = file();
        if (!Files.exists(f)) {
            return;
        }
        try {
            JsonObject root = JsonParser.parseString(Files.readString(f, StandardCharsets.UTF_8)).getAsJsonObject();
            JsonObject values = root.has("settings") ? root.getAsJsonObject("settings") : new JsonObject();
            for (Setting s : Settings.all()) {
                JsonElement e = values.get(s.key);
                if (e != null && !e.isJsonNull()) {
                    try {
                        s.fromJson(e);
                    } catch (RuntimeException ex) {
                        LOG.warn("Ungueltiger Wert fuer {} wird ignoriert", s.key);
                    }
                }
            }
        } catch (IOException | RuntimeException e) {
            LOG.warn("Config konnte nicht gelesen werden, Standardwerte werden genutzt: {}", e.toString());
        }
        dirty = false;
    }

    public static synchronized void save() {
        JsonObject values = new JsonObject();
        for (Setting s : Settings.all()) {
            values.add(s.key, s.toJson());
        }
        JsonObject root = new JsonObject();
        root.addProperty("version", 1);
        root.add("settings", values);

        Path f = file();
        Path tmp = f.resolveSibling("crystalforge.json.tmp");
        try {
            Files.createDirectories(f.getParent());
            Files.writeString(tmp, GSON.toJson(root), StandardCharsets.UTF_8);
            try {
                Files.move(tmp, f, StandardCopyOption.REPLACE_EXISTING, StandardCopyOption.ATOMIC_MOVE);
            } catch (AtomicMoveNotSupportedException ex) {
                Files.move(tmp, f, StandardCopyOption.REPLACE_EXISTING);
            }
            dirty = false;
            lastSave = System.currentTimeMillis();
        } catch (IOException e) {
            LOG.warn("Config konnte nicht gespeichert werden: {}", e.toString());
        }
    }

    /** Pro Client-Tick aufrufen: speichert gebuendelt, wenn sich etwas geaendert hat. */
    public static void tick() {
        if (dirty && System.currentTimeMillis() - lastSave > SAVE_INTERVAL_MS) {
            save();
        }
    }
}
