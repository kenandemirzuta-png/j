package dev.crystalforge.core;

import dev.crystalforge.config.Settings;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.network.protocol.game.ServerboundMovePlayerPacket;
import net.minecraft.util.Mth;
import net.minecraft.world.phys.Vec3;

import java.util.concurrent.ThreadLocalRandom;

/** Blickrichtung zum Ziel: Off / Packet (silent, serverseitig) / Client (sichtbar). */
public final class Rotations {
    private boolean spoofed;
    private float lastYaw;
    private float lastPitch;

    public void look(LocalPlayer p, Vec3 target, boolean enabled) {
        if (!enabled || Settings.ROT_MODE.is("Off")) {
            return;
        }
        Vec3 eye = p.getEyePosition();
        double dx = target.x - eye.x;
        double dy = target.y - eye.y;
        double dz = target.z - eye.z;
        double flat = Math.sqrt(dx * dx + dz * dz);
        double jitter = Settings.ROT_JITTER.get();
        ThreadLocalRandom rnd = ThreadLocalRandom.current();
        float yaw = (float) (Math.toDegrees(Math.atan2(dz, dx)) - 90.0 + (rnd.nextDouble() * 2 - 1) * jitter);
        float pitch = (float) (-Math.toDegrees(Math.atan2(dy, flat)) + (rnd.nextDouble() * 2 - 1) * jitter);
        yaw = Mth.wrapDegrees(yaw);
        pitch = Math.max(-90.0f, Math.min(90.0f, pitch));

        if (Settings.ROT_MODE.is("Client")) {
            p.setYRot(yaw);
            p.setXRot(pitch);
            return;
        }
        if (!spoofed || Math.abs(Mth.wrapDegrees(yaw - lastYaw)) > 0.3f || Math.abs(pitch - lastPitch) > 0.3f) {
            p.connection.send(new ServerboundMovePlayerPacket.Rot(yaw, pitch, p.onGround(), p.horizontalCollision));
            lastYaw = yaw;
            lastPitch = pitch;
            spoofed = true;
        }
    }

    /** Sendet nach einem Durchlauf die echte Blickrichtung, damit Server und Client wieder synchron sind. */
    public void restore(LocalPlayer p) {
        if (spoofed) {
            p.connection.send(new ServerboundMovePlayerPacket.Rot(p.getYRot(), p.getXRot(), p.onGround(), p.horizontalCollision));
            spoofed = false;
        }
    }
}
