package dev.crimsonhex.mixin;

import dev.crimsonhex.client.ClientPoses;
import dev.crimsonhex.client.PoseAnimator;
import net.minecraft.client.render.entity.model.BipedEntityModel;
import net.minecraft.entity.LivingEntity;
import net.minecraft.entity.player.PlayerEntity;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** Hängt sich hinter die Vanilla-Animation und legt die Magie-Posen drüber (Ärmel und Rüstung folgen automatisch). */
@Mixin(BipedEntityModel.class)
public abstract class BipedEntityModelMixin {
    @Inject(method = "setAngles(Lnet/minecraft/entity/LivingEntity;FFFFF)V", at = @At("TAIL"))
    private void crimsonhex$applyMagicPose(LivingEntity entity, float limbAngle, float limbDistance,
                                          float animationProgress, float headYaw, float headPitch, CallbackInfo ci) {
        if (!(entity instanceof PlayerEntity)) return;
        ClientPoses.Entry entry = ClientPoses.get(entity.getId());
        if (entry == null) return;
        float w = entry.weight(animationProgress);
        if (w <= 0f) return;
        PoseAnimator.apply(entry.pose, (BipedEntityModel<?>) (Object) this, animationProgress, headYaw, headPitch, w);
    }
}
