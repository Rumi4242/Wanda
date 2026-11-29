package dev.crimsonhex.power;

import net.minecraft.entity.Entity;
import net.minecraft.util.math.Vec3d;

import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Set;

/** Zustand der Kräfte eines Spielers (nur auf dem Server, nicht gespeichert). */
public class PowerState {
    // Flug
    public boolean flight;

    // Chaos-Strahl
    public int beamCooldown;
    public int beamIdle = 100;

    // Telekinese
    public Entity held;
    public double holdDistance = 4.5;
    public int telekinesisCooldown;
    public final List<Thrown> thrown = new ArrayList<>();

    // Schild
    public int shieldTicks;
    public int shieldCooldown;

    // Hex-Welle
    public int hexCooldown;
    public int hexTick = -1;
    public Vec3d hexCenter = Vec3d.ZERO;
    public final Set<Integer> hexHit = new HashSet<>();

    // Animation / Sync
    public int castPose = Poses.NONE;
    public int castPoseTicks;
    public int sentPose = Poses.NONE;
    public int resendTimer;
    public int messageCooldown;
    public int age;

    public static final class Thrown {
        public final Entity entity;
        public int ticks;

        public Thrown(Entity entity, int ticks) {
            this.entity = entity;
            this.ticks = ticks;
        }
    }
}
