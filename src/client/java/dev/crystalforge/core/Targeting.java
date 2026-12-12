package dev.crystalforge.core;

import dev.crystalforge.config.Settings;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.monster.Enemy;
import net.minecraft.world.entity.player.Player;

/** Automatische Zielerkennung. */
public final class Targeting {
    private Targeting() {
    }

    public static LivingEntity find(LocalPlayer self, ClientLevel level) {
        double range = Settings.TGT_RANGE.get();
        double r2 = range * range;
        boolean lowestHealth = Settings.TGT_SORT.is("Lowest Health");

        LivingEntity best = null;
        double bestKey = Double.MAX_VALUE;

        if (Settings.TGT_PLAYERS.get()) {
            for (Player other : level.players()) {
                if (other == self || !other.isAlive() || other.isSpectator() || other.isCreative()) {
                    continue;
                }
                double d2 = self.distanceToSqr(other);
                if (d2 > r2) {
                    continue;
                }
                double key = lowestHealth ? DamageCalc.effectiveHealth(other) : d2;
                if (key < bestKey) {
                    bestKey = key;
                    best = other;
                }
            }
        }
        if (Settings.TGT_MOBS.get()) {
            for (LivingEntity mob : level.getEntitiesOfClass(LivingEntity.class,
                    self.getBoundingBox().inflate(range), e -> e instanceof Enemy && e.isAlive())) {
                double d2 = self.distanceToSqr(mob);
                if (d2 > r2) {
                    continue;
                }
                double key = lowestHealth ? DamageCalc.effectiveHealth(mob) : d2;
                if (key < bestKey) {
                    bestKey = key;
                    best = mob;
                }
            }
        }
        return best;
    }
}
