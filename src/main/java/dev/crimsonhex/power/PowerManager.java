package dev.crimsonhex.power;

import dev.crimsonhex.item.ModItems;
import dev.crimsonhex.network.AbilityPayload;
import dev.crimsonhex.network.PosePayload;
import net.fabricmc.fabric.api.networking.v1.PlayerLookup;
import net.fabricmc.fabric.api.networking.v1.ServerPlayNetworking;
import net.minecraft.block.BlockState;
import net.minecraft.entity.Entity;
import net.minecraft.entity.FallingBlockEntity;
import net.minecraft.entity.ItemEntity;
import net.minecraft.entity.LivingEntity;
import net.minecraft.entity.effect.StatusEffectInstance;
import net.minecraft.entity.effect.StatusEffects;
import net.minecraft.entity.player.PlayerAbilities;
import net.minecraft.entity.player.PlayerInventory;
import net.minecraft.entity.projectile.ProjectileEntity;
import net.minecraft.entity.projectile.ProjectileUtil;
import net.minecraft.particle.DustColorTransitionParticleEffect;
import net.minecraft.particle.DustParticleEffect;
import net.minecraft.particle.ParticleTypes;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.network.ServerPlayerEntity;
import net.minecraft.server.world.ServerWorld;
import net.minecraft.sound.SoundCategory;
import net.minecraft.sound.SoundEvent;
import net.minecraft.sound.SoundEvents;
import net.minecraft.state.property.Properties;
import net.minecraft.text.Text;
import net.minecraft.util.Formatting;
import net.minecraft.util.hit.BlockHitResult;
import net.minecraft.util.hit.EntityHitResult;
import net.minecraft.util.hit.HitResult;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.Box;
import net.minecraft.util.math.MathHelper;
import net.minecraft.util.math.Vec3d;
import net.minecraft.world.RaycastContext;
import org.joml.Vector3f;

import java.util.HashMap;
import java.util.Iterator;
import java.util.Map;
import java.util.UUID;

public final class PowerManager {
    private static final Map<UUID, PowerState> STATES = new HashMap<>();
    private static final String FLIGHT_TAG = "crimsonhex_flight";

    // ---- Balance ----
    private static final double BEAM_RANGE = 32.0;
    private static final float BEAM_DAMAGE = 2.0f;      // alle 3 Ticks, solange R gehalten wird
    private static final double GRAB_RANGE_ENTITY = 24.0;
    private static final double GRAB_RANGE_BLOCK = 12.0;
    private static final float THROW_DAMAGE = 6.0f;
    private static final int SHIELD_DURATION = 200;      // 10 Sekunden
    private static final int SHIELD_COOLDOWN = 100;
    private static final double HEX_RADIUS = 8.0;
    private static final float HEX_DAMAGE = 6.0f;
    private static final int HEX_COOLDOWN = 60;
    private static final float CHAOS_FLY_SPEED = 0.08f;  // Vanilla: 0.05

    // ---- Partikel ----
    private static final DustParticleEffect RED_BIG = new DustParticleEffect(new Vector3f(1.0f, 0.04f, 0.12f), 1.6f);
    private static final DustParticleEffect RED = new DustParticleEffect(new Vector3f(0.95f, 0.02f, 0.1f), 1.0f);
    private static final DustParticleEffect RED_SMALL = new DustParticleEffect(new Vector3f(0.85f, 0.0f, 0.08f), 0.7f);
    private static final DustColorTransitionParticleEffect FADE = new DustColorTransitionParticleEffect(
            new Vector3f(1.0f, 0.35f, 0.4f), new Vector3f(0.35f, 0.0f, 0.05f), 1.2f);

    private PowerManager() {}

    public static PowerState state(ServerPlayerEntity player) {
        return STATES.computeIfAbsent(player.getUuid(), u -> new PowerState());
    }

    public static boolean hasAmulet(ServerPlayerEntity player) {
        PlayerInventory inv = player.getInventory();
        for (int i = 0; i < inv.size(); i++) {
            if (inv.getStack(i).isOf(ModItems.CHAOS_AMULET)) return true;
        }
        return false;
    }

    // =====================================================================
    // Eingaben
    // =====================================================================

    public static void handleAbility(ServerPlayerEntity p, int ability) {
        if (p.isRemoved() || p.isSpectator() || !p.isAlive()) return;
        PowerState s = state(p);
        if (!hasAmulet(p)) {
            if (s.messageCooldown <= 0) {
                p.sendMessage(Text.translatable("msg.crimsonhex.need_amulet").formatted(Formatting.RED), true);
                s.messageCooldown = 30;
            }
            return;
        }
        switch (ability) {
            case AbilityPayload.BEAM -> fireBeam(p, s);
            case AbilityPayload.TELEKINESIS -> telekinesis(p, s);
            case AbilityPayload.SHIELD -> toggleShield(p, s);
            case AbilityPayload.HEX_WAVE -> startHex(p, s);
            case AbilityPayload.FLIGHT -> setFlight(p, s, !s.flight);
            default -> {}
        }
    }

    // =====================================================================
    // Flug
    // =====================================================================

    private static void setFlight(ServerPlayerEntity p, PowerState s, boolean on) {
        PlayerAbilities abilities = p.getAbilities();
        ServerWorld w = p.getServerWorld();
        if (on) {
            s.flight = true;
            p.addCommandTag(FLIGHT_TAG);
            abilities.allowFlying = true;
            abilities.flying = true;
            abilities.setFlySpeed(CHAOS_FLY_SPEED);
            p.sendAbilitiesUpdate();
            p.setVelocity(p.getVelocity().add(0, 0.6, 0));
            p.velocityModified = true;
            burst(w, p.getPos().add(0, 1.0, 0), 50, 0.5, 0.9);
            sound(w, p, SoundEvents.BLOCK_RESPAWN_ANCHOR_CHARGE, 0.9f, 1.4f);
            sound(w, p, SoundEvents.ENTITY_ILLUSIONER_CAST_SPELL, 0.8f, 0.8f);
            p.sendMessage(Text.translatable("msg.crimsonhex.flight_on").formatted(Formatting.RED), true);
        } else {
            boolean wasOn = s.flight;
            s.flight = false;
            p.removeCommandTag(FLIGHT_TAG);
            if (!p.isCreative() && !p.isSpectator()) {
                abilities.allowFlying = false;
                abilities.flying = false;
            }
            abilities.setFlySpeed(0.05f);
            p.sendAbilitiesUpdate();
            if (wasOn) {
                // sanft landen statt abzustürzen
                p.fallDistance = 0;
                p.addStatusEffect(new StatusEffectInstance(StatusEffects.SLOW_FALLING, 80, 0, true, false, true));
                sound(w, p, SoundEvents.BLOCK_BEACON_DEACTIVATE, 0.6f, 1.6f);
                p.sendMessage(Text.translatable("msg.crimsonhex.flight_off").formatted(Formatting.GRAY), true);
            }
        }
    }

    // =====================================================================
    // Chaos-Strahl
    // =====================================================================

    private static void fireBeam(ServerPlayerEntity p, PowerState s) {
        if (s.beamCooldown > 0) return;
        s.beamCooldown = 3;
        s.castPose = Poses.BEAM;
        s.castPoseTicks = 6;

        ServerWorld w = p.getServerWorld();
        if (s.beamIdle > 8) {
            sound(w, p, SoundEvents.BLOCK_BEACON_ACTIVATE, 0.7f, 1.8f);
            sound(w, p, SoundEvents.ENTITY_ILLUSIONER_CAST_SPELL, 0.7f, 1.2f);
        } else if (s.age % 6 == 0) {
            sound(w, p, SoundEvents.ENTITY_BLAZE_SHOOT, 0.25f, 1.9f);
        }
        s.beamIdle = 0;

        Vec3d eye = p.getEyePos();
        Vec3d look = p.getRotationVec(1.0f);
        Vec3d end = eye.add(look.multiply(BEAM_RANGE));

        BlockHitResult blockHit = w.raycast(new RaycastContext(eye, end,
                RaycastContext.ShapeType.COLLIDER, RaycastContext.FluidHandling.NONE, p));
        Vec3d hitPos = blockHit.getType() == HitResult.Type.MISS ? end : blockHit.getPos();

        EntityHitResult entityHit = ProjectileUtil.raycast(p, eye, hitPos,
                new Box(eye, hitPos).expand(1.0),
                e -> e != p && !e.isSpectator() && e.canHit(),
                eye.squaredDistanceTo(hitPos));

        boolean hitSomething = blockHit.getType() != HitResult.Type.MISS;
        if (entityHit != null) {
            hitPos = entityHit.getPos();
            hitSomething = true;
            Entity target = entityHit.getEntity();
            target.timeUntilRegen = 0;
            target.damage(p.getDamageSources().indirectMagic(p, p), BEAM_DAMAGE);
            if (target instanceof LivingEntity living) {
                living.takeKnockback(0.25, -look.x, -look.z);
            }
        }

        // Strahl zeichnen: Kern + rotierende Spirale
        Vec3d right = look.crossProduct(new Vec3d(0, 1, 0));
        if (right.lengthSquared() < 1.0E-4) right = new Vec3d(1, 0, 0);
        right = right.normalize();
        Vec3d up = right.crossProduct(look).normalize();

        Vec3d start = eye.add(look.multiply(0.7)).add(0, -0.3, 0);
        Vec3d dir = hitPos.subtract(start);
        double len = dir.length();
        if (len < 0.1) return;
        Vec3d step = dir.normalize();
        int i = 0;
        for (double d = 0; d < len; d += 0.3, i++) {
            Vec3d pt = start.add(step.multiply(d));
            w.spawnParticles(RED_BIG, pt.x, pt.y, pt.z, 1, 0.02, 0.02, 0.02, 0.0);
            double angle = i * 0.7 + s.age * 0.6;
            double r = 0.18;
            Vec3d off = right.multiply(Math.cos(angle) * r).add(up.multiply(Math.sin(angle) * r));
            w.spawnParticles(FADE, pt.x + off.x, pt.y + off.y, pt.z + off.z, 1, 0, 0, 0, 0.0);
            if (i % 4 == 0) {
                w.spawnParticles(RED_SMALL, pt.x - off.x, pt.y - off.y, pt.z - off.z, 1, 0, 0, 0, 0.0);
            }
        }
        if (hitSomething) {
            w.spawnParticles(RED, hitPos.x, hitPos.y, hitPos.z, 8, 0.25, 0.25, 0.25, 0.05);
            w.spawnParticles(ParticleTypes.CRIMSON_SPORE, hitPos.x, hitPos.y, hitPos.z, 6, 0.3, 0.3, 0.3, 0.02);
        }
    }

    // =====================================================================
    // Telekinese
    // =====================================================================

    private static void telekinesis(ServerPlayerEntity p, PowerState s) {
        if (s.telekinesisCooldown > 0) return;
        s.telekinesisCooldown = 8;
        ServerWorld w = p.getServerWorld();
        Vec3d eye = p.getEyePos();
        Vec3d look = p.getRotationVec(1.0f);

        // Schon etwas in der Hand? -> werfen!
        if (s.held != null) {
            Entity e = s.held;
            s.held = null;
            if (!e.isRemoved()) {
                e.setNoGravity(false);
                e.setVelocity(look.multiply(2.2).add(0, 0.15, 0));
                e.velocityModified = true;
                s.thrown.add(new PowerState.Thrown(e, 40));
                if (e instanceof FallingBlockEntity fb) {
                    fb.setHurtEntities(2.0f, 40);
                }
                burst(w, e.getPos().add(0, e.getHeight() / 2, 0), 25, 0.4, 0.3);
                sound(w, p, SoundEvents.ENTITY_ILLUSIONER_MIRROR_MOVE, 1.0f, 0.7f);
            }
            s.castPose = Poses.BEAM;
            s.castPoseTicks = 8;
            return;
        }

        // Entity greifen
        Vec3d end = eye.add(look.multiply(GRAB_RANGE_ENTITY));
        BlockHitResult wall = w.raycast(new RaycastContext(eye, end,
                RaycastContext.ShapeType.COLLIDER, RaycastContext.FluidHandling.NONE, p));
        Vec3d limit = wall.getType() == HitResult.Type.MISS ? end : wall.getPos();
        EntityHitResult entityHit = ProjectileUtil.raycast(p, eye, limit,
                new Box(eye, limit).expand(1.5),
                e -> e != p && !e.isSpectator() && (e.canHit() || e instanceof ItemEntity) && !e.hasPassenger(p),
                eye.squaredDistanceTo(limit));
        if (entityHit != null) {
            grab(p, s, entityHit.getEntity());
            return;
        }

        // Block greifen
        Vec3d blockEnd = eye.add(look.multiply(GRAB_RANGE_BLOCK));
        BlockHitResult bhr = w.raycast(new RaycastContext(eye, blockEnd,
                RaycastContext.ShapeType.OUTLINE, RaycastContext.FluidHandling.NONE, p));
        if (bhr.getType() == HitResult.Type.BLOCK) {
            BlockPos pos = bhr.getBlockPos();
            BlockState state = w.getBlockState(pos);
            if (canLiftBlock(p, w, pos, state)) {
                FallingBlockEntity fb = FallingBlockEntity.spawnFromBlock(w, pos, state);
                fb.setNoGravity(true);
                fb.dropItem = true;
                grab(p, s, fb);
                return;
            }
        }
        sound(w, p, SoundEvents.BLOCK_AMETHYST_BLOCK_RESONATE, 0.5f, 0.6f);
    }

    private static boolean canLiftBlock(ServerPlayerEntity p, ServerWorld w, BlockPos pos, BlockState state) {
        if (state.isAir()) return false;
        if (!p.canModifyBlocks() || !w.canPlayerModifyAt(p, pos)) return false;
        if (w.getBlockEntity(pos) != null) return false; // keine Truhen, Öfen usw.
        float hardness = state.getHardness(w, pos);
        if (hardness < 0 || hardness > 30) return false; // kein Grundgestein / Obsidian
        if (state.contains(Properties.DOUBLE_BLOCK_HALF) || state.contains(Properties.BED_PART)) return false;
        return true;
    }

    private static void grab(ServerPlayerEntity p, PowerState s, Entity e) {
        s.held = e;
        s.holdDistance = MathHelper.clamp(p.getEyePos().distanceTo(e.getPos()), 3.0, 6.0);
        ServerWorld w = p.getServerWorld();
        burst(w, e.getPos().add(0, e.getHeight() / 2, 0), 30, e.getWidth() * 0.6, e.getHeight() * 0.5);
        sound(w, p, SoundEvents.ENTITY_EVOKER_CAST_SPELL, 0.9f, 1.3f);
        if (e instanceof LivingEntity living && !(e instanceof ServerPlayerEntity)) {
            living.addStatusEffect(new StatusEffectInstance(StatusEffects.SLOWNESS, 10, 4, true, false, false));
        }
    }

    private static void tickHeld(ServerPlayerEntity p, PowerState s, ServerWorld w) {
        Entity e = s.held;
        if (e == null) return;
        if (e.isRemoved() || e.getWorld() != p.getWorld() || e.squaredDistanceTo(p) > 40 * 40) {
            if (!e.isRemoved()) e.setNoGravity(false);
            s.held = null;
            return;
        }
        Vec3d target = p.getEyePos().add(p.getRotationVec(1.0f).multiply(s.holdDistance))
                .subtract(0, e.getHeight() / 2, 0);
        Vec3d delta = target.subtract(e.getPos());
        Vec3d vel = delta.multiply(0.35);
        if (vel.length() > 1.5) vel = vel.normalize().multiply(1.5);
        // leichtes Schweben / Zittern
        vel = vel.add(0, Math.sin(s.age * 0.25) * 0.02, 0);
        e.setVelocity(vel);
        e.velocityModified = true;
        e.fallDistance = 0;
        if (e instanceof FallingBlockEntity fb) {
            fb.timeFalling = 1;
        }
        if (e instanceof LivingEntity living && !(e instanceof ServerPlayerEntity) && s.age % 8 == 0) {
            living.addStatusEffect(new StatusEffectInstance(StatusEffects.SLOWNESS, 10, 4, true, false, false));
        }

        // rote Energie-Ringe um das gehaltene Objekt
        double cx = e.getX(), cy = e.getY() + e.getHeight() / 2, cz = e.getZ();
        double r = Math.max(0.5, e.getWidth() * 0.8);
        for (int k = 0; k < 3; k++) {
            double a = s.age * 0.35 + k * (Math.PI * 2 / 3);
            double y = cy + Math.sin(s.age * 0.2 + k) * e.getHeight() * 0.4;
            w.spawnParticles(k == 0 ? RED : FADE, cx + Math.cos(a) * r, y, cz + Math.sin(a) * r, 1, 0, 0, 0, 0.0);
        }
        if (s.age % 10 == 0) {
            w.spawnParticles(ParticleTypes.CRIMSON_SPORE, cx, cy, cz, 3, r, e.getHeight() * 0.4, r, 0.0);
        }
    }

    private static void tickThrown(ServerPlayerEntity p, PowerState s, ServerWorld w) {
        Iterator<PowerState.Thrown> it = s.thrown.iterator();
        while (it.hasNext()) {
            PowerState.Thrown t = it.next();
            Entity e = t.entity;
            t.ticks--;
            if (e.isRemoved() || t.ticks <= 0) {
                it.remove();
                continue;
            }
            // Flugspur
            w.spawnParticles(RED, e.getX(), e.getY() + e.getHeight() / 2, e.getZ(), 2, 0.15, 0.15, 0.15, 0.0);
            boolean impact = e.horizontalCollision || (t.ticks < 37 && e.isOnGround());
            if (impact) {
                if (e instanceof LivingEntity living) {
                    living.damage(p.getDamageSources().indirectMagic(p, p), THROW_DAMAGE);
                }
                burst(w, e.getPos().add(0, e.getHeight() / 2, 0), 40, 0.6, 0.5);
                sound(w, e, SoundEvents.ENTITY_GENERIC_SMALL_FALL, 1.0f, 0.6f);
                it.remove();
            }
        }
    }

    // =====================================================================
    // Schutzschild
    // =====================================================================

    private static void toggleShield(ServerPlayerEntity p, PowerState s) {
        ServerWorld w = p.getServerWorld();
        if (s.shieldTicks > 0) {
            endShield(p, s, w);
            return;
        }
        if (s.shieldCooldown > 0) {
            p.sendMessage(Text.translatable("msg.crimsonhex.cooldown", (s.shieldCooldown + 19) / 20).formatted(Formatting.GRAY), true);
            return;
        }
        s.shieldTicks = SHIELD_DURATION;
        s.castPose = Poses.SHIELD;
        s.castPoseTicks = 15;
        sound(w, p, SoundEvents.BLOCK_BEACON_POWER_SELECT, 1.0f, 1.2f);
        sound(w, p, SoundEvents.ENTITY_EVOKER_CAST_SPELL, 0.8f, 0.7f);
        burst(w, p.getPos().add(0, 1, 0), 60, 1.0, 1.0);
    }

    private static void endShield(ServerPlayerEntity p, PowerState s, ServerWorld w) {
        s.shieldTicks = 0;
        s.shieldCooldown = SHIELD_COOLDOWN;
        sound(w, p, SoundEvents.BLOCK_BEACON_DEACTIVATE, 0.8f, 1.3f);
    }

    private static void tickShield(ServerPlayerEntity p, PowerState s, ServerWorld w) {
        if (s.shieldTicks <= 0) return;
        s.shieldTicks--;
        p.addStatusEffect(new StatusEffectInstance(StatusEffects.RESISTANCE, 10, 2, true, false, true));

        // Kugel aus rotem Licht (Fibonacci-Kugel, langsam rotierend)
        Vec3d c = p.getPos().add(0, 1.0, 0);
        double radius = 1.5 + Math.sin(s.age * 0.15) * 0.05;
        int points = 120;
        double golden = Math.PI * (3 - Math.sqrt(5));
        double rot = s.age * 0.08;
        for (int i = (s.age % 4); i < points; i += 4) {
            double y = 1 - (i / (double) (points - 1)) * 2;
            double rr = Math.sqrt(1 - y * y);
            double theta = golden * i + rot;
            w.spawnParticles(i % 8 == 0 ? FADE : RED_SMALL,
                    c.x + Math.cos(theta) * rr * radius, c.y + y * radius * 1.1, c.z + Math.sin(theta) * rr * radius,
                    1, 0, 0, 0, 0.0);
        }

        // Geschosse abprallen lassen
        for (ProjectileEntity proj : w.getEntitiesByClass(ProjectileEntity.class, p.getBoundingBox().expand(2.5),
                e -> e.getOwner() != p)) {
            Vec3d v = proj.getVelocity();
            if (v.lengthSquared() > 0.01) {
                proj.setVelocity(v.multiply(-0.8));
                proj.velocityModified = true;
                w.spawnParticles(RED_BIG, proj.getX(), proj.getY(), proj.getZ(), 6, 0.1, 0.1, 0.1, 0.05);
                sound(w, proj, SoundEvents.BLOCK_AMETHYST_BLOCK_RESONATE, 0.8f, 1.6f);
            }
        }

        if (s.shieldTicks == 0) endShield(p, s, w);
    }

    // =====================================================================
    // Hex-Welle
    // =====================================================================

    private static void startHex(ServerPlayerEntity p, PowerState s) {
        if (s.hexCooldown > 0 || s.hexTick >= 0) {
            if (s.hexCooldown > 0) {
                p.sendMessage(Text.translatable("msg.crimsonhex.cooldown", (s.hexCooldown + 19) / 20).formatted(Formatting.GRAY), true);
            }
            return;
        }
        ServerWorld w = p.getServerWorld();
        s.hexTick = 0;
        s.hexCooldown = HEX_COOLDOWN;
        s.hexCenter = p.getPos();
        s.hexHit.clear();
        s.castPose = Poses.HEX;
        s.castPoseTicks = 14;
        sound(w, p, SoundEvents.ENTITY_WARDEN_SONIC_BOOM, 0.9f, 1.4f);
        sound(w, p, SoundEvents.ENTITY_EVOKER_CAST_SPELL, 1.0f, 0.6f);
        w.spawnParticles(RED_BIG, p.getX(), p.getY() + 1.0, p.getZ(), 70, 0.4, 0.8, 0.4, 0.15);
        w.spawnParticles(FADE, p.getX(), p.getY() + 1.0, p.getZ(), 40, 0.6, 1.0, 0.6, 0.05);
    }

    private static void tickHex(ServerPlayerEntity p, PowerState s, ServerWorld w) {
        if (s.hexTick < 0) return;
        double r = (s.hexTick + 1) * (HEX_RADIUS / 10.0);
        Vec3d c = s.hexCenter;

        int pts = (int) (r * 16);
        for (int i = 0; i < pts; i++) {
            double a = (Math.PI * 2 * i) / pts;
            double x = c.x + Math.cos(a) * r, z = c.z + Math.sin(a) * r;
            w.spawnParticles(i % 3 == 0 ? FADE : RED, x, c.y + 0.15, z, 1, 0, 0.05, 0, 0.0);
            if (i % 2 == 0) {
                w.spawnParticles(RED_SMALL, x, c.y + 0.9 + Math.sin(a * 3 + s.hexTick) * 0.3, z, 1, 0, 0, 0, 0.0);
            }
        }

        for (LivingEntity e : w.getEntitiesByClass(LivingEntity.class,
                new Box(c, c).expand(r + 1, 3, r + 1),
                e -> e != p && e.isAlive() && !s.hexHit.contains(e.getId()))) {
            double dx = e.getX() - c.x, dz = e.getZ() - c.z;
            double dist = Math.sqrt(dx * dx + dz * dz);
            if (dist > r + 0.5) continue;
            s.hexHit.add(e.getId());
            e.damage(p.getDamageSources().indirectMagic(p, p), HEX_DAMAGE);
            double nx = dist < 0.01 ? 0 : dx / dist, nz = dist < 0.01 ? 0 : dz / dist;
            e.addVelocity(nx * 1.6, 0.6, nz * 1.6);
            e.velocityModified = true;
            w.spawnParticles(RED_BIG, e.getX(), e.getY() + e.getHeight() / 2, e.getZ(), 12, 0.3, 0.4, 0.3, 0.05);
        }

        s.hexTick++;
        if (r >= HEX_RADIUS) s.hexTick = -1;
    }

    // =====================================================================
    // Server-Tick
    // =====================================================================

    public static void tickServer(MinecraftServer server) {
        for (ServerPlayerEntity p : server.getPlayerManager().getPlayerList()) {
            tickPlayer(p, state(p));
        }
    }

    private static void tickPlayer(ServerPlayerEntity p, PowerState s) {
        s.age++;
        ServerWorld w = p.getServerWorld();

        if (s.beamCooldown > 0) s.beamCooldown--;
        if (s.telekinesisCooldown > 0) s.telekinesisCooldown--;
        if (s.shieldCooldown > 0) s.shieldCooldown--;
        if (s.hexCooldown > 0) s.hexCooldown--;
        if (s.messageCooldown > 0) s.messageCooldown--;
        if (s.castPoseTicks > 0) s.castPoseTicks--;
        s.beamIdle++;

        boolean active = s.flight || s.held != null || s.shieldTicks > 0 || s.hexTick >= 0 || !s.thrown.isEmpty();
        if (active && (!hasAmulet(p) || !p.isAlive() || p.isSpectator())) {
            // Amulett weg -> Kräfte erlöschen
            if (s.flight) setFlight(p, s, false);
            s.shieldTicks = 0;
            if (s.held != null && !s.held.isRemoved()) s.held.setNoGravity(false);
            s.held = null;
            s.hexTick = -1;
            s.thrown.clear();
        }

        if (s.flight) {
            PlayerAbilities ab = p.getAbilities();
            if (!ab.allowFlying || ab.getFlySpeed() != CHAOS_FLY_SPEED) {
                // z. B. nach Respawn oder Gamemode-Wechsel
                ab.allowFlying = true;
                ab.setFlySpeed(CHAOS_FLY_SPEED);
                p.sendAbilitiesUpdate();
            }
            p.fallDistance = 0;
        }

        tickHeld(p, s, w);
        tickThrown(p, s, w);
        tickShield(p, s, w);
        tickHex(p, s, w);

        syncPose(p, s, computePose(p, s));
    }

    private static int computePose(ServerPlayerEntity p, PowerState s) {
        if (s.castPoseTicks > 0) return s.castPose;
        if (s.held != null) return Poses.TELEKINESIS;
        if (s.flight && p.getAbilities().flying) return Poses.FLY;
        if (s.flight || s.shieldTicks > 0) return Poses.AURA;
        return Poses.NONE;
    }

    private static void syncPose(ServerPlayerEntity p, PowerState s, int pose) {
        s.resendTimer--;
        boolean changed = pose != s.sentPose;
        if (!changed && (pose == Poses.NONE || s.resendTimer > 0)) return;
        s.sentPose = pose;
        s.resendTimer = 40;
        PosePayload payload = new PosePayload(p.getId(), pose);
        if (ServerPlayNetworking.canSend(p, PosePayload.ID)) ServerPlayNetworking.send(p, payload);
        for (ServerPlayerEntity other : PlayerLookup.tracking(p)) {
            if (other != p && ServerPlayNetworking.canSend(other, PosePayload.ID)) {
                ServerPlayNetworking.send(other, payload);
            }
        }
    }

    // =====================================================================
    // Join / Leave
    // =====================================================================

    public static void onJoin(ServerPlayerEntity p) {
        // Falls jemand mit aktivem Chaos-Flug ausgeloggt hat: Flugrechte zurücksetzen
        if (p.getCommandTags().contains(FLIGHT_TAG)) {
            p.removeCommandTag(FLIGHT_TAG);
            PlayerAbilities ab = p.getAbilities();
            if (!p.isCreative() && !p.isSpectator()) {
                ab.allowFlying = false;
                ab.flying = false;
            }
            ab.setFlySpeed(0.05f);
            p.sendAbilitiesUpdate();
        }
    }

    public static void onLeave(ServerPlayerEntity p) {
        PowerState s = STATES.remove(p.getUuid());
        if (s == null) return;
        if (s.held != null && !s.held.isRemoved()) s.held.setNoGravity(false);
        if (s.flight) setFlight(p, s, false);
    }

    // =====================================================================
    // Helfer
    // =====================================================================

    private static void burst(ServerWorld w, Vec3d at, int count, double spreadXZ, double spreadY) {
        w.spawnParticles(RED_BIG, at.x, at.y, at.z, count / 2, spreadXZ, spreadY, spreadXZ, 0.08);
        w.spawnParticles(FADE, at.x, at.y, at.z, count / 2, spreadXZ, spreadY, spreadXZ, 0.03);
        w.spawnParticles(ParticleTypes.CRIMSON_SPORE, at.x, at.y, at.z, count / 4, spreadXZ, spreadY, spreadXZ, 0.02);
    }

    private static void sound(ServerWorld w, Entity at, SoundEvent sound, float volume, float pitch) {
        w.playSound(null, at.getX(), at.getY(), at.getZ(), sound, SoundCategory.PLAYERS, volume, pitch);
    }
}
