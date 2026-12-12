package dev.crystalforge.core;

import dev.crystalforge.config.Settings;
import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.boss.enderdragon.EndCrystal;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.Vec3;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

/**
 * Kernlogik: pro Durchlauf  Break -> Obsidian (falls noetig) -> Crystal.
 * Der Client sagt Block-Platzierungen lokal voraus, daher kann der Crystal im selben Durchlauf
 * direkt auf das gerade gesetzte Obsidian folgen (die Pakete kommen in Reihenfolge beim Server an).
 */
public final class Engine {
    private static final Logger LOG = LoggerFactory.getLogger("CrystalForge");

    private static final long ATTACK_RETRY_NS = 100_000_000L;   // gleichen Crystal nicht sofort erneut schlagen
    private static final long ATTACK_GRACE_NS = 250_000_000L;   // frisch geschlagene Crystals blockieren keine Basis
    private static final long OWN_TTL_NS = 30_000_000_000L;
    private static final int BREAK = Settings.Action.BREAK.ordinal();

    private final long[] lastAction = new long[3];
    private final Cps cps = new Cps();
    private final Hotbar hotbar = new Hotbar();
    private final Rotations rotations = new Rotations();
    private final Map<Long, Long> placedCrystals = new HashMap<>(); // Basis-Position -> Zeitpunkt
    private final Map<Integer, Long> attacked = new HashMap<>();     // Entity-ID -> Zeitpunkt
    private boolean running;
    private long lastPrune;
    private int errorCount;

    // ------------------------------------------------------------------ Datentypen

    private static final class Ctx {
        final Minecraft mc;
        final LocalPlayer p;
        final ClientLevel level;
        final LivingEntity target;
        final Vec3 eye;
        final long now;
        List<Cand> bases; // lazy, wird nach Obsidian-Platzierung verworfen

        Ctx(Minecraft mc, LocalPlayer p, ClientLevel level, LivingEntity target, long now) {
            this.mc = mc;
            this.p = p;
            this.level = level;
            this.target = target;
            this.eye = p.getEyePosition();
            this.now = now;
        }
    }

    /** Kandidat fuer eine Platzierung (Obsidian: support = Nachbarblock; Crystal: support = Basis). */
    private record Cand(BlockPos pos, BlockPos support, Direction face, Vec3 hit,
                        float dmgT, float dmgS, double distT, double distS) { }

    private record BreakCand(EndCrystal crystal, float dmgT, float dmgS, double distT, double distS) { }

    // ------------------------------------------------------------------ Einstiegspunkte

    public void onTick(Minecraft mc) {
        if (running) {
            return;
        }
        running = true;
        Ctx x = null;
        try {
            prune();
            x = prepare(mc);
            if (x == null) {
                return;
            }
            cps.update(Settings.MAX_CPS.get(), Settings.CPS_RANDOM.get());
            if (Settings.BRK_ENABLED.get() && ready(x, Settings.Action.BREAK)) {
                breakStep(x);
            }
            if (Settings.OBS_ENABLED.get() && ready(x, Settings.Action.OBSIDIAN)) {
                obsidianStep(x);
            }
            if (Settings.CRY_ENABLED.get() && ready(x, Settings.Action.CRYSTAL)) {
                crystalStep(x);
            }
        } catch (RuntimeException e) {
            logError(e);
        } finally {
            if (x != null) {
                hotbar.restore(x.p, Settings.SWITCH_BACK.get());
                rotations.restore(x.p);
            }
            running = false;
        }
    }

    /** Instant Break: wird aufgerufen, sobald ein End Crystal beim Client erscheint. */
    public void onCrystalLoaded(Minecraft mc, EndCrystal crystal) {
        if (running || !Settings.BRK_ENABLED.get() || !Settings.BRK_INSTANT.get()) {
            return;
        }
        running = true;
        Ctx x = null;
        try {
            x = prepare(mc);
            if (x == null) {
                return;
            }
            cps.update(Settings.MAX_CPS.get(), Settings.CPS_RANDOM.get());
            BreakCand bc = evalBreak(x, crystal);
            if (bc == null || !cps.take()) {
                return;
            }
            attack(x, crystal);
            lastAction[BREAK] = x.now;
            // direkt nach dem Break wieder platzieren (Basis wird durch das Attack-Fenster freigegeben)
            if (Settings.CRY_ENABLED.get() && ready(x, Settings.Action.CRYSTAL)) {
                crystalStep(x);
            }
        } catch (RuntimeException e) {
            logError(e);
        } finally {
            if (x != null) {
                hotbar.restore(x.p, Settings.SWITCH_BACK.get());
                rotations.restore(x.p);
            }
            running = false;
        }
    }

    // ------------------------------------------------------------------ Vorbereitung

    private Ctx prepare(Minecraft mc) {
        if (!Settings.MASTER.get()) {
            return null;
        }
        LocalPlayer p = mc.player;
        ClientLevel level = mc.level;
        if (p == null || level == null || mc.gameMode == null || mc.screen != null || mc.isPaused()) {
            return null;
        }
        if (!p.isAlive() || p.isSpectator()) {
            return null;
        }
        if (Settings.PAUSE_EATING.get() && p.isUsingItem()) {
            return null;
        }
        LivingEntity target = Targeting.find(p, level);
        if (target == null) {
            return null;
        }
        return new Ctx(mc, p, level, target, System.nanoTime());
    }

    private boolean ready(Ctx x, Settings.Action action) {
        long delayNs = (long) (Settings.delay(action) * 1_000_000.0);
        return x.now - lastAction[action.ordinal()] >= delayNs;
    }

    private void prune() {
        long now = System.nanoTime();
        if (now - lastPrune < 1_000_000_000L) {
            return;
        }
        lastPrune = now;
        placedCrystals.values().removeIf(t -> now - t > OWN_TTL_NS);
        attacked.values().removeIf(t -> now - t > 2_000_000_000L);
    }

    private void logError(RuntimeException e) {
        if (errorCount++ < 5) {
            LOG.error("Fehler in der CrystalForge-Engine", e);
        }
    }

    // ------------------------------------------------------------------ Break

    private BreakCand evalBreak(Ctx x, EndCrystal c) {
        if (!c.isAlive() || c.isRemoved()) {
            return null;
        }
        Long t = attacked.get(c.getId());
        if (t != null && x.now - t < ATTACK_RETRY_NS) {
            return null;
        }
        double range = Settings.BRK_RANGE.get();
        if (distSqToBox(c.getBoundingBox(), x.eye) > range * range) {
            return null;
        }
        if (Settings.BRK_ONLY_OWN.get() && !placedCrystals.containsKey(c.blockPosition().below().asLong())) {
            return null;
        }
        Vec3 pos = c.position();
        float dmgT = DamageCalc.crystalDamage(x.level, pos, x.target);
        float dmgS = x.p.isCreative() ? 0.0f : DamageCalc.crystalDamage(x.level, pos, x.p);
        if (dmgS > Settings.BRK_MAX_SELF.getFloat()) {
            return null;
        }
        if (Settings.ANTI_SUICIDE.get() && dmgS >= DamageCalc.effectiveHealth(x.p)) {
            return null;
        }
        if (dmgT < Settings.BRK_MIN_DMG.getFloat()) {
            return null;
        }
        return new BreakCand(c, dmgT, dmgS, x.target.distanceToSqr(pos), x.p.distanceToSqr(pos));
    }

    private void breakStep(Ctx x) {
        double range = Settings.BRK_RANGE.get();
        List<BreakCand> list = new ArrayList<>();
        for (EndCrystal c : x.level.getEntitiesOfClass(EndCrystal.class, x.p.getBoundingBox().inflate(range + 1.0))) {
            BreakCand bc = evalBreak(x, c);
            if (bc != null) {
                list.add(bc);
            }
        }
        if (list.isEmpty()) {
            return;
        }
        list.sort(breakComparator(Settings.BRK_PRIORITY.get()));
        int max = Settings.BRK_MULTI.get() ? Settings.BRK_SPEED.getInt() : 1;
        int done = 0;
        for (BreakCand bc : list) {
            if (done >= max || !cps.take()) {
                break;
            }
            attack(x, bc.crystal());
            done++;
        }
        if (done > 0) {
            lastAction[BREAK] = x.now;
        }
    }

    private void attack(Ctx x, EndCrystal c) {
        rotations.look(x.p, c.getBoundingBox().getCenter(), Settings.ROT_BREAK.get());
        x.mc.gameMode.attack(x.p, c);
        if (Settings.SWING.get()) {
            x.p.swing(InteractionHand.MAIN_HAND);
        }
        attacked.put(c.getId(), x.now);
        placedCrystals.remove(c.blockPosition().below().asLong());
    }

    private static Comparator<BreakCand> breakComparator(String mode) {
        return switch (mode) {
            case "Closest To Self" -> Comparator.comparingDouble(BreakCand::distS);
            case "Lowest Self Damage" -> Comparator.comparingDouble(BreakCand::dmgS);
            case "Closest To Target" -> Comparator.comparingDouble(BreakCand::distT);
            default -> Comparator.comparingDouble(b -> -(b.dmgT() - b.dmgS() * 0.5f));
        };
    }

    // ------------------------------------------------------------------ Crystal

    private boolean crystalSpotFree(Ctx x, BlockPos base) {
        AABB box = new AABB(base.getX(), base.getY() + 1.0, base.getZ(),
                base.getX() + 1.0, base.getY() + 3.0, base.getZ() + 1.0);
        return x.level.getEntities((Entity) null, box, e -> {
            if (e.isSpectator()) {
                return false;
            }
            if (e instanceof EndCrystal) {
                Long t = attacked.get(e.getId());
                return t == null || x.now - t > ATTACK_GRACE_NS; // frisch geschlagen = gleich weg
            }
            return true;
        }).isEmpty();
    }

    private List<Cand> crystalBases(Ctx x) {
        if (x.bases != null) {
            return x.bases;
        }
        List<Cand> out = new ArrayList<>();
        double range = Settings.CRY_RANGE.get();
        double r2 = range * range;
        int r = (int) Math.ceil(range);
        boolean optimized = Settings.CRY_OPTIMIZED.get();
        float minDmg = Settings.CRY_MIN_DMG.getFloat();
        float maxSelf = Settings.CRY_MAX_SELF.getFloat();
        long retryNs = (long) (Settings.CRY_RETRY.get() * 1_000_000.0);
        BlockPos origin = BlockPos.containing(x.eye);
        BlockPos.MutableBlockPos m = new BlockPos.MutableBlockPos();

        for (int dx = -r; dx <= r; dx++) {
            for (int dy = -r; dy <= r; dy++) {
                for (int dz = -r; dz <= r; dz++) {
                    m.set(origin.getX() + dx, origin.getY() + dy, origin.getZ() + dz);
                    BlockState st = x.level.getBlockState(m);
                    if (!st.is(Blocks.OBSIDIAN) && !st.is(Blocks.BEDROCK)) {
                        continue;
                    }
                    Vec3 hit = new Vec3(m.getX() + 0.5, m.getY() + 1.0, m.getZ() + 0.5);
                    if (x.eye.distanceToSqr(hit) > r2) {
                        continue;
                    }
                    BlockPos base = m.immutable();
                    Long placedAt = placedCrystals.get(base.asLong());
                    if (placedAt != null && x.now - placedAt < retryNs) {
                        continue;
                    }
                    if (!x.level.getBlockState(base.above()).isAir() || !crystalSpotFree(x, base)) {
                        continue;
                    }
                    Cand c = evaluate(x, base, base, Direction.UP, hit, hit, optimized, minDmg, maxSelf, 6.0);
                    if (c != null) {
                        out.add(c);
                    }
                }
            }
        }
        x.bases = out;
        return out;
    }

    /**
     * Bewertet eine Crystal-Position (Explosionszentrum = crystalPos).
     * limitTargetDist > 0: ohne Schadensfilter, nur Positionen nahe am Ziel (Nicht-Optimiert-Modus).
     */
    private Cand evaluate(Ctx x, BlockPos pos, BlockPos support, Direction face, Vec3 hit, Vec3 crystalPos,
                          boolean damageFilter, float minDmg, float maxSelf, double limitTargetDist) {
        float dmgT = DamageCalc.crystalDamage(x.level, crystalPos, x.target);
        float dmgS = x.p.isCreative() ? 0.0f : DamageCalc.crystalDamage(x.level, crystalPos, x.p);
        if (Settings.ANTI_SUICIDE.get() && dmgS >= DamageCalc.effectiveHealth(x.p)) {
            return null;
        }
        double distT = x.target.distanceToSqr(crystalPos);
        if (damageFilter) {
            if (dmgT < minDmg || dmgS > maxSelf) {
                return null;
            }
        } else if (limitTargetDist > 0.0 && distT > limitTargetDist * limitTargetDist) {
            return null;
        }
        return new Cand(pos, support, face, hit, dmgT, dmgS, distT, x.p.distanceToSqr(crystalPos));
    }

    private void crystalStep(Ctx x) {
        boolean allowSwitch = Settings.AUTO_SWITCH.get();
        if (!hotbar.has(x.p, Items.END_CRYSTAL, allowSwitch)) {
            return;
        }
        List<Cand> list = new ArrayList<>(crystalBases(x));
        if (list.isEmpty()) {
            return;
        }
        if (Settings.CRY_OPTIMIZED.get()) {
            list.sort(Comparator.comparingDouble(c -> -(c.dmgT() - c.dmgS() * 0.5f)));
        } else {
            list.sort(Comparator.comparingDouble(Cand::distT));
        }
        int max = Settings.CRY_MULTI.get() ? Settings.CRY_SPEED.getInt() : 1;
        int placed = 0;
        List<BlockPos> chosen = new ArrayList<>();
        for (Cand c : list) {
            if (placed >= max) {
                break;
            }
            if (conflicts(chosen, c.pos()) || !cps.take()) {
                continue;
            }
            InteractionHand hand = hotbar.select(x.p, Items.END_CRYSTAL, allowSwitch);
            if (hand == null) {
                break;
            }
            rotations.look(x.p, c.hit(), Settings.ROT_PLACE.get());
            InteractionResult r = x.mc.gameMode.useItemOn(x.p, hand,
                    new BlockHitResult(c.hit(), Direction.UP, c.support(), false));
            if (r.consumesAction()) {
                if (Settings.SWING.get()) {
                    x.p.swing(hand);
                }
                placedCrystals.put(c.pos().asLong(), x.now);
                chosen.add(c.pos());
                placed++;
            }
        }
        if (placed > 0) {
            lastAction[Settings.Action.CRYSTAL.ordinal()] = x.now;
        }
    }

    // ------------------------------------------------------------------ Obsidian

    private List<Cand> obsidianCandidates(Ctx x) {
        List<Cand> out = new ArrayList<>();
        double range = Settings.OBS_RANGE.get();
        double r2 = range * range;
        boolean smart = Settings.OBS_SMART.get();
        float minDmg = Settings.CRY_MIN_DMG.getFloat();
        float maxSelf = Settings.CRY_MAX_SELF.getFloat();
        BlockPos center = x.target.blockPosition();
        Direction[] supportDirs = {Direction.DOWN, Direction.NORTH, Direction.SOUTH, Direction.EAST, Direction.WEST};

        for (int dx = -3; dx <= 3; dx++) {
            for (int dy = -2; dy <= 1; dy++) {
                for (int dz = -3; dz <= 3; dz++) {
                    BlockPos pos = center.offset(dx, dy, dz);
                    if (!x.level.getBlockState(pos).canBeReplaced()) {
                        continue;
                    }
                    BlockPos above = pos.above();
                    if (!x.level.getBlockState(above).isAir()) {
                        continue;
                    }
                    // Eine Stuetzflaeche finden, auf die geklickt werden kann
                    BlockPos support = null;
                    Direction face = null;
                    Vec3 hit = null;
                    for (Direction d : supportDirs) {
                        BlockPos n = pos.relative(d);
                        BlockState ns = x.level.getBlockState(n);
                        if (ns.isAir() || ns.canBeReplaced() || !ns.isCollisionShapeFullBlock(x.level, n)) {
                            continue;
                        }
                        Direction f = d.getOpposite();
                        Vec3 h = Vec3.atCenterOf(n).add(f.getStepX() * 0.5, f.getStepY() * 0.5, f.getStepZ() * 0.5);
                        if (x.eye.distanceToSqr(h) > r2) {
                            continue;
                        }
                        support = n;
                        face = f;
                        hit = h;
                        break;
                    }
                    if (support == null) {
                        continue;
                    }
                    // Darf hier ueberhaupt gebaut werden (keine Entities im Weg)?
                    AABB blockBox = new AABB(pos);
                    if (!x.level.getEntities((Entity) null, blockBox,
                            e -> e.isAlive() && !e.isSpectator() && !(e instanceof ItemEntity)).isEmpty()) {
                        continue;
                    }
                    if (!crystalSpotFree(x, pos)) {
                        continue;
                    }
                    Vec3 crystalPos = new Vec3(pos.getX() + 0.5, pos.getY() + 1.0, pos.getZ() + 0.5);
                    Cand c = evaluate(x, pos, support, face, hit, crystalPos, smart, minDmg, maxSelf, 4.0);
                    if (c != null) {
                        out.add(c);
                    }
                }
            }
        }
        return out;
    }

    private void obsidianStep(Ctx x) {
        boolean allowSwitch = Settings.AUTO_SWITCH.get();
        if (!hotbar.has(x.p, Items.OBSIDIAN, allowSwitch)) {
            return;
        }
        if (Settings.OBS_ONLY_IF_NEEDED.get() && Settings.CRY_ENABLED.get()
                && hotbar.has(x.p, Items.END_CRYSTAL, allowSwitch) && !crystalBases(x).isEmpty()) {
            return; // es gibt bereits eine nutzbare Basis
        }
        List<Cand> list = obsidianCandidates(x);
        if (list.isEmpty()) {
            return;
        }
        list.sort(obsidianComparator(Settings.OBS_PRIORITY.get()));
        int max = Settings.OBS_SPEED.getInt();
        int placed = 0;
        List<BlockPos> chosen = new ArrayList<>();
        for (Cand c : list) {
            if (placed >= max) {
                break;
            }
            if (conflicts(chosen, c.pos()) || !cps.take()) {
                continue;
            }
            InteractionHand hand = hotbar.select(x.p, Items.OBSIDIAN, allowSwitch);
            if (hand == null) {
                break;
            }
            rotations.look(x.p, c.hit(), Settings.ROT_PLACE.get());
            InteractionResult r = x.mc.gameMode.useItemOn(x.p, hand,
                    new BlockHitResult(c.hit(), c.face(), c.support(), false));
            if (r.consumesAction()) {
                if (Settings.SWING.get()) {
                    x.p.swing(hand);
                }
                chosen.add(c.pos());
                placed++;
            }
        }
        if (placed > 0) {
            lastAction[Settings.Action.OBSIDIAN.ordinal()] = x.now;
            x.bases = null; // Obsidian steht (client-seitig vorhergesagt) -> Basen neu berechnen
        }
    }

    private static Comparator<Cand> obsidianComparator(String mode) {
        return switch (mode) {
            case "Closest To Target" -> Comparator.comparingDouble(Cand::distT);
            case "Closest To Self" -> Comparator.comparingDouble(Cand::distS);
            case "Lowest Self Damage" -> Comparator.comparingDouble(Cand::dmgS);
            default -> Comparator.comparingDouble(c -> -(c.dmgT() - c.dmgS() * 0.5f));
        };
    }

    // ------------------------------------------------------------------ Hilfsfunktionen

    private static boolean conflicts(List<BlockPos> chosen, BlockPos p) {
        for (BlockPos c : chosen) {
            if (c.getX() == p.getX() && c.getZ() == p.getZ() && Math.abs(c.getY() - p.getY()) <= 2) {
                return true;
            }
        }
        return false;
    }

    private static double distSqToBox(AABB b, Vec3 p) {
        double dx = Math.max(Math.max(b.minX - p.x, 0.0), p.x - b.maxX);
        double dy = Math.max(Math.max(b.minY - p.y, 0.0), p.y - b.maxY);
        double dz = Math.max(Math.max(b.minZ - p.z, 0.0), p.z - b.maxZ);
        return dx * dx + dy * dy + dz * dz;
    }
}
