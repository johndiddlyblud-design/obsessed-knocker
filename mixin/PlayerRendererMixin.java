package com.knocker.mixin;

import com.knocker.client.CutsceneClient;
import net.minecraft.client.network.AbstractClientPlayerEntity;
import net.minecraft.client.render.entity.PlayerEntityRenderer;
import net.minecraft.util.math.Vec3d;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(PlayerEntityRenderer.class)
public abstract class PlayerRendererMixin {
    @Inject(method = "getPositionOffset(Lnet/minecraft/client/network/AbstractClientPlayerEntity;F)Lnet/minecraft/util/math/Vec3d;", at = @At("HEAD"), cancellable = true)
    private void knocker$noCrouchOffset(AbstractClientPlayerEntity p, float delta, CallbackInfoReturnable<Vec3d> cir) {
        if (CutsceneClient.lockYaw(p.getUuid()) != null) cir.setReturnValue(Vec3d.ZERO);
    }
}
