package dev.crimsonhex.client;

import dev.crimsonhex.power.Poses;
import net.fabricmc.api.EnvType;
import net.fabricmc.api.Environment;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.network.AbstractClientPlayerEntity;
import net.minecraft.client.world.ClientWorld;
import net.minecraft.particle.DustColorTransitionParticleEffect;
import net.minecraft.particle.DustParticleEffect;
import net.minecraft.particle.ParticleEffect;
import net.minecraft.particle.ParticleTypes;
import net.minecraft.util.math.MathHelper;
import net.minecraft.util.math.random.Random;
import net.minecraft.util.math.Vec3d;
import org.joml.Vector3f;

/** Rote Energie-Lichter an den Händen – für dich selbst (auch in Ego-Sicht) und für alle anderen Spieler. */
@Environment(EnvType.CLIENT)
public final class HandParticles {
    private static final DustParticleEffect GLOW = new DustParticleEffect(new Vector3f(1.0f, 0.05f, 0.12f), 0.9f);
    private static final DustParticleEffect GLOW_BIG = new DustParticleEffect(new Vector3f(1.0f, 0.1f, 0.15f), 1.4f);
    private static final DustParticleEffect GLOW_TINY = new DustParticleEffect(new Vector3f(0.9f, 0.0f, 0.1f), 0.5f);
    private static final DustColorTransitionParticleEffect EMBER = new DustColorTransitionParticleEffect(
            new Vector3f(1.0f, 0.4f, 0.45f), new Vector3f(0.3f, 0.0f, 0.05f), 0.8f);

    private static final float DEG = (float) (Math.PI / 180.0);

    private HandParticles() {}

    public static void tick(MinecraftClient client) {
        ClientWorld world = client.world;
        if (world == null || client.player == null) return;
        Random rnd = world.getRandom();

        for (AbstractClientPlayerEntity pl : world.getPlayers()) {
            ClientPoses.Entry entry = ClientPoses.get(pl.getId());
            if (entry == null) continue;
            if (entry.finished(pl.age)) {
                ClientPoses.remove(pl.getId());
                continue;
            }
            if (entry.ending || pl.isInvisible()) continue;

            boolean self = pl == client.player
                    && client.getCameraEntity() == pl
                    && client.options.getPerspective().isFirstPerson();

            Vec3d[] hands = self ? firstPersonHands(pl, entry.pose) : thirdPersonHands(pl, entry.pose);
            int pose = entry.pose;
            float t = pl.age;

            for (int h = 0; h < 2; h++) {
                Vec3d hand = hands[h];
                if (hand == null) continue;
                double side = h == 0 ? 1 : -1;

                switch (pose) {
                    case Poses.FLY -> {
                        spawn(world, rnd, GLOW, hand, 0.06, 0.02);
                        spawn(world, rnd, EMBER, hand, 0.1, 0.03);
                        swirl(world, hand, t, side, 0.22, 3);
                        if (rnd.nextFloat() < 0.25f) spawn(world, rnd, ParticleTypes.CRIMSON_SPORE, hand, 0.15, 0.0);
                    }
                    case Poses.BEAM -> {
                        spawn(world, rnd, GLOW_BIG, hand, 0.05, 0.0);
                        spawn(world, rnd, GLOW, hand, 0.08, 0.02);
                        swirl(world, hand, t * 2, side, 0.15, 2);
                    }
                    case Poses.TELEKINESIS -> {
                        if (h == 0) {
                            spawn(world, rnd, GLOW_BIG, hand, 0.06, 0.0);
                            swirl(world, hand, t * 1.5f, side, 0.25, 3);
                        } else {
                            spawn(world, rnd, GLOW, hand, 0.05, 0.02);
                        }
                    }
                    case Poses.SHIELD, Poses.HEX -> {
                        spawn(world, rnd, GLOW_BIG, hand, 0.1, 0.02);
                        spawn(world, rnd, EMBER, hand, 0.15, 0.05);
                    }
                    case Poses.AURA -> {
                        if (rnd.nextFloat() < 0.6f) spawn(world, rnd, GLOW, hand, 0.05, 0.03);
                        if (rnd.nextFloat() < 0.3f) spawn(world, rnd, EMBER, hand, 0.08, 0.04);
                    }
                    default -> {}
                }
            }

            // rote Spur hinter dir, wenn du schnell fliegst
            if (pose == Poses.FLY && !self) {
                Vec3d v = pl.getVelocity();
                if (v.lengthSquared() > 0.04) {
                    for (int i = 0; i < 2; i++) {
                        world.addParticle(GLOW, pl.getX() + (rnd.nextDouble() - 0.5) * 0.4, pl.getY() + 0.1 + rnd.nextDouble() * 0.6,
                                pl.getZ() + (rnd.nextDouble() - 0.5) * 0.4, 0, 0, 0);
                    }
                    world.addParticle(EMBER, pl.getX(), pl.getY() + 0.3, pl.getZ(), 0, 0.01, 0);
                }
            }
        }
    }

    /** Handpositionen in der Welt, passend zur Arm-Animation (für 3rd Person und andere Spieler). */
    private static Vec3d[] thirdPersonHands(AbstractClientPlayerEntity pl, int pose) {
        float yaw = pl.bodyYaw * DEG;
        Vec3d right = new Vec3d(-MathHelper.cos(yaw), 0, -MathHelper.sin(yaw));
        Vec3d forward = new Vec3d(-MathHelper.sin(yaw), 0, MathHelper.cos(yaw));
        Vec3d look = pl.getRotationVec(1.0f);
        Vec3d base = pl.getPos();
        double sneak = pl.isInSneakingPose() ? -0.3 : 0;

        return switch (pose) {
            case Poses.FLY -> new Vec3d[]{
                    base.add(0, 1.3 + sneak, 0).add(right.multiply(0.95)).add(forward.multiply(-0.1)),
                    base.add(0, 1.3 + sneak, 0).add(right.multiply(-0.95)).add(forward.multiply(-0.1))};
            case Poses.HEX -> new Vec3d[]{
                    base.add(0, 1.4 + sneak, 0).add(right.multiply(1.0)),
                    base.add(0, 1.4 + sneak, 0).add(right.multiply(-1.0))};
            case Poses.BEAM -> new Vec3d[]{
                    base.add(0, 1.35 + sneak, 0).add(right.multiply(0.22)).add(look.multiply(0.75)),
                    base.add(0, 1.35 + sneak, 0).add(right.multiply(-0.22)).add(look.multiply(0.75))};
            case Poses.TELEKINESIS -> new Vec3d[]{
                    base.add(0, 1.4 + sneak, 0).add(right.multiply(0.3)).add(look.multiply(0.75)),
                    base.add(0, 1.0 + sneak, 0).add(right.multiply(-0.45)).add(forward.multiply(0.35))};
            case Poses.SHIELD -> new Vec3d[]{
                    base.add(0, 1.3 + sneak, 0).add(forward.multiply(0.55)).add(right.multiply(0.1)),
                    base.add(0, 1.3 + sneak, 0).add(forward.multiply(0.55)).add(right.multiply(-0.1))};
            default -> new Vec3d[]{
                    base.add(0, 0.72 + sneak, 0).add(right.multiply(0.4)),
                    base.add(0, 0.72 + sneak, 0).add(right.multiply(-0.4))};
        };
    }

    /** In Ego-Sicht: Lichter unten links und rechts im Bild, da wo deine Hände wären. */
    private static Vec3d[] firstPersonHands(AbstractClientPlayerEntity pl, int pose) {
        Vec3d eye = pl.getEyePos();
        Vec3d look = pl.getRotationVec(1.0f);
        float yaw = pl.getYaw() * DEG;
        Vec3d right = new Vec3d(-MathHelper.cos(yaw), 0, -MathHelper.sin(yaw));
        double spread = switch (pose) {
            case Poses.FLY, Poses.HEX -> 0.6;
            case Poses.SHIELD -> 0.15;
            default -> 0.38;
        };
        double down = pose == Poses.BEAM || pose == Poses.TELEKINESIS ? 0.25 : 0.38;
        Vec3d center = eye.add(look.multiply(0.6)).add(0, -down, 0);
        Vec3d r = center.add(right.multiply(spread));
        Vec3d l = center.add(right.multiply(-spread));
        if (pose == Poses.TELEKINESIS) l = null; // nur die rechte Hand ist im Bild aktiv
        return new Vec3d[]{r, l};
    }

    private static void spawn(ClientWorld world, Random rnd, ParticleEffect effect, Vec3d at, double spread, double rise) {
        world.addParticle(effect,
                at.x + (rnd.nextDouble() - 0.5) * spread * 2,
                at.y + (rnd.nextDouble() - 0.5) * spread * 2,
                at.z + (rnd.nextDouble() - 0.5) * spread * 2,
                0, rise, 0);
    }

    /** Kleine kreisende Lichtpunkte um die Hand. */
    private static void swirl(ClientWorld world, Vec3d at, float t, double side, double radius, int count) {
        for (int i = 0; i < count; i++) {
            double a = side * t * 0.45 + i * (Math.PI * 2 / count);
            double x = at.x + Math.cos(a) * radius;
            double z = at.z + Math.sin(a) * radius;
            double y = at.y + Math.sin(a * 2) * radius * 0.5;
            world.addParticle(GLOW_TINY, x, y, z, 0, 0, 0);
        }
    }
}
