package dev.crystalforge.core;

import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;

/**
 * Naeherung des Vanilla-Explosionsschadens eines End Crystals (Power 6).
 * Vereinfachungen: Exposure nutzt 3 Strahlen, Ruestung ohne Toughness/Verzauberungen, keine Traenke.
 */
public final class DamageCalc {
    private DamageCalc() {
    }

    public static float crystalDamage(Level level, Vec3 crystal, LivingEntity entity) {
        double dist = Math.sqrt(entity.distanceToSqr(crystal)) / 12.0;
        if (dist > 1.0) {
            return 0.0f;
        }
        double exposure = exposure(level, crystal, entity);
        if (exposure <= 0.0) {
            return 0.0f;
        }
        double impact = (1.0 - dist) * exposure;
        float damage = (float) ((impact * impact + impact) / 2.0 * 7.0 * 12.0 + 1.0);

        if (entity instanceof Player) {
            switch (level.getDifficulty()) {
                case PEACEFUL -> damage = 0.0f;
                case EASY -> damage = Math.min(damage / 2.0f + 1.0f, damage);
                case HARD -> damage = damage * 1.5f;
                default -> { }
            }
        }

        // Ruestungsreduktion (Vanilla-Formel ohne Toughness)
        float armor = entity.getArmorValue();
        float f = 2.0f;
        float reduction = Math.min(20.0f, Math.max(armor / 5.0f, armor - damage / f));
        damage *= 1.0f - reduction / 25.0f;
        return Math.max(0.0f, damage);
    }

    private static double exposure(Level level, Vec3 from, LivingEntity entity) {
        AABB box = entity.getBoundingBox();
        double cx = (box.minX + box.maxX) * 0.5;
        double cz = (box.minZ + box.maxZ) * 0.5;
        double h = box.maxY - box.minY;
        int visible = 0;
        for (double f : new double[]{0.1, 0.5, 0.9}) {
            Vec3 to = new Vec3(cx, box.minY + h * f, cz);
            HitResult hit = level.clip(new ClipContext(from, to,
                    ClipContext.Block.COLLIDER, ClipContext.Fluid.NONE, entity));
            if (hit.getType() == HitResult.Type.MISS) {
                visible++;
            }
        }
        return visible / 3.0;
    }

    public static float effectiveHealth(LivingEntity entity) {
        return entity.getHealth() + entity.getAbsorptionAmount();
    }
}
