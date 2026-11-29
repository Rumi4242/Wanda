package dev.crimsonhex.client;

import dev.crimsonhex.power.Poses;
import net.fabricmc.api.EnvType;
import net.fabricmc.api.Environment;
import net.minecraft.util.math.MathHelper;

import java.util.HashMap;
import java.util.Map;

/** Merkt sich auf dem Client, welcher Spieler gerade welche Magie-Pose hat – mit weichem Ein-/Ausblenden. */
@Environment(EnvType.CLIENT)
public final class ClientPoses {
    private static final float FADE_TICKS = 4.0f;
    private static final Map<Integer, Entry> POSES = new HashMap<>();

    public static final class Entry {
        public int pose;
        public float start;
        public boolean ending;

        /** 0..1 – wie stark die Pose gerade angewendet wird. */
        public float weight(float now) {
            float t = MathHelper.clamp((now - start) / FADE_TICKS, 0f, 1f);
            // weich: smoothstep
            t = t * t * (3 - 2 * t);
            return ending ? 1f - t : t;
        }

        public boolean finished(float now) {
            return ending && now - start > FADE_TICKS;
        }
    }

    private ClientPoses() {}

    public static void set(int entityId, int pose, float now) {
        Entry e = POSES.get(entityId);
        if (pose == Poses.NONE) {
            if (e != null && !e.ending) {
                e.ending = true;
                e.start = now;
            }
            return;
        }
        if (e == null) {
            e = new Entry();
            POSES.put(entityId, e);
            e.start = now;
        } else if (e.ending || e.pose != pose) {
            // Beim Wechsel zwischen zwei Posen kurz neu einblenden
            e.start = e.ending ? now : now - FADE_TICKS * 0.5f;
        }
        e.pose = pose;
        e.ending = false;
    }

    public static Entry get(int entityId) {
        return POSES.get(entityId);
    }

    public static void remove(int entityId) {
        POSES.remove(entityId);
    }

    public static void clear() {
        POSES.clear();
    }
}
