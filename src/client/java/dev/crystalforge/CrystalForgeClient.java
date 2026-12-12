package dev.crystalforge;

import dev.crystalforge.config.ConfigManager;
import dev.crystalforge.config.Settings;
import dev.crystalforge.core.Engine;
import dev.crystalforge.core.Keybinds;
import net.fabricmc.api.ClientModInitializer;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientEntityEvents;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientLifecycleEvents;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.minecraft.client.Minecraft;
import net.minecraft.world.entity.boss.enderdragon.EndCrystal;

public final class CrystalForgeClient implements ClientModInitializer {
    public static final Engine ENGINE = new Engine();

    @Override
    public void onInitializeClient() {
        ConfigManager.load();

        // Fast Mode: Logik zusaetzlich am Tick-Anfang ausfuehren (2x pro Tick).
        ClientTickEvents.START_CLIENT_TICK.register(mc -> {
            if (Settings.FAST_MODE.get()) {
                ENGINE.onTick(mc);
            }
        });
        ClientTickEvents.END_CLIENT_TICK.register(mc -> {
            Keybinds.poll(mc);
            ENGINE.onTick(mc);
            ConfigManager.tick();
        });

        // Instant Break: sofort reagieren, wenn der Server einen Crystal an den Client meldet.
        ClientEntityEvents.ENTITY_LOAD.register((entity, level) -> {
            if (entity instanceof EndCrystal crystal) {
                ENGINE.onCrystalLoaded(Minecraft.getInstance(), crystal);
            }
        });

        ClientLifecycleEvents.CLIENT_STOPPING.register(mc -> ConfigManager.save());
    }
}
