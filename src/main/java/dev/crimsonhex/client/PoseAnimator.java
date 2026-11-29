package dev.crimsonhex.client;

import dev.crimsonhex.power.Poses;
import net.fabricmc.api.EnvType;
import net.fabricmc.api.Environment;
import net.minecraft.client.model.ModelPart;
import net.minecraft.client.render.entity.model.BipedEntityModel;
import net.minecraft.util.math.MathHelper;

/** Die eigentlichen Arm- und Bein-Animationen für jede Magie-Pose. */
@Environment(EnvType.CLIENT)
public final class PoseAnimator {
    private static final float PI = (float) Math.PI;

    private PoseAnimator() {}

    public static void apply(int pose, BipedEntityModel<?> m, float time, float headYaw, float headPitch, float w) {
        float slow = MathHelper.sin(time * 0.12f);
        float fast = MathHelper.sin(time * 1.3f);
        float aim = -PI / 2f + headPitch * (PI / 180f);
        float yawAim = headYaw * (PI / 180f);

        switch (pose) {
            case Poses.FLY -> {
                // Arme seitlich ausgebreitet, Handflächen leicht nach unten, sanftes Schweben
                set(m.rightArm, w, 0.25f + slow * 0.08f, 0f, 1.25f + slow * 0.12f);
                set(m.leftArm, w, 0.25f - slow * 0.08f, 0f, -(1.25f + slow * 0.12f));
                set(m.rightLeg, w, 0.18f + slow * 0.1f, 0f, 0.06f);
                set(m.leftLeg, w, 0.38f - slow * 0.1f, 0f, -0.06f);
            }
            case Poses.BEAM -> {
                // beide Hände nach vorn auf das Ziel, leichtes Energie-Zittern
                set(m.rightArm, w, aim + fast * 0.03f, yawAim - 0.18f, 0f);
                set(m.leftArm, w, aim - fast * 0.03f, yawAim + 0.18f, 0f);
            }
            case Poses.TELEKINESIS -> {
                // rechte Hand hält das Objekt, linke Hand lädt Energie
                set(m.rightArm, w, aim - 0.15f + slow * 0.1f, yawAim - 0.1f, slow * 0.08f);
                set(m.leftArm, w, -0.7f + slow * 0.1f, 0.45f, -0.35f);
            }
            case Poses.SHIELD -> {
                // Arme vor der Brust gekreuzt
                set(m.rightArm, w, -1.55f, -0.65f, 0f);
                set(m.leftArm, w, -1.55f, 0.65f, 0f);
            }
            case Poses.HEX -> {
                // Arme mit voller Kraft zur Seite gerissen
                set(m.rightArm, w, -0.35f, 0f, 1.65f + fast * 0.05f);
                set(m.leftArm, w, -0.35f, 0f, -1.65f - fast * 0.05f);
                set(m.rightLeg, w, 0f, 0f, 0.2f);
                set(m.leftLeg, w, 0f, 0f, -0.2f);
            }
            default -> {
                // AURA: keine Arm-Änderung, nur Licht-Partikel
            }
        }
    }

    private static void set(ModelPart part, float w, float pitch, float yaw, float roll) {
        part.pitch = MathHelper.lerp(w, part.pitch, pitch);
        part.yaw = MathHelper.lerp(w, part.yaw, yaw);
        part.roll = MathHelper.lerp(w, part.roll, roll);
    }
}
